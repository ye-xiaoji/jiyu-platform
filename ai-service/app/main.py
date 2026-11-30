import asyncio
import json
import logging
import time
from contextlib import aclosing, asynccontextmanager

import httpx
from fastapi import Depends, FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse, StreamingResponse
from starlette.exceptions import HTTPException

from app.config import Settings
from app.engines import Delta, Usage, create_engine
from app.errors import DomainError, InternalAuthError
from app.schemas import ChatRequest, ChatResponse
from app.security import InternalContext, internal_auth

logger = logging.getLogger("ai_service")


def sse(event: str, data: dict) -> str:
    return f"event: {event}\ndata: {json.dumps(data, ensure_ascii=False)}\n\n"


def create_app(settings: Settings | None = None, transport=None) -> FastAPI:
    @asynccontextmanager
    async def lifespan(app: FastAPI):
        # 在启动阶段验证必填密钥；导入模块本身不读取环境或调用外部服务。
        app.state.settings = settings or Settings()
        async with httpx.AsyncClient(transport=transport) as client:
            app.state.engine = create_engine(app.state.settings, client)
            yield

    app = FastAPI(lifespan=lifespan)

    @app.exception_handler(InternalAuthError)
    async def auth_error(request, error):
        return JSONResponse(status_code=401, content={
            "code": "INTERNAL_AUTH_FAILED", "message": "Internal authentication failed",
        })

    @app.exception_handler(DomainError)
    async def domain_error(request, error):
        return JSONResponse(status_code=503, content={"code": error.code, "message": error.message})

    @app.exception_handler(RequestValidationError)
    async def validation_error(request, error):
        return JSONResponse(status_code=422, content={"code": "INVALID_REQUEST", "message": "Invalid request"})

    @app.exception_handler(HTTPException)
    async def http_error(request, error):
        return JSONResponse(status_code=error.status_code, content={"code": "HTTP_ERROR", "message": "Request failed"})

    @app.exception_handler(Exception)
    async def unexpected_error(request, error):
        return JSONResponse(status_code=500, content={"code": "INTERNAL_ERROR", "message": "Internal service error"})

    def audit(context: InternalContext, started: float, usage: Usage, status: str):
        # JSON 转义防止换行注入；只记录约定元数据，绝不包含正文或异常堆栈。
        logger.info(json.dumps({
            "trace_id": context.trace_id, "user_id": context.user_id,
            "engine": app.state.settings.engine, "duration_ms": round((time.monotonic() - started) * 1000),
            "promptTokens": usage.prompt_tokens, "completionTokens": usage.completion_tokens,
            "status": status,
        }))

    @app.get("/health")
    async def health():
        return {"status": "ok"}

    @app.get("/ready")
    async def ready():
        config = app.state.settings
        return {"status": "ready", "engine": config.engine, "modelConfigured": config.model_configured}

    @app.post("/internal/v1/chat", response_model=ChatResponse)
    async def chat(body: ChatRequest, context: InternalContext = Depends(internal_auth)):
        started, usage, status = time.monotonic(), Usage(), "error"
        try:
            result = await app.state.engine.complete(body)
            usage, status = Usage(result.promptTokens, result.completionTokens), "ok"
            return result
        finally:
            audit(context, started, usage, status)

    @app.post("/internal/v1/chat/stream")
    async def stream(body: ChatRequest, context: InternalContext = Depends(internal_auth)):
        async def generate():
            started, usage, status = time.monotonic(), Usage(), "error"
            try:
                async with aclosing(app.state.engine.stream(body)) as events:
                    async for event in events:
                        if isinstance(event, Delta):
                            yield sse("delta", {"text": event.text})
                        else:
                            usage = event
                yield sse("done", {"sources": [], "promptTokens": usage.prompt_tokens,
                                   "completionTokens": usage.completion_tokens})
                status = "ok"
            except asyncio.CancelledError:
                status = "cancelled"
                raise
            except DomainError as error:
                yield sse("error", {"code": "AI_UNAVAILABLE", "message": error.message})
            except Exception:
                yield sse("error", {"code": "AI_UNAVAILABLE", "message": "AI service unavailable"})
            finally:
                audit(context, started, usage, status)

        return StreamingResponse(generate(), media_type="text/event-stream", headers={"Cache-Control": "no-cache"})

    return app


app = create_app()
