"""AI 导购子图的确定性规划器。

当前阶段只负责意图路由和只读工具计划，不读取业务库、不执行写操作，也不生成
商品价格、库存或参数。工具结果由 Java 业务侧在后续契约接入后提供。
"""

from dataclasses import dataclass

from app.schemas import AgentRequest, AgentResponse, AgentToolCall, ProposedAction


@dataclass(frozen=True)
class BuyerIntent:
    name: str
    keywords: tuple[str, ...]


BUYER_INTENTS = (
    BuyerIntent("product_selection", ("推荐", "选购", "选型", "怎么选", "如何选", "预算", "参数", "规格", "兼容", "适合")),
    BuyerIntent("product_availability", ("库存", "有货", "现货", "交期", "什么时候发货")),
    BuyerIntent("product_comparison", ("对比", "比较", "区别", "哪个好", "哪款")),
)

WRITE_KEYWORDS = ("加购", "加入购物车", "写入购物车", "写购物车", "下单", "购买", "创建意向", "提交意向", "购买意向",
                  "报修", "工单", "售后工单", "维修工单")
TICKET_KEYWORDS = ("报修", "工单", "售后工单", "维修工单")


def _contains_any(message: str, keywords: tuple[str, ...]) -> bool:
    return any(keyword in message for keyword in keywords)


def _intent(message: str) -> str:
    for candidate in BUYER_INTENTS:
        if _contains_any(message, candidate.keywords):
            return candidate.name
    if _contains_any(message, ("商品", "产品", "sku", "SKU", "型号", "价格")):
        return "product_lookup"
    return "fallback"


def _write_proposal(message: str, context_product_id: int | str | None) -> ProposedAction | None:
    if not _contains_any(message, WRITE_KEYWORDS):
        return None
    if _contains_any(message, TICKET_KEYWORDS):
        action = "create_service_ticket"
    elif _contains_any(message, ("创建意向", "提交意向", "购买意向")):
        action = "create_purchase_intent"
    elif _contains_any(message, ("加购", "加入购物车", "写入购物车", "写购物车")):
        action = "add_to_cart"
    elif _contains_any(message, ("下单", "购买")):
        action = "create_order"
    else:  # 仅由 WRITE_KEYWORDS 触发，保持安全的兜底提案。
        action = "create_purchase_intent"
    payload = {"message": message[:500]}
    if context_product_id is not None:
        payload["productId"] = int(context_product_id)
    return ProposedAction(type=action, status="requires_confirmation", payload=payload)


def build_agent_plan(request: AgentRequest) -> AgentResponse:
    """构造导购子图计划。

    工具调用全部是只读调用。候选商品、价格、库存和来源必须由工具返回后才能
    进入回答，因此没有工具结果时只返回待检索状态。
    """
    intent = _intent(request.message)
    if request.workflow == "buyer" or intent != "fallback" or _contains_any(request.message, WRITE_KEYWORDS):
        calls = [
            AgentToolCall(
                name="products.search",
                kind="read",
                arguments={"query": request.message, "limit": 3},
            )
        ]
        if request.context_product_id is not None:
            calls.append(AgentToolCall(
                name="products.detail",
                kind="read",
                arguments={"productId": request.context_product_id},
            ))
        if _contains_any(request.message, ("购物车", "已有", "适配", "配件")):
            calls.append(AgentToolCall(name="cart.summary", kind="read", arguments={}))
        return AgentResponse(
            workflow="buyer",
            intent=intent,
            status="awaiting_tool_results",
            content="需要读取商品目录和相关只读信息后再回答。",
            toolCalls=calls[:3],
            sources=[],
            proposedAction=_write_proposal(request.message, request.context_product_id),
        )

    return AgentResponse(
        workflow="fallback",
        intent="fallback",
        status="unsupported",
        content="当前请求不属于导购子图。",
        toolCalls=[],
        sources=[],
        proposedAction=None,
    )
