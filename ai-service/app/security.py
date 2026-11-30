import hashlib
import hmac
import re
import time
from dataclasses import dataclass

from fastapi import Request

from app.errors import InternalAuthError


@dataclass(frozen=True)
class InternalContext:
    # 仅用于日志/上下文；用户授权仍由 Java 侧执行。
    user_id: str
    trace_id: str


async def internal_auth(request: Request) -> InternalContext:
    timestamp = request.headers.get("X-Internal-Timestamp", "")
    signature = request.headers.get("X-Internal-Signature", "")
    user_id = request.headers.get("X-User-Id", "")
    trace_id = request.headers.get("X-Trace-Id", "")
    settings = request.app.state.settings
    if not re.fullmatch(r"[0-9]{1,12}", timestamp):
        raise InternalAuthError()
    if abs(time.time() - int(timestamp)) > settings.allowed_clock_skew_seconds:
        raise InternalAuthError()
    if not user_id or not trace_id or not re.fullmatch(r"[0-9a-f]{64}", signature):
        raise InternalAuthError()
    raw_body = await request.body()
    payload = f"{timestamp}\n{request.method.upper()}\n{request.url.path}\n{hashlib.sha256(raw_body).hexdigest()}"
    expected = hmac.new(
        settings.internal_hmac_secret.get_secret_value().encode(), payload.encode(), hashlib.sha256
    ).hexdigest()
    if not hmac.compare_digest(expected, signature):
        raise InternalAuthError()
    context = InternalContext(user_id, trace_id)
    request.state.internal_context = context
    return context
