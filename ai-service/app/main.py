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
from app.graph import AgentResult, run_agent, stream_agent
from app.engines import Usage, create_engine
from app.errors import DomainError, InternalAuthError
from app.manuals import ManualIndex
from app.schemas import AgentRequest, ChatRequest, ChatResponse
from app.security import InternalContext, internal_auth
from app.tools import JavaTools

logger = logging.getLogger("ai_service")


def sse(event: str, data: dict) -> str:
    return f"event: {event}\ndata: {json.dumps(data, ensure_ascii=False)}\n\n"


def create_app(settings: Settings | None = None, transport=None) -> FastAPI:
    @asynccontextmanager
    async def lifespan(app: FastAPI):
        # 在启动阶段验证必填密钥；导入模块本身不读取环境或调用外部服务。
        app.state.settings = settings or Settings()
        app.state.manuals = ManualIndex(app.state.settings)
        # 预热放到后台：模型首次下载或数据库不可用时不阻塞健康检查；失败只降级手册检索。
        app.state.manual_warmup = asyncio.create_task(asyncio.to_thread(app.state.manuals.warmup))
        async with httpx.AsyncClient(transport=transport) as client:
            app.state.client = client
            app.state.engine = create_engine(app.state.settings, client)
            try:
                yield
            finally:
                app.state.manuals.close()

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
        return {
            "status": "ready", "engine": config.engine, "modelConfigured": config.model_configured,
            "manualsConfigured": app.state.manuals.configured,
            "manualsLoaded": app.state.manuals.loaded,
        }

    def authenticated_body(body: ChatRequest | AgentRequest, context: InternalContext):
        # 用户必须与 HMAC 上下文一致；工具追踪统一使用经过鉴权的请求头。
        if str(body.user_id) != context.user_id:
            raise InternalAuthError()
        return body.model_copy(update={"trace_id": context.trace_id})

    async def execute(body: ChatRequest | AgentRequest, context: InternalContext):
        started, usage, status = time.monotonic(), Usage(), "error"
        try:
            result = await run_agent(
                authenticated_body(body, context), app.state.engine,
                JavaTools(app.state.settings, app.state.client, app.state.manuals), app.state.settings,
            )
            usage, status = Usage(result.promptTokens, result.completionTokens), "ok"
            return result
        finally:
            audit(context, started, usage, status)

    @app.post("/internal/v1/chat", response_model=ChatResponse)
    async def chat(body: ChatRequest, context: InternalContext = Depends(internal_auth)):
        return await execute(body, context)

    @app.post("/internal/v1/chat/stream")
    async def stream(body: ChatRequest, context: InternalContext = Depends(internal_auth)):
        body = authenticated_body(body, context)

        async def generate():
            started, usage, status = time.monotonic(), Usage(), "error"
            try:
                async with aclosing(stream_agent(
                    body, app.state.engine, JavaTools(app.state.settings, app.state.client, app.state.manuals),
                    app.state.settings,
                )) as events:
                    async for name, data in events:
                        if name == "done":
                            usage = Usage(data["promptTokens"], data["completionTokens"])
                            status = "ok"
                        yield sse(name, data)
            except asyncio.CancelledError:
                status = "cancelled"
                raise
            finally:
                audit(context, started, usage, status)

        return StreamingResponse(generate(), media_type="text/event-stream", headers={"Cache-Control": "no-cache"})

    @app.post("/internal/v1/agent/run", response_model=AgentResult)
    async def agent_run(body: AgentRequest, context: InternalContext = Depends(internal_auth)):
        return await execute(body, context)

    return app


app = create_app()
