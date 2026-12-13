"""管理端只读概览的路由、签名、预算与无数据降级回归。"""

import asyncio

import httpx
import pytest

from app.graph import initial_state, route, run_agent
from app.prompt import build
from app.retrieval import EMPTY, collect
from app.schemas import AgentRequest, AgentResponse
from app.tools import JavaTools, ReadOnlyTools, ToolError
from test_graph import FakeEngine, FakeJavaTools, request
from test_service import settings
from test_tools_and_retrieval import envelope, tool_settings, tool_signature


OVERVIEW = {
    "users": {"total": 12, "normal": 10},
    "orders": {"total": 25, "pendingProcessing": 3},
    "products": {"onSale": 8, "skuTotal": 16},
    "purchaseIntents": {"total": 4, "pending": 2},
    "content": {"postTotal": 9, "articleTotal": 6, "commentHidden": 0},
    "ai": {"callToday": 5, "failedTotal": 1},
    "email": "private@example.com", "chatBody": "private chat",
}


class AdminTools(FakeJavaTools):
    async def admin_overview(self, user, trace):
        self.record("admin.overview", user, trace)
        return OVERVIEW


@pytest.mark.parametrize("hint", [
    "管理端", "后台数据", "运营数据", "订单量", "销售额", "待处理订单", "用户总数", "库存预警", "内容审核数据",
])
def test_strong_admin_intent_routes_without_write_proposal(hint):
    state = asyncio.run(route(initial_state(request(hint + "，推荐商品并下单"))))
    assert state["workflow"] == "admin"
    assert state["intent"] == "admin_overview"
    assert state["proposed_action"] is None


@pytest.mark.parametrize(("message", "expected"), [
    ("推荐商品", "buyer"), ("商品库存还有吗", "buyer"), ("机器人无法启动", "support"),
    ("我的订单发货了吗", "support"),
])
def test_explicit_admin_workflow_still_requires_strong_intent(message, expected):
    state = asyncio.run(route(initial_state(request(message, workflow="admin"))))
    assert state["workflow"] == expected


def test_admin_graph_uses_only_overview_and_whitelisted_numbers():
    tools, engine = AdminTools(), FakeEngine(("用户总数12，订单总数25，在售商品8",))
    result = asyncio.run(run_agent(request("管理端推荐商品、购物车配件和参考文章", context_product_id=7),
                                  engine, tools, settings()))
    assert result.workflow == "admin"
    assert tools.calls == [("admin.overview", "42", "trace-1", {})]
    assert result.toolCalls == [{"name": "admin.overview", "kind": "read", "arguments": {}}]
    assert result.sources == []
    assert result.proposedAction is None
    system = engine.requests[0][1]
    for text in ("管理端概览", "用户：总数=12", "订单：总数=25", "商品：在售=8", "购买意向：总数=4",
                 "内容：动态总数=9", "AI：今日调用=5", "不要生成 SQL", "不得编造", "聊天正文", "PII"):
        assert text in system
    assert "private@example.com" not in system
    assert "private chat" not in system


@pytest.mark.parametrize("budget", [0, 1, 3])
def test_admin_respects_tool_budget_and_bound_identity(budget):
    java = AdminTools()
    tools = ReadOnlyTools(java, "42", "trusted")
    result = asyncio.run(collect(tools, "untrusted", "untrusted", "管理端", 7, budget, "admin"))
    assert java.calls == ([] if budget == 0 else [("admin.overview", "42", "trusted", {})])
    assert bool(result.reference) == (budget > 0)


@pytest.mark.parametrize("configured", [True, False])
def test_admin_unavailable_has_no_reference_or_exception_details(configured):
    tools, engine = AdminTools(fail=True), FakeEngine(("没有可用的管理端概览数据或访问权限",))
    tools.configured = configured
    result = asyncio.run(run_agent(request("管理端概览"), engine, tools, settings()))
    assert result.sources == []
    assert result.proposedAction is None
    assert "private tool details" not in result.content + engine.requests[0][1]
    assert "【数据库参考资料】" not in engine.requests[0][1]
    assert "没有权限或没有数据时如实说明" in engine.requests[0][1]
    assert "不得编造" in engine.requests[0][1]


@pytest.mark.parametrize("data", [{}, {"users": {"total": "12"}}, {"users": {"total": True}},
                                  {"users": {"total": -1}}])
def test_admin_without_valid_counts_degrades_to_empty(data):
    class EmptyTools(AdminTools):
        async def admin_overview(self, user, trace):
            return data

    assert asyncio.run(collect(EmptyTools(), "42", "trace", "管理端", None, 1, "admin")) == EMPTY


@pytest.mark.parametrize("failure", [None, "forbidden", "http", "network"])
def test_admin_java_client_signs_get_and_converts_failures_to_tool_error(failure):
    def handler(req):
        assert req.method == "GET"
        assert req.url.path == "/internal/v1/tools/admin/overview"
        assert req.content == b""
        assert req.headers["X-User-Id"] == "42"
        assert req.headers["X-Trace-Id"] == "trace-1"
        assert req.headers["X-Internal-Signature"] == tool_signature(
            req.headers["X-Internal-Timestamp"], "GET", req.url.path, b"",
        )
        if failure == "network":
            raise httpx.ConnectError("private connection details")
        if failure == "forbidden":
            return httpx.Response(200, json={"code": "FORBIDDEN", "data": None})
        if failure == "http":
            return httpx.Response(401)
        return httpx.Response(200, json=envelope(OVERVIEW))

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            if failure:
                with pytest.raises(ToolError):
                    await tools.admin_overview("42", "trace-1")
            else:
                assert await tools.admin_overview("42", "trace-1") == OVERVIEW

    asyncio.run(run())


@pytest.mark.parametrize("workflow", ["buyer", "support"])
def test_other_workflow_failure_keeps_no_fabrication_prompt(workflow):
    message = "推荐商品" if workflow == "buyer" else "机器人故障排查"
    tools, engine = FakeJavaTools(fail=True), FakeEngine(("未查到资料",))
    result = asyncio.run(run_agent(request(message, context_product_id=7), engine, tools, settings()))
    assert result.content == "未查到资料"
    assert result.sources == []
    assert "不要编造" in engine.requests[0][1]
    assert "private tool details" not in result.content + engine.requests[0][1]


def test_admin_schema_and_prompt_accept_workflow():
    assert AgentRequest(user_id=42, session_id=1, message="管理端", workflow="admin").workflow == "admin"
    assert AgentResponse(workflow="admin", intent="admin_overview", status="awaiting_tool_results",
                         content="").workflow == "admin"
    assert "没有可用的管理端概览数据或访问权限" in build("", False, "admin")
