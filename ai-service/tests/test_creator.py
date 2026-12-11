"""社区创作的路由、事实边界、工具降级与流式契约回归，使用离线替身。"""

import asyncio

import pytest
from fastapi.testclient import TestClient

from app.graph import initial_state, route, run_agent
from app.main import create_app
from app.prompt import (
    CREATOR_RULES, CREATOR_SYSTEM_PROMPT, NO_REFERENCE_RULE,
    REFERENCE_FOOTER, REFERENCE_HEADER, build,
)
from app.retrieval import collect
from app.schemas import AgentResponse
from test_graph import FakeEngine, FakeJavaTools, request
from test_service import events, post, settings


@pytest.mark.parametrize("message", [
    "帮我写机器人介绍", "写一条社区动态", "写个技术分享", "机器人草稿",
    "机器人文案", "润色这段话", "改写这段话", "扩写这段话", "续写这篇文章",
    "生成标题", "生成摘要", "发一条动态", "发文章",
    "帮我写推荐机器人文章", "帮我写故障排查教程",
])
def test_explicit_writing_routes_to_creator(message):
    result = asyncio.run(route(initial_state(request(message))))
    assert result["workflow"] == "creator"
    assert result["intent"] == "community_creation"
    assert result["proposed_action"] is None


@pytest.mark.parametrize(("message", "workflow", "action"), [
    ("怎么选机器人", "buyer", None), ("推荐机器人", "buyer", None),
    ("机器人故障排查", "support", None),
    ("帮我写购物车", "buyer", "add_to_cart"),
    ("帮我写入购物车", "buyer", "add_to_cart"),
    ("生成摘要并加入购物车", "buyer", "add_to_cart"),
    ("帮我写草稿然后下单", "buyer", "create_order"),
    ("写一条动态并提交意向", "buyer", "create_purchase_intent"),
])
def test_other_intents_and_business_writes_keep_priority(message, workflow, action):
    result = asyncio.run(route(initial_state(request(message))))
    assert result["workflow"] == workflow
    if action is None:
        assert result["proposed_action"] is None
    else:
        assert result["proposed_action"].type == action
        assert result["proposed_action"].status == "requires_confirmation"


def test_creator_without_context_has_no_tools_and_uses_draft_prompt():
    tools, engine = FakeJavaTools(), FakeEngine(("# 建议标题\n", "社区正文"))
    result = asyncio.run(run_agent(request("写个机器人推荐教程，谈谈购物车配件"), engine, tools, settings()))
    assert result.workflow == "creator"
    assert result.content == "# 建议标题\n社区正文"
    assert result.proposedAction is None
    assert tools.calls == result.toolCalls == result.sources == []
    system = engine.requests[0][1]
    assert CREATOR_SYSTEM_PROMPT in system and CREATOR_RULES in system
    assert "Markdown" in system and "建议标题与正文" in system
    assert "不得编造商品事实或他人经历" in system
    assert "不宣称已发布或已保存" in system
    assert NO_REFERENCE_RULE not in system


def test_explicit_creator_workflow_uses_creator_prompt():
    tools, engine = FakeJavaTools(), FakeEngine()
    result = asyncio.run(run_agent(request("机器人", workflow="creator"), engine, tools, settings()))
    assert result.workflow == "creator"
    assert tools.calls == []
    assert CREATOR_RULES in engine.requests[0][1]
    # 规划响应模型同样接受新工作流。
    assert AgentResponse(workflow="creator", intent=result.intent, status="awaiting_tool_results",
                         content=result.content).workflow == "creator"


def test_creator_context_reads_only_subject_product_and_injects_facts():
    tools, engine = FakeJavaTools(), FakeEngine(("# 陪护机器人\n", "正文"))
    result = asyncio.run(run_agent(request("帮我写推荐商品的文章，提到购物车配件", context_product_id=7),
                                  engine, tools, settings()))
    assert result.workflow == "creator"
    assert [call[0] for call in tools.calls] == ["products.detail"]
    assert tools.calls[0][1:3] == ("42", "trace-1")
    assert [call["name"] for call in result.toolCalls] == ["products.detail"]
    assert result.proposedAction is None
    assert result.sources == [{"type": "PRODUCT", "id": 7, "title": "陪护机器人"}]
    system = engine.requests[0][1]
    assert CREATOR_RULES in system and "899.00" in system and "陪护机器人" in system
    assert REFERENCE_HEADER in system and REFERENCE_FOOTER in system


@pytest.mark.parametrize("message", ["参考文章帮我写机器人草稿", "参考教程生成摘要"])
def test_creator_searches_articles_only_on_explicit_reference_request(message):
    tools, engine = FakeJavaTools(), FakeEngine()
    result = asyncio.run(run_agent(request(message, context_product_id=7), engine, tools, settings()))
    assert result.workflow == "creator"
    assert [call[0] for call in tools.calls] == ["products.detail", "articles.search"]
    assert "先检查电源" in engine.requests[0][1]
    assert REFERENCE_FOOTER in engine.requests[0][1]


@pytest.mark.parametrize("budget", [0, 1, 3])
def test_creator_collect_never_searches_other_products_or_cart(budget):
    tools = FakeJavaTools()
    result = asyncio.run(collect(tools, "42", "trace-1", "推荐其它商品、文章教程与购物车配件",
                                 7, budget, workflow="creator"))
    assert [call[0] for call in tools.calls] == (["products.detail"] if budget else [])
    assert bool(result.reference) == bool(budget)


def test_creator_tool_failure_degrades_to_empty_reference():
    tools, engine = FakeJavaTools(fail=True), FakeEngine(("# 通用草稿\n", "待确认"))
    result = asyncio.run(run_agent(request("帮我写推荐商品的文章", context_product_id=7),
                                  engine, tools, settings()))
    assert result.workflow == "creator"
    assert [call[0] for call in tools.calls] == ["products.detail"]
    assert result.sources == [] and result.proposedAction is None
    system = engine.requests[0][1]
    assert CREATOR_RULES in system
    assert REFERENCE_HEADER not in system and "private tool details" not in system
    assert result.content == "# 通用草稿\n待确认"


def test_prompt_default_keeps_existing_behavior():
    for reference in ("", REFERENCE_HEADER + "商品事实\n" + REFERENCE_FOOTER):
        for has_context in (True, False):
            assert build(reference, has_context) == build(reference, has_context, workflow=None)
            assert build(reference, has_context) == build(reference, has_context, workflow="buyer")


@pytest.mark.parametrize("reference", ["商品事实", REFERENCE_HEADER + "商品事实\n" + REFERENCE_FOOTER])
def test_creator_prompt_keeps_reference_boundaries(reference):
    system = build(reference, False, workflow="creator")
    assert system.count(REFERENCE_HEADER) == system.count(REFERENCE_FOOTER) == 1
    assert "商品事实" in system and CREATOR_RULES in system


@pytest.mark.parametrize("path", ["/internal/v1/chat", "/internal/v1/chat/stream", "/internal/v1/agent/run"])
def test_creator_http_and_stream_return_draft_without_action(path, monkeypatch):
    tools, engine = FakeJavaTools(), FakeEngine(("# 建议标题\n", "草稿正文"))
    monkeypatch.setattr("app.main.JavaTools", lambda *args: tools)
    application = create_app(settings())
    with TestClient(application) as client:
        application.state.engine = engine
        body = {"user_id": "42", "session_id": "s1", "message": "帮我写一条社区动态"}
        if path.endswith("/run"):
            body["workflow"] = "creator"
        response = post(client, path, body)
    assert response.status_code == 200
    if path.endswith("/stream"):
        frames = events(response)
        assert [name for name, _ in frames] == ["delta", "delta", "done"]
        assert "".join(data["text"] for name, data in frames if name == "delta") == "# 建议标题\n草稿正文"
        result = frames[-1][1]
    else:
        result = response.json()
        assert result["content"] == "# 建议标题\n草稿正文"
        if path.endswith("/run"):
            assert result["workflow"] == "creator"
    assert result["sources"] == [] and result["proposedAction"] is None
    assert (result["promptTokens"], result["completionTokens"]) == (11, 6)
    assert tools.calls == []
    assert CREATOR_RULES in engine.requests[0][1]
