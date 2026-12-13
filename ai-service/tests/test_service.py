import hashlib
import hmac
import json
import time

import httpx
import pytest
from fastapi.testclient import TestClient
from pydantic import ValidationError

from app.config import Settings
from app.main import create_app

SECRET = "test-only-internal-secret"
CHAT = {"user_id": "42", "session_id": "s1", "message": "这是离线回显测试消息，包含足够长度以验证分段顺序。"}


def settings(**kwargs):
    defaults = dict(engine="echo", model_base_url="", model_api_key="", model_name="")
    defaults.update(kwargs)
    return Settings(_env_file=None, internal_hmac_secret=SECRET, **defaults)


def signed(body, path="/internal/v1/chat", timestamp=None, method="POST"):
    timestamp = str(timestamp if timestamp is not None else int(time.time()))
    message = f"{timestamp}\n{method}\n{path}\n{hashlib.sha256(body).hexdigest()}"
    return {
        "X-Internal-Timestamp": timestamp,
        "X-Internal-Signature": hmac.new(SECRET.encode(), message.encode(), hashlib.sha256).hexdigest(),
        "X-User-Id": "42", "X-Trace-Id": "test-trace", "Content-Type": "application/json",
    }


def post(client, path="/internal/v1/chat", data=None):
    body = json.dumps(CHAT if data is None else data, ensure_ascii=False).encode()
    return client.post(path, content=body, headers=signed(body, path))


def events(response):
    assert response.headers["content-type"].startswith("text/event-stream")
    return [(block.splitlines()[0][7:], json.loads(block.splitlines()[1][6:]))
            for block in response.text.strip().split("\n\n")]


def test_missing_secret_fails_startup(monkeypatch):
    monkeypatch.delenv("INTERNAL_HMAC_SECRET", raising=False)
    with pytest.raises(ValidationError):
        with TestClient(create_app()):
            pass


def test_health_and_ready():
    with TestClient(create_app(settings(engine="echo"))) as client:
        assert client.get("/health").json() == {"status": "ok"}
        response = client.get("/ready")
        assert response.status_code == 200
        assert response.json() == {"status": "ready", "engine": "echo", "modelConfigured": False,
                                   "manualsConfigured": False, "manualsLoaded": False}


@pytest.mark.parametrize("failure", ["missing", "wrong", "expired", "future", "malformed", "body", "path", "method", "user", "trace"])
def test_internal_auth_rejects(failure):
    body = json.dumps(CHAT).encode()
    headers = signed(body)
    if failure == "missing":
        headers = {}
    elif failure == "wrong":
        headers["X-Internal-Signature"] = "0" * 64
    elif failure in ("expired", "future"):
        headers = signed(body, timestamp=int(time.time()) + (1000 if failure == "future" else -1000))
    elif failure == "malformed":
        headers["X-Internal-Timestamp"] = "not-a-timestamp"
    elif failure == "body":
        headers = signed(b"different body")
    elif failure == "path":
        headers = signed(body, path="/other")
    elif failure == "method":
        headers = signed(body, method="GET")
    elif failure == "user":
        del headers["X-User-Id"]
    elif failure == "trace":
        del headers["X-Trace-Id"]
    with TestClient(create_app(settings())) as client:
        response = client.post("/internal/v1/chat", content=body, headers=headers)
        assert response.status_code == 401
        assert response.json() == {"code": "INTERNAL_AUTH_FAILED", "message": "Internal authentication failed"}


def test_echo_complete_and_stream(caplog):
    with TestClient(create_app(settings())) as client, caplog.at_level("INFO", logger="ai_service"):
        response = post(client)
        assert response.status_code == 200
        assert response.json() == {"content": CHAT["message"], "sources": [], "promptTokens": 0,
                                   "completionTokens": 0, "model": "echo", "promptVersion": "p1-3", "proposedAction": None}
        stream = events(post(client, "/internal/v1/chat/stream"))
        assert len(stream) > 2
        assert all(name == "delta" for name, _ in stream[:-1])
        assert "".join(data["text"] for _, data in stream[:-1]) == CHAT["message"]
        assert stream[-1] == ("done", {"sources": [], "promptTokens": 0, "completionTokens": 0,
                                       "model": "echo", "promptVersion": "p1-3", "proposedAction": None})
    assert CHAT["message"] not in caplog.text
    assert SECRET not in caplog.text


def model_settings():
    return settings(engine="openai", model_base_url="https://model.invalid", model_api_key="mock-only", model_name="mock")


def test_openai_mock_sse_usage():
    def handler(request):
        assert str(request.url) == "https://model.invalid/v1/chat/completions"
        payload = json.loads(request.content)
        assert payload["stream"] is True
        assert payload["max_tokens"] == 2048
        assert "user_id" not in payload
        return httpx.Response(200, headers={"Content-Type": "text/event-stream"}, text=(
            ': keepalive\n\ndata: {"choices":[{"delta":{"content":"你好"}}]}\n\n'
            'data: {"choices":[{"delta":{"content":"世界"}}]}\n\n'
            'data: {"choices":[],"usage":{"prompt_tokens":7,"completion_tokens":4}}\n\n'
            'data: [DONE]\n\n'
        ))
    with TestClient(create_app(model_settings(), httpx.MockTransport(handler))) as client:
        assert client.get("/ready").json()["modelConfigured"] is True
        response = post(client)
        assert response.json() == {"content": "你好世界", "sources": [], "promptTokens": 7,
                                   "completionTokens": 4, "model": "mock", "promptVersion": "p1-3", "proposedAction": None}
        stream = events(post(client, "/internal/v1/chat/stream"))
        assert [name for name, _ in stream] == ["delta", "delta", "done"]
        assert stream[-1][1] == {"sources": [], "promptTokens": 7, "completionTokens": 4,
                                 "model": "mock", "promptVersion": "p1-3", "proposedAction": None}


@pytest.mark.parametrize("kind", ["http", "invalid_json", "truncated", "timeout", "invalid_choices", "invalid_delta"])
def test_openai_failures_are_safe_error_events(kind):
    def handler(request):
        if kind == "timeout":
            raise httpx.ReadTimeout("private upstream details", request=request)
        return httpx.Response(503 if kind == "http" else 200, text={
            "http": "private upstream details", "invalid_json": "data: invalid\n\n",
            "truncated": "", "invalid_choices": 'data: {"choices":null}\n\n',
            "invalid_delta": 'data: {"choices":[{"delta":null}]}\n\n',
        }[kind])
    with TestClient(create_app(model_settings(), httpx.MockTransport(handler))) as client:
        response = post(client)
        assert response.status_code == 503
        assert response.json() == {"code": "AI_UNAVAILABLE", "message": "AI service unavailable"}
        stream = events(post(client, "/internal/v1/chat/stream"))
        assert stream == [("error", {"code": "AI_UNAVAILABLE", "message": "AI service unavailable"})]


def test_openai_unconfigured_does_not_echo():
    def no_network(request):
        pytest.fail("unconfigured engine must not call upstream")
    with TestClient(create_app(settings(engine="openai", model_api_key=""), httpx.MockTransport(no_network))) as client:
        assert client.get("/ready").json()["modelConfigured"] is False
        response = post(client)
        assert response.status_code == 503
        assert response.json()["code"] == "AI_NOT_CONFIGURED"
        stream = events(post(client, "/internal/v1/chat/stream"))
        assert [name for name, _ in stream] == ["error"]
        assert stream[0][1]["message"] == "Model is not configured"


def test_stream_unexpected_failure_is_redacted():
    class BrokenEngine:
        async def stream(self, request, system=None):
            raise RuntimeError("private prompt and credentials")
            yield
    application = create_app(settings())
    with TestClient(application) as client:
        application.state.engine = BrokenEngine()
        stream = events(post(client, "/internal/v1/chat/stream"))
        assert stream == [("error", {"code": "AI_UNAVAILABLE", "message": "AI service unavailable"})]


def test_validation_does_not_echo_body():
    with TestClient(create_app(settings())) as client:
        response = post(client, data={"private": "do not expose"})
        assert response.status_code == 422
        assert response.json() == {"code": "INVALID_REQUEST", "message": "Invalid request"}


def test_buyer_agent_plans_read_only_tools_and_no_facts():
    body_data = {
        "user_id": "42", "session_id": "s1", "message": "预算 5000 元，推荐适合家庭的机器人",
        "workflow": "buyer", "context_product_id": "17",
    }
    def no_facts(request):
        assert request.url.host == "java.invalid"
        return httpx.Response(200, json={"code": "OK", "data": {"items": []}})

    config = settings(java_internal_base_url="https://java.invalid",
                      java_internal_secret="test-tools-only")
    with TestClient(create_app(config, httpx.MockTransport(no_facts))) as client:
        response = post(client, "/internal/v1/agent/run", body_data)
    assert response.status_code == 200
    data = response.json()
    assert data["workflow"] == "buyer"
    assert data["content"] == body_data["message"]
    assert data["promptTokens"] == data["completionTokens"] == 0
    assert [call["name"] for call in data["toolCalls"]] == ["products.detail", "products.search"]
    assert all(call["kind"] == "read" for call in data["toolCalls"])
    assert data["sources"] == []


def test_buyer_agent_proposes_writes_without_executing_them():
    body_data = {"user_id": "42", "session_id": "s1", "message": "把这款加入购物车"}
    with TestClient(create_app(settings())) as client:
        response = post(client, "/internal/v1/agent/run", body_data)
    assert response.status_code == 200
    data = response.json()
    assert data["proposedAction"] == {
        "type": "add_to_cart", "status": "requires_confirmation", "payload": {"message": body_data["message"]}
    }
    assert data["workflow"] == "buyer"
    assert data["toolCalls"] == []
    assert data["content"] == body_data["message"]


def test_buyer_agent_keeps_purchase_intent_as_a_confirmation_proposal():
    body_data = {"user_id": "42", "session_id": "s1", "message": "提交购买意向"}
    with TestClient(create_app(settings())) as client:
        response = post(client, "/internal/v1/agent/run", body_data)
    assert response.status_code == 200
    assert response.json()["proposedAction"]["type"] == "create_purchase_intent"


def test_agent_fallback_does_not_call_tools():
    body_data = {"user_id": "42", "session_id": "s1", "message": "你好"}
    with TestClient(create_app(settings())) as client:
        response = post(client, "/internal/v1/agent/run", body_data)
    assert response.status_code == 200
    assert response.json() == {
        "workflow": "fallback", "intent": "fallback",
        "content": "你好", "toolCalls": [], "sources": [],
        "proposedAction": None, "promptTokens": 0, "completionTokens": 0,
        "model": "echo", "promptVersion": "p1-3",
    }


def test_agent_auth_is_required():
    body = json.dumps({"user_id": "42", "session_id": "s1", "message": "推荐机器人"}).encode()
    with TestClient(create_app(settings())) as client:
        response = client.post("/internal/v1/agent/run", content=body, headers={"Content-Type": "application/json"})
    assert response.status_code == 401


def test_agent_rejects_body_user_mismatch():
    body = json.dumps({"user_id": "43", "session_id": "s1", "message": "推荐机器人"}).encode()
    with TestClient(create_app(settings())) as client:
        response = client.post("/internal/v1/agent/run", content=body,
                               headers=signed(body, "/internal/v1/agent/run"))
    assert response.status_code == 401


@pytest.mark.parametrize("product_id", [None, 7, "7"])
def test_proposal_payload_context_and_message_limit(product_id):
    from app.agent import _write_proposal, build_agent_plan
    from app.schemas import AgentRequest
    message = "提交购买意向" + "测" * 600
    proposal = _write_proposal(message, product_id)
    assert proposal.payload["message"] == message[:500]
    assert proposal.type == "create_purchase_intent"
    assert proposal.status == "requires_confirmation"
    if product_id is None:
        assert "productId" not in proposal.payload
    else:
        assert proposal.payload["productId"] == 7
        assert isinstance(proposal.payload["productId"], int)
    plan = build_agent_plan(AgentRequest(user_id=42, session_id=1, message=message,
                                       context_product_id=product_id))
    assert plan.proposedAction == proposal


@pytest.mark.parametrize("product_id", [None, 7])
def test_agent_endpoint_proposal_payload(product_id):
    body = {"user_id": "42", "session_id": "s1", "message": "提交购买意向",
            "context_product_id": product_id}
    with TestClient(create_app(settings())) as client:
        response = post(client, "/internal/v1/agent/run", body)
    assert response.status_code == 200
    payload = response.json()["proposedAction"]["payload"]
    assert payload["message"] == body["message"]
    assert payload == ({"message": body["message"]} if product_id is None
                       else {"message": body["message"], "productId": product_id})
