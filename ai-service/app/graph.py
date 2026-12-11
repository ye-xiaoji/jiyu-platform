"""无持久状态的规则路由图；业务事实由 Java 只读工具提供。"""

from collections.abc import AsyncIterator
from contextlib import aclosing
from typing import Literal, TypedDict

from langgraph.config import get_stream_writer
from langgraph.graph import END, START, StateGraph

from app.agent import _contains_any, _intent, _write_proposal, WRITE_KEYWORDS
from app.config import Settings
from app.engines import Delta, Engine, Usage
from app.errors import DomainError
from app.prompt import PROMPT_VERSION, build
from app.retrieval import DOCUMENT_HINTS, CART_HINTS, ORDER_HINTS, EMPTY, collect, collect_sources
from app.schemas import AgentRequest, ChatRequest, ChatResponse, HistoryMessage, ProposedAction
from app.tools import JavaTools, ReadOnlyTools


SUPPORT_HINTS = (
    "故障", "报错", "无法启动", "不能启动", "异常", "排查", "维修", "售后", "保修",
    "说明书", "手册", "升级失败", "连不上", "没反应",
)

CREATOR_HINTS = (
    "帮我写", "写一条", "写个", "草稿", "文案", "润色", "改写", "扩写", "续写",
    "生成标题", "生成摘要", "发一条动态", "发文章",
)

ADMIN_HINTS = (
    "管理端", "后台数据", "运营数据", "订单量", "销售额", "待处理订单", "用户总数", "库存预警", "内容审核数据",
)


class AgentState(TypedDict):
    user_id: int | str
    session_id: int | str
    trace_id: str
    message: str
    context_product_id: int | str | None
    history: list[HistoryMessage]
    workflow: str
    intent: str
    reference: str
    sources: list[dict]
    answer: str
    prompt_tokens: int
    completion_tokens: int
    proposed_action: ProposedAction | None
    tool_calls: list[dict]


class AgentResult(ChatResponse):
    workflow: Literal["buyer", "support", "creator", "admin", "fallback"]
    intent: str
    toolCalls: list[dict]


def initial_state(request: ChatRequest | AgentRequest) -> AgentState:
    return AgentState(
        user_id=request.user_id, session_id=request.session_id,
        trace_id=request.trace_id or "unknown", message=request.message,
        context_product_id=request.context_product_id, history=request.history,
        workflow=getattr(request, "workflow", "auto"), intent="", reference="", sources=[],
        answer="", prompt_tokens=0, completion_tokens=0, proposed_action=None, tool_calls=[],
    )


async def route(state: AgentState) -> dict:
    """强管理意图进入只读概览，其余沿用写动作、创作、导购与故障路由。"""
    message = state["message"]
    intent = _intent(message)
    proposal = _write_proposal(message, state["context_product_id"])
    workflow = state["workflow"]
    # 显式工作流也必须具有强管理意图，避免普通商品或故障问题误入概览。
    if workflow == "admin":
        workflow = "auto"
    if _contains_any(message, ADMIN_HINTS):
        workflow = "admin"
    elif _contains_any(message, WRITE_KEYWORDS):
        workflow = "buyer"
    elif _contains_any(message, CREATOR_HINTS):
        workflow = "creator"
    elif workflow == "auto":
        if _contains_any(message, SUPPORT_HINTS + ORDER_HINTS):
            workflow = "support"
        elif intent != "fallback" or state["context_product_id"] is not None or _contains_any(message, CART_HINTS + DOCUMENT_HINTS):
            workflow = "buyer"
        else:
            workflow = "fallback"
    if workflow == "admin":
        intent = "admin_overview"
        proposal = None
    elif workflow == "creator":
        intent = "community_creation"
        proposal = None
    elif workflow == "support":
        intent = "technical_support"
    elif workflow == "buyer" and intent == "fallback":
        intent = "product_lookup"
    return {"workflow": workflow, "intent": intent, "proposed_action": proposal}


def create_graph(engine: Engine, tools: JavaTools, settings: Settings):
    async def buyer(state: AgentState) -> dict:
        return {"reference": "", "sources": []}

    async def support(state: AgentState) -> dict:
        return {"reference": "", "sources": []}

    async def creator(state: AgentState) -> dict:
        return {"reference": "", "sources": [], "proposed_action": None}

    async def admin(state: AgentState) -> dict:
        return {"reference": "", "sources": [], "proposed_action": None}

    async def fallback(state: AgentState) -> dict:
        return {"reference": "", "sources": [], "tool_calls": []}

    async def retrieve(state: AgentState) -> dict:
        bound = ReadOnlyTools(tools, str(state["user_id"]), state["trace_id"])
        try:
            retrieval = await collect(
                bound, str(state["user_id"]), state["trace_id"], state["message"],
                state["context_product_id"], settings.max_tool_calls, workflow=state["workflow"],
            )
        except Exception:
            # 任意工具或响应解析失败都不把异常详情放入提示词或日志。
            retrieval = EMPTY
        return {"reference": retrieval.reference, "sources": retrieval.sources, "tool_calls": bound.calls}

    async def respond(state: AgentState) -> dict:
        request = ChatRequest(
            user_id=state["user_id"], session_id=state["session_id"], trace_id=state["trace_id"],
            message=state["message"], context_product_id=state["context_product_id"], history=state["history"],
        )
        system = build(state["reference"], state["workflow"] == "buyer" and state["context_product_id"] is not None,
                       workflow=state["workflow"])
        writer = get_stream_writer()
        parts: list[str] = []
        usage = Usage()
        async with aclosing(engine.stream(request, system)) as events:
            async for event in events:
                if isinstance(event, Delta):
                    parts.append(event.text)
                    # 逐段写出上游事件，节点完成前消费者即可收到 delta。
                    writer(("delta", {"text": event.text}))
                else:
                    usage = event
        answer = "".join(parts)
        return {"answer": answer, "sources": collect_sources(state["sources"], answer),
                "prompt_tokens": usage.prompt_tokens, "completion_tokens": usage.completion_tokens}

    graph = StateGraph(AgentState)
    for name, node in (("route", route), ("buyer", buyer), ("support", support), ("creator", creator), ("admin", admin),
                       ("fallback", fallback), ("retrieve", retrieve), ("respond", respond)):
        graph.add_node(name, node)
    graph.add_edge(START, "route")
    graph.add_conditional_edges("route", lambda state: state["workflow"],
                                {"buyer": "buyer", "support": "support", "creator": "creator", "admin": "admin", "fallback": "fallback"})
    graph.add_edge("buyer", "retrieve")
    graph.add_edge("support", "retrieve")
    graph.add_edge("creator", "retrieve")
    graph.add_edge("admin", "retrieve")
    graph.add_edge("fallback", "respond")
    graph.add_edge("retrieve", "respond")
    graph.add_edge("respond", END)
    # 每轮独立编译与执行，不配置 checkpointer；历史只来自 Java 请求。
    return graph.compile()


def result_of(state: AgentState, settings: Settings) -> AgentResult:
    return AgentResult(
        content=state["answer"], sources=state["sources"], promptTokens=state["prompt_tokens"],
        completionTokens=state["completion_tokens"], model=settings.model_name.strip() or settings.engine,
        promptVersion=PROMPT_VERSION, proposedAction=state["proposed_action"],
        workflow=state["workflow"], intent=state["intent"], toolCalls=state["tool_calls"],
    )


async def run_agent(request: ChatRequest | AgentRequest, engine: Engine,
                    tools: JavaTools, settings: Settings) -> AgentResult:
    state = await create_graph(engine, tools, settings).ainvoke(initial_state(request))
    return result_of(state, settings)


async def stream_agent(request: ChatRequest | AgentRequest, engine: Engine,
                       tools: JavaTools, settings: Settings) -> AsyncIterator[tuple[str, dict]]:
    state = initial_state(request)
    try:
        graph = create_graph(engine, tools, settings)
        async with aclosing(graph.astream(state, stream_mode=["custom", "updates"])) as events:
            async for mode, chunk in events:
                if mode == "custom":
                    yield chunk
                else:
                    for update in chunk.values():
                        state.update(update)
        result = result_of(state, settings)
        yield "done", result.model_dump(exclude={"content", "workflow", "intent", "toolCalls"})
    except DomainError as error:
        yield "error", {"code": "AI_UNAVAILABLE", "message": error.message}
    except Exception:
        yield "error", {"code": "AI_UNAVAILABLE", "message": "AI service unavailable"}
