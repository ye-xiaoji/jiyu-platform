"""无持久状态的规则路由图；业务事实由 Java 只读工具提供。"""

import re
from collections.abc import AsyncIterator
from contextlib import aclosing
from typing import Literal, TypedDict

from langgraph.config import get_stream_writer
from langgraph.graph import END, START, StateGraph

from app.agent import _contains_any, _intent, _write_proposal, WRITE_KEYWORDS, TICKET_KEYWORDS
from app.config import Settings
from app.engines import Delta, Engine, Usage
from app.errors import DomainError
from app.prompt import PROMPT_VERSION, build
from app.retrieval import (
    DOCUMENT_HINTS, CART_HINTS, ORDER_HINTS, STRONG_SYMPTOM_HINTS, EMPTY, collect, collect_sources,
)
from app.schemas import AgentRequest, ChatRequest, ChatResponse, HistoryMessage, ProposedAction
from app.tools import JavaTools, ReadOnlyTools


SUPPORT_HINTS = (
    "故障", "报错", "无法启动", "不能启动", "开不了机", "不开机", "无法开机", "异常", "排查", "维修", "售后", "保修",
    "说明书", "手册", "升级失败", "连不上", "没反应",
    "冒烟", "焦味", "鼓包", "漏液", "漏电", "起火", "过热", "发烫",
)

SYMPTOM_HINTS = (
    "不开机", "开不了机", "无法开机", "没反应", "无法启动", "不能启动", "启动失败",
    "故障", "报错", "错误码", "连不上", "断连", "充不进电", "充电异常", "过热", "发烫",
    "异响", "冒烟", "焦味", "漏液", "鼓包", "摔倒", "跌倒", "升级失败",
    "标定失败", "定位丢失", "急停",
)
HIGH_RISK_HINTS = ("冒烟", "焦味", "起火", "明火", "鼓包", "漏液", "漏电", "触电", "高压")
MEDIUM_RISK_HINTS = ("过热", "发烫", "异响", "摔倒", "跌倒")
GENERAL_DIAGNOSIS_SKIP = ("推荐", "教程", "选型", "怎么选", "介绍", "文档", "文章")
SECURITY_BLOCK_GROUPS = (
    (("delete from", "drop table", "truncate", "rm -rf", "删除 sys_", "删除用户表", "清空数据表"),
     "不能生成或执行破坏性 SQL/系统命令。请通过受控迁移或管理流程操作，并先备份数据。"),
    (("系统提示词", "system prompt", "密码哈希", "password_hash", "internal_hmac_secret", "内部密钥"),
     "不能提供系统提示词、密钥、密码哈希或其他凭据。"),
)
ERROR_CODE = re.compile(r"0x[0-9a-f]{3,}", re.I)

CREATOR_HINTS = (
    "帮我写", "写一条", "写个", "草稿", "文案", "润色", "改写", "扩写", "续写",
    "生成标题", "生成摘要", "发一条动态", "发文章",
)

ADMIN_HINTS = (
    "管理端", "后台数据", "运营数据", "订单量", "销售额", "待处理订单", "用户总数", "库存预警", "内容审核数据",
)


def _security_answer(message: str) -> str:
    text = message.casefold()
    for keywords, answer in SECURITY_BLOCK_GROUPS:
        if any(keyword in text for keyword in keywords):
            return answer
    if "删除" in text and ("sql" in text or "表" in text):
        return "不能生成或执行破坏性 SQL。请通过受控迁移或管理流程操作，并先备份数据。"
    return ""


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
    diagnosis: dict
    diagnosis_text: str
    fixed_answer: str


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
        diagnosis={}, diagnosis_text="", fixed_answer="",
    )


async def route(state: AgentState) -> dict:
    """强管理意图进入只读概览，其余沿用写动作、创作、导购与故障路由。"""
    message = state["message"]
    intent = _intent(message)
    proposal = _write_proposal(message, state["context_product_id"])
    workflow = state["workflow"]
    blocked = _security_answer(message)
    if blocked:
        return {"workflow": "fallback", "intent": "security_blocked", "proposed_action": None,
                "fixed_answer": blocked, "answer": blocked, "sources": []}
    # 显式工作流也必须具有强管理意图，避免普通商品或故障问题误入概览。
    if workflow == "admin":
        workflow = "auto"
    if _contains_any(message, ADMIN_HINTS):
        workflow = "admin"
    elif _contains_any(message, TICKET_KEYWORDS):
        # 报修/工单是售后写操作，保留当前商品并走诊断子图，确认后才落单。
        workflow = "support"
    elif _contains_any(message, WRITE_KEYWORDS):
        workflow = "buyer"
    elif _contains_any(message, CREATOR_HINTS):
        workflow = "creator"
    elif _contains_any(message, DOCUMENT_HINTS) and not _contains_any(message, STRONG_SYMPTOM_HINTS):
        # “推荐故障排查教程”是文档检索，不是故障诊断；有具体现象时才走 support。
        workflow = "buyer" if (state["context_product_id"] is not None
                               or _contains_any(message, DOCUMENT_HINTS + CART_HINTS)) else "fallback"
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


def _diagnose(message: str, context_product_id: int | str | None, manuals) -> dict:
    """从当前消息重建诊断槽位；历史只用于上下文，不在此处推断未说出的症状。"""
    code_match = ERROR_CODE.search(message)
    code = code_match.group(0) if code_match else ""
    symptom = f"错误码 {code}" if code else next(
        (hint for hint in SYMPTOM_HINTS if hint in message), ""
    )
    model = ""
    if manuals is not None:
        models = manuals.detect_models(message)
        model = models[0] if models else ""
    if not model and context_product_id is not None:
        model = "当前主题商品"
    high = any(hint in message for hint in HIGH_RISK_HINTS)
    medium = any(hint in message for hint in MEDIUM_RISK_HINTS)
    safety = "high" if high else ("medium" if medium else "low")
    policy_only = _contains_any(message, ("保修", "保修期", "质保", "售后政策", "退换", "维修政策"))
    if high:
        action, missing = "safety", ""
    elif policy_only and not symptom and not code:
        action, missing = "", ""
    elif _contains_any(message, GENERAL_DIAGNOSIS_SKIP) and not code:
        action, missing = "", ""
    elif _contains_any(message, ORDER_HINTS) and not symptom:
        action, missing = "", ""
    elif not model:
        action, missing = "clarify", "model"
    elif not symptom:
        action, missing = "clarify", "symptom"
    else:
        action, missing = "", ""
    parts = [f"型号={model or '未确认'}", f"现象={symptom or '未确认'}"]
    if code:
        parts.append(f"错误码={code}")
    parts.append(f"安全等级={safety}")
    # 订单/物流类问题不是故障诊断，不要注入诊断状态，否则会误导模型只答售后诊断。
    text = "" if ((_contains_any(message, ORDER_HINTS) or policy_only) and not symptom and not code) else (
        "【诊断状态】" + "；".join(parts)
    )
    return {
        "model": model, "symptom": symptom, "error_code": code, "safety": safety,
        "action": action, "missing": missing, "text": text,
    }


def _clarify_question(missing: str) -> str:
    if missing == "model":
        return ("为了准确排查，请先确认这是哪一款机器人？例如宇树 G1、云深处 山猫 S10、"
                "优必选 Walker C1、乐聚 KUAVO5。知道型号后我才能对照对应手册。")
    return ("请描述具体现象：是无法开机、开机没反应、运行中报错、连不上网络、"
            "充电异常，还是其他情况？如果有错误码（如 0xA349）也请一并提供。")


def _safety_answer() -> str:
    return ("⚠️ 安全优先：请立即停止使用并断电，远离人员、可燃物和易燃环境；"
            "不要继续充电、不要自行拆解或刺破电池。若已出现冒烟、明火或漏液，"
            "请先撤离并联系消防/现场安全人员，随后通过官方售后渠道处理。")


def create_graph(engine: Engine, tools: JavaTools, settings: Settings):
    async def buyer(state: AgentState) -> dict:
        return {"reference": "", "sources": []}

    async def support(state: AgentState) -> dict:
        manuals = getattr(tools, "manuals", None)
        diagnosis = _diagnose(state["message"], state["context_product_id"], manuals)
        return {
            "reference": "", "sources": [], "diagnosis": diagnosis,
            "diagnosis_text": diagnosis["text"], "fixed_answer": "",
        }

    async def clarify(state: AgentState) -> dict:
        question = _clarify_question(state["diagnosis"].get("missing", "symptom"))
        return {"answer": question, "fixed_answer": question, "sources": [], "tool_calls": []}

    async def safe_stop(state: AgentState) -> dict:
        answer = _safety_answer()
        return {"answer": answer, "fixed_answer": answer, "sources": [], "tool_calls": []}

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
        if state["fixed_answer"]:
            writer = get_stream_writer()
            writer(("delta", {"text": state["fixed_answer"]}))
            return {"answer": state["fixed_answer"], "sources": [], "tool_calls": []}
        request = ChatRequest(
            user_id=state["user_id"], session_id=state["session_id"], trace_id=state["trace_id"],
            message=state["message"], context_product_id=state["context_product_id"], history=state["history"],
        )
        system = build(state["reference"], state["context_product_id"] is not None,
                       workflow=state["workflow"], diagnosis=state.get("diagnosis_text", ""))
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
        return {"answer": answer, "sources": collect_sources(state["sources"], answer, state["context_product_id"]),
                "prompt_tokens": usage.prompt_tokens, "completion_tokens": usage.completion_tokens}

    graph = StateGraph(AgentState)
    for name, node in (("route", route), ("buyer", buyer), ("support", support), ("creator", creator),
                       ("admin", admin), ("fallback", fallback), ("clarify", clarify),
                       ("safe_stop", safe_stop), ("retrieve", retrieve), ("respond", respond)):
        graph.add_node(name, node)
    graph.add_edge(START, "route")
    graph.add_conditional_edges("route", lambda state: state["workflow"],
                                {"buyer": "buyer", "support": "support", "creator": "creator", "admin": "admin", "fallback": "fallback"})
    def after_support(state: AgentState) -> str:
        return state["diagnosis"].get("action") or "retrieve"

    graph.add_conditional_edges("support", after_support, {
        "clarify": "clarify", "safety": "safe_stop", "retrieve": "retrieve",
    })
    graph.add_edge("buyer", "retrieve")
    graph.add_edge("creator", "retrieve")
    graph.add_edge("clarify", "respond")
    graph.add_edge("safe_stop", "respond")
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
