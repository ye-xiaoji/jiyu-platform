"""P1 收尾：Java 工具客户端、召回装配与引用过滤。

不访问真实 Java 或模型服务，全部用 httpx.MockTransport 模拟。
"""

import asyncio
import hashlib
import hmac
import json
import time

import httpx
import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from app.prompt import PROMPT_VERSION, build as build_prompt
from app.retrieval import collect, collect_sources
from app.tools import JavaTools, ToolError

SECRET = "test-only-internal-secret"
TOOL_SECRET = "test-only-tool-secret"
CHAT = {"user_id": "42", "session_id": "s1", "message": "有哪些陪护机器人商品"}


def settings(**kwargs):
    defaults = dict(engine="echo", model_base_url="", model_api_key="", model_name="")
    defaults.update(kwargs)
    return Settings(_env_file=None, internal_hmac_secret=SECRET, **defaults)


def tool_settings(**kwargs):
    return settings(
        engine="openai",
        model_base_url="https://model.invalid",
        model_api_key="mock-only",
        model_name="mock",
        java_internal_base_url="https://java.invalid",
        java_internal_secret=TOOL_SECRET,
        **kwargs,
    )


def signed(body, path="/internal/v1/chat"):
    timestamp = str(int(time.time()))
    message = f"{timestamp}\nPOST\n{path}\n{hashlib.sha256(body).hexdigest()}"
    return {
        "X-Internal-Timestamp": timestamp,
        "X-Internal-Signature": hmac.new(SECRET.encode(), message.encode(), hashlib.sha256).hexdigest(),
        "X-User-Id": "42", "X-Trace-Id": "test-trace", "Content-Type": "application/json",
    }


def envelope(data):
    return {"code": "OK", "message": "success", "data": data, "timestamp": "2026-12-10T00:00:00Z"}


def tool_signature(timestamp, method, path, body):
    payload = f"{timestamp}\n{method}\n{path}\n{hashlib.sha256(body).hexdigest()}"
    return hmac.new(TOOL_SECRET.encode(), payload.encode(), hashlib.sha256).hexdigest()


PRODUCT = {
    "id": 7, "title": "陪护机器人X", "brand": "机域", "categoryName": "服务机器人",
    "priceMinCents": 89900, "priceMaxCents": 129900, "stockLevel": "SUFFICIENT", "recommended": True,
}


def test_tool_client_signs_request_and_unwraps_envelope():
    captured = {}

    def handler(request):
        raw = request.content
        captured["path"] = request.url.path
        captured["signature"] = request.headers["X-Internal-Signature"]
        captured["timestamp"] = request.headers["X-Internal-Timestamp"]
        captured["user"] = request.headers["X-User-Id"]
        captured["raw"] = raw
        return httpx.Response(200, json=envelope({"items": [PRODUCT], "total": 1}))

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            result = await tools.search_products("42", "trace-1", "陪护机器人")
            return result

    result = asyncio.run(run())
    assert result["items"][0]["id"] == 7
    assert captured["path"] == "/internal/v1/tools/products/search"
    assert captured["user"] == "42"
    assert captured["signature"] == tool_signature(
        captured["timestamp"], "POST", captured["path"], captured["raw"]
    )


def test_tool_client_rejects_non_ok_envelope():
    def handler(request):
        return httpx.Response(200, json={"code": "NO", "message": "failed", "data": {}})

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            with pytest.raises(ToolError):
                await tools.cart_summary("42", "trace-1")

    asyncio.run(run())


def test_tool_audit_logs_name_and_count_without_query(caplog):
    def handler(request):
        return httpx.Response(200, json=envelope({"items": [PRODUCT], "total": 1}))

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            await JavaTools(tool_settings(), client).search_products("42", "trace-1", "陪护机器人")

    with caplog.at_level("INFO", logger="ai_service"):
        asyncio.run(run())
    assert "products.search" in caplog.text
    assert "陪护机器人" not in caplog.text


def test_tool_failure_degrades_to_empty_retrieval():
    def handler(request):
        raise httpx.ConnectTimeout("boom")

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            return await collect(tools, "42", "trace-1", "有哪些商品", None, 3)

    retrieval = asyncio.run(run())
    assert retrieval.sources == [] and retrieval.reference == ""


def test_search_blocked_when_context_product_present_without_comparison():
    calls = []

    def handler(request):
        calls.append(request.url.path)
        if request.url.path.endswith("/products/9"):
            return httpx.Response(200, json=envelope(
                {"id": 9, "title": "主题商品", "brand": "机域", "categoryName": "服务机器人",
                 "minEnabledSkuPriceCents": 59900, "skus": []}
            ))
        return httpx.Response(200, json=envelope({"items": [PRODUCT], "total": 1}))

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            return await collect(tools, "42", "trace-1", "这个商品多少钱", 9, 3)

    retrieval = asyncio.run(run())
    assert calls == ["/internal/v1/tools/products/9"]
    assert [source["id"] for source in retrieval.sources] == [9]
    assert "主题商品" in retrieval.reference


def test_comparison_keyword_allows_extra_product_search():
    calls = []

    def handler(request):
        calls.append(request.url.path)
        if request.url.path.endswith("/products/9"):
            return httpx.Response(200, json=envelope(
                {"id": 9, "title": "主题商品", "brand": "机域", "categoryName": "服务机器人",
                 "minEnabledSkuPriceCents": 59900, "skus": []}
            ))
        return httpx.Response(200, json=envelope({"items": [PRODUCT], "total": 1}))

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            return await collect(tools, "42", "trace-1", "这个商品和其他商品对比一下", 9, 3)

    retrieval = asyncio.run(run())
    assert "/internal/v1/tools/products/search" in calls
    assert [source["id"] for source in retrieval.sources] == [9, 7]


def test_tool_budget_caps_calls():
    calls = []

    def handler(request):
        calls.append(request.url.path)
        return httpx.Response(200, json=envelope({"items": [], "total": 0}))

    async def run():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            tools = JavaTools(tool_settings(), client)
            return await collect(tools, "42", "trace-1", "商品 文章 购物车", 9, 1)

    asyncio.run(run())
    assert len(calls) == 1


def test_prompt_switches_between_refusal_and_reference():
    empty = build_prompt("", False)
    assert "不要编造价格、库存或内容" in empty
    reference = build_prompt("【数据库参考资料】\nx", True)
    assert "只能来自参考资料" in reference
    assert "主题商品" in reference


def test_sources_keep_only_cited_and_fall_back_to_injected():
    injected = [
        {"type": "PRODUCT", "id": 1, "title": "陪护 机器人"},
        {"type": "ARTICLE", "id": 2, "title": "选型指南"},
    ]
    assert collect_sources(injected, "推荐陪护机器人") == [injected[0]]
    assert collect_sources(injected, "完全不提标题") == injected
    assert collect_sources([], "任意回答") == []


def test_stream_done_carries_sources_model_and_prompt_version():
    captured = {}

    def handler(request):
        if request.url.path.startswith("/internal/v1/tools/"):
            return httpx.Response(200, json=envelope({"items": [PRODUCT], "total": 1}))
        assert "/chat/completions" in request.url.path
        captured["system"] = json.loads(request.content)["messages"][0]
        return httpx.Response(200, headers={"Content-Type": "text/event-stream"}, text=(
            'data: {"choices":[{"delta":{"content":"推荐陪护机器人X"}}]}\n\n'
            'data: {"choices":[],"usage":{"prompt_tokens":11,"completion_tokens":6}}\n\n'
            'data: [DONE]\n\n'
        ))

    body = json.dumps(CHAT, ensure_ascii=False).encode()
    with TestClient(create_app(tool_settings(), httpx.MockTransport(handler))) as client:
        response = client.post("/internal/v1/chat/stream", content=body,
                               headers=signed(body, "/internal/v1/chat/stream"))
        blocks = [block for block in response.text.strip().split("\n\n")]
        done = json.loads([line for line in blocks[-1].splitlines() if line.startswith("data: ")][0][6:])

    assert captured["system"]["role"] == "system"
    assert "【数据库参考资料】" in captured["system"]["content"]
    assert done["sources"] == [{"type": "PRODUCT", "id": 7, "title": "陪护机器人X"}]
    assert done["model"] == "mock"
    assert done["promptVersion"] == PROMPT_VERSION
