"""服务端固定召回：由本服务决定查什么，Java 只执行只读工具。

事实边界：商品、价格、库存、文章内容只能来自工具返回；工具失败或未配置时降级为
"无参考资料"回答，不得编造，也不得让整轮请求失败。
"""

import re
from dataclasses import dataclass

from app.prompt import (
    MAX_ARTICLE_SOURCE_LENGTH,
    MAX_PRODUCT_SOURCE_LENGTH,
    MAX_REFERENCE_LENGTH,
    REFERENCE_FOOTER,
    REFERENCE_HEADER,
)
from app.tools import JavaTools, ToolBudget, ToolError

PRODUCT_HINTS = (
    "商品", "产品", "sku", "SKU", "型号", "价格", "多少钱", "预算", "推荐", "选购", "选型",
    "参数", "规格", "对比", "比较", "便宜", "库存", "现货", "有货", "交期",
)
DOCUMENT_HINTS = ("文章", "教程", "文档", "原理", "方案")
CREATOR_REFERENCE_HINTS = ("参考文章", "参考教程")
ARTICLE_HINTS = DOCUMENT_HINTS + ("怎么", "如何", "报错", "故障")
SUPPORT_HINTS = (
    "故障", "报错", "无法启动", "不能启动", "异常", "排查", "维修", "售后", "保修",
    "说明书", "手册", "升级失败", "连不上", "没反应",
)
MANUAL_HINTS = (
    "开机", "关机", "启动", "待机", "使用", "操作", "充电", "电池", "连接", "配网",
    "调试", "校准", "标定", "安装", "维护", "保养", "参数", "规格",
)
STRONG_SYMPTOM_HINTS = (
    "开不了机", "不开机", "无法开机", "没反应", "无法启动", "不能启动", "报错",
    "错误码", "冒烟", "焦味", "鼓包", "漏液", "过热", "发烫", "异响", "连不上",
)
CART_HINTS = ("购物车", "已有", "适配", "配件")
ORDER_HINTS = ("订单", "发货", "物流", "快递", "退款", "退货", "售后", "保修进度")
COMPARISON_HINTS = (
    "比较", "对比", "差异", "区别", "哪个", "怎么选", "选哪个", "推荐",
    "其它", "其他", "别的", "类似", "更便宜", "还有哪些",
)


@dataclass(frozen=True)
class Retrieval:
    sources: list
    reference: str


EMPTY = Retrieval([], "")


def collect_sources(injected: list, answer: str, context_product_id: int | str | None = None) -> list:
    """只保留标题实际出现在回答中的候选；一个都没命中时回退为注入集合（与 Java 同规则）。

    手册来源保留全部命中：模型通常引用切块里的章节名，而来源标题是整份文档名，
    精确匹配会误删已使用的厂商资料。
    """
    normalized_answer = re.sub(r"\s+", "", answer or "")
    cited = [
        source
        for source in injected
        if re.sub(r"\s+", "", source.get("title", "")) and
        re.sub(r"\s+", "", source.get("title", "")) in normalized_answer
    ]
    for source in injected:
        is_context = (
            context_product_id is not None and source.get("type") == "PRODUCT"
            and str(source.get("id")) == str(context_product_id)
        )
        if (source.get("type") == "MANUAL" or is_context) and source not in cited:
            cited.append(source)
    return cited if cited or not injected else list(injected)


async def collect(
    tools: JavaTools,
    user_id: str,
    trace_id: str,
    message: str,
    context_product_id: int | str | None,
    max_calls: int,
    workflow: str | None = None,
) -> Retrieval:
    manuals_configured = getattr(tools, "manuals_configured", False)
    if not manuals_configured and (not tools.configured or max_calls <= 0):
        return EMPTY

    budget = ToolBudget(max_calls)
    if workflow == "admin":
        budget.spend()
        try:
            lines = _admin_lines(await tools.admin_overview(user_id, trace_id))
        except (ToolError, KeyError, TypeError, ValueError):
            return EMPTY
        if not lines:
            return EMPTY
        return Retrieval([], REFERENCE_HEADER + "【管理端概览】\n" + "\n".join(lines) + "\n" + REFERENCE_FOOTER)
    products: dict[int, dict] = {}
    articles: list[dict] = []
    manuals: list[dict] = []
    cart: dict | None = None
    orders: list[dict] = []
    context_product: dict | None = None

    # 订单问题优先读取当前用户订单；每轮仅调用一次，失败仍继续检索其他资料。
    if workflow == "support" and _contains_any(message, ORDER_HINTS) and budget.available:
        budget.spend()
        try:
            orders = _items(await tools.recent_orders(user_id, trace_id))
        except (ToolError, KeyError, TypeError, ValueError):
            orders = []

    if context_product_id is not None and budget.available:
        budget.spend()
        try:
            context_product = await tools.product_detail(user_id, trace_id, context_product_id)
        except ToolError:
            context_product = None
    # 主题商品同样进入候选集合：与进程内引擎一致，既生成"本次对话主题"说明，也作为可引用来源。
    if isinstance(context_product, dict) and "id" in context_product:
        products[_id(context_product)] = context_product
    else:
        context_product = None

    # 有主题商品时，只有出现"比较/推荐"类关键词才补充其它商品候选。
    search_products = workflow not in ("support", "creator") and (workflow == "buyer" or _contains_any(message, PRODUCT_HINTS)) and (
        context_product is None or _contains_any(message, COMPARISON_HINTS)
    )
    if search_products and budget.available:
        # 对比类问题按识别出的型号分别查商品，避免长问句被商品搜索当成“所有关键词都要命中”。
        queries = [message]
        if _contains_any(message, COMPARISON_HINTS) and hasattr(tools, "models_in_text"):
            models = tools.models_in_text(message)
            if models:
                queries = models[:2]
        for query in queries:
            if not budget.available:
                break
            budget.spend()
            try:
                result = await tools.search_products(user_id, trace_id, query)
                for item in _items(result):
                    products.setdefault(_id(item), item)
            except (ToolError, KeyError, TypeError, ValueError):
                products.clear()
                break

    # 手册检索是本地向量查询，不占 Java 工具预算；售后优先，导购/创作按意图触发。
    manual_query = (
        f"{context_product.get('title', '')} {message}" if context_product is not None else message
    )
    # 电池保养问题常同时需要“温度/充电口盖/充满断开”这几个手册要点，做一次确定性查询扩展。
    if "电池" in message and _contains_any(message, ("充电", "保养", "存放")):
        manual_query += " 0℃ 40℃ 充电口盖 充电完成后断开"
    order_only = _contains_any(message, ("订单", "发货", "物流", "快递")) and not _contains_any(
        message, SUPPORT_HINTS
    )
    document_query = _contains_any(message, ("推荐", "教程", "文档", "文章")) and not _contains_any(
        message, STRONG_SYMPTOM_HINTS
    )
    search_manuals = not document_query and (
        (workflow == "support" and not order_only) or (
            workflow == "buyer" and (
                context_product is not None
                or _contains_any(message, PRODUCT_HINTS + DOCUMENT_HINTS + SUPPORT_HINTS + MANUAL_HINTS)
            )
        ) or (workflow == "creator" and _contains_any(message, CREATOR_REFERENCE_HINTS))
    )
    use_parent_context = _contains_any(message, ("电池", "充电", "保养", "存放", "维护"))
    if search_manuals and manuals_configured:
        try:
            result = await tools.search_manuals(
                user_id, trace_id, manual_query, limit=4,
            )
            manuals = _items(result)
        except (ToolError, KeyError, TypeError, ValueError):
            manuals = []

    # 创作仅在明确要求参考文章或教程时检索，避免把写文章本身当作查询。
    if workflow == "creator":
        search_articles = _contains_any(message, CREATOR_REFERENCE_HINTS)
    else:
        search_articles = (workflow == "support" and not order_only and not use_parent_context) or _contains_any(
            message, DOCUMENT_HINTS if workflow == "buyer" else ARTICLE_HINTS
        )
    if search_articles and budget.available:
        budget.spend()
        try:
            result = await tools.search_articles(user_id, trace_id, message)
            articles = _items(result)
        except (ToolError, KeyError, TypeError, ValueError):
            articles = []

    if workflow not in ("support", "creator") and _contains_any(message, CART_HINTS) and budget.available:
        budget.spend()
        try:
            cart = await tools.cart_summary(user_id, trace_id)
        except ToolError:
            cart = None

    lines: list[str] = []
    sources: list[dict] = []
    for order in orders:
        lines.append(_order_line(order))
    if context_product is not None:
        lines.append(
            f"【本次对话主题】商品：{context_product.get('title', '')}"
            f"（id={_id(context_product)}）。用户提到“这个商品/它/该产品”时默认指该商品。"
        )
    for product in products.values():
        sources.append({"type": "PRODUCT", "id": _id(product), "title": product.get("title", "")})
        lines.append(_product_line(product))
    if use_parent_context:
        battery_terms = ("0℃", "40℃", "充电口盖", "断开", "充电完成")
        manuals.sort(key=lambda item: -sum(
            term in str(item.get("parentText") or item.get("text") or "") for term in battery_terms
        ))
    if use_parent_context:
        lines.append(_battery_key_points(manuals))
    seen_manual_sources: set[str] = set()
    for manual in manuals:
        if not isinstance(manual.get("id"), int) or not manual.get("sourceTitle"):
            continue
        source_id = str(manual.get("sourceId") or manual["id"])
        if source_id in seen_manual_sources:
            continue
        seen_manual_sources.add(source_id)
        sources.append({"type": "MANUAL", "id": manual["id"], "title": manual["sourceTitle"]})
        lines.append(_manual_line(manual))
    for article in articles:
        sources.append({"type": "ARTICLE", "id": _id(article), "title": article.get("title", "")})
        lines.append(_article_line(article))
    if cart and _items(cart):
        lines.append(_cart_line(cart))

    if not lines:
        return EMPTY
    reference = REFERENCE_HEADER + "\n".join(lines) + "\n" + REFERENCE_FOOTER
    return Retrieval(sources, reference[:MAX_REFERENCE_LENGTH])


def _admin_lines(overview: dict) -> list[str]:
    """仅选取约定计数字段；意外返回的正文、身份字段与非数字值均不进入提示词。"""
    groups = (
        ("users", "用户", (("total", "总数"), ("normal", "正常"), ("disabled", "禁用"), ("unverified", "未验证"))),
        ("orders", "订单", (("total", "总数"), ("pendingPayment", "待支付"), ("paid", "已支付"),
                              ("shipped", "已发货"), ("completed", "已完成"), ("cancelled", "已取消"),
                              ("pendingProcessing", "待处理"))),
        ("products", "商品", (("onSale", "在售"), ("offShelf", "下架"), ("recommended", "推荐"), ("skuTotal", "SKU总数"))),
        ("purchaseIntents", "购买意向", (("total", "总数"), ("pending", "待处理"), ("contacted", "已联系"),
                                       ("closed", "已关闭"), ("canceled", "已取消"))),
        ("content", "内容", (("postTotal", "动态总数"), ("postVisible", "可见动态"), ("postHidden", "隐藏动态"),
                              ("articleTotal", "文章总数"), ("articleVisible", "可见文章"), ("articleHidden", "隐藏文章"),
                              ("commentTotal", "评论总数"), ("commentVisible", "可见评论"), ("commentHidden", "隐藏评论"))),
        ("ai", "AI", (("callToday", "今日调用"), ("callTotal", "累计调用"), ("sessionTotal", "会话总数"),
                       ("failedTotal", "失败总数"))),
    )
    lines = []
    for key, label, fields in groups:
        values = overview.get(key, {})
        parts = [f"{title}={values[field]}" for field, title in fields
                 if type(values.get(field)) is int and values[field] >= 0]
        if parts:
            lines.append(label + "：" + "，".join(parts))
    return lines


def _product_line(product: dict) -> str:
    parts = [
        f"id={_id(product)}",
        f"标题={product.get('title', '')}",
        f"品牌={_text(product.get('brand'))}",
        f"分类={_text(product.get('categoryName'))}",
        f"最低价={_price(product.get('priceMinCents') if product.get('priceMinCents') is not None else product.get('minEnabledSkuPriceCents'))}元",
    ]
    if product.get("minEnabledSkuPriceCents") is not None:
        parts.append(f"最低启用SKU价={_price(product.get('minEnabledSkuPriceCents'))}元")
    if product.get("stockLevel") is not None:
        parts.append(f"库存档位={product.get('stockLevel')}")
    if product.get("recommended") is not None:
        parts.append("是否推荐=" + ("是" if product.get("recommended") else "否"))
    skus = product.get("skus")
    if isinstance(skus, list) and skus:
        details = []
        for sku in skus[:3]:
            if not isinstance(sku, dict):
                continue
            details.append(
                f"{_text(sku.get('specLabel'))} 价格={_price(sku.get('priceCents'))}元 "
                f"库存档位={_text(sku.get('stockLevel'))} 状态={_text(sku.get('status'))}"
            )
        if details:
            parts.append("SKU=" + "；".join(details))
    return _clip("商品：" + "，".join(parts), 420)


def _battery_key_points(manuals: list[dict]) -> str:
    """把电池类手册中命中的关键短句单独列出，避免模型被长上下文淹没。"""
    terms = ("0℃", "40℃", "充电口盖", "充电完成后", "断开")
    points: list[str] = []
    for manual in manuals:
        text = str(manual.get("parentText") or manual.get("text") or "")
        for sentence in re.split(r"[。\n]", text):
            sentence = sentence.strip(" •-")
            if not sentence or len(sentence) < 6:
                continue
            if any(term in sentence for term in terms) and sentence not in points:
                points.append(f"{sentence}（{_text(manual.get('sourceTitle'))}）")
    return _clip("手册关键要点：" + "；".join(points), 600) if points else ""


def _manual_line(manual: dict, use_parent: bool = False) -> str:
    section = str(manual.get("section") or "").strip() or "正文"
    child = str(manual.get("text") or "")
    parent = str(manual.get("parentText") or "")
    body = child
    if use_parent and parent and parent != child:
        body = child + "\n章节上下文：" + parent
    return _clip(
        f"手册：来源ID={_text(manual.get('sourceId'))}，标题={_text(manual.get('sourceTitle'))}，"
        f"章节={section}，类型={_text(manual.get('docType'))}。{body}",
        800 if use_parent else 760,
    )


def _article_line(article: dict) -> str:
    parts = [
        f"id={_id(article)}",
        f"标题={article.get('title', '')}",
        f"摘要={_text(article.get('summary'))}",
    ]
    if article.get("excerpt"):
        parts.append(f"正文节选={article.get('excerpt')}")
    return _clip("文章：" + "，".join(parts), MAX_ARTICLE_SOURCE_LENGTH)


def _order_line(order: dict) -> str:
    return (f"最近订单：单号={_text(order.get('orderNo'))}，状态={_text(order.get('status'))}，"
            f"金额={_price(order.get('totalPriceCents'))}元，时间={_text(order.get('createdAt'))}，"
            f"条目数={_text(order.get('itemCount'))}。工具未提供物流轨迹或保修进度，不得推断。")


def _cart_line(cart: dict) -> str:
    items = []
    for item in _items(cart):
        items.append(
            f"商品id={item.get('productId')}，数量={item.get('quantity')}，状态={item.get('state')}"
        )
    return _clip("购物车：" + "；".join(items), MAX_PRODUCT_SOURCE_LENGTH)


def _items(payload: object) -> list[dict]:
    if isinstance(payload, dict) and isinstance(payload.get("items"), list):
        return [item for item in payload["items"] if isinstance(item, dict)]
    return []


def _id(item: dict) -> int:
    return int(item["id"])


def _text(value: object) -> str:
    return str(value) if value not in (None, "") else "未知"


def _price(cents: object) -> str:
    if cents is None:
        return "未知"
    value = int(cents)
    return f"{value // 100}.{value % 100:02d}"


def _clip(value: str, limit: int) -> str:
    return value if len(value) <= limit else value[:limit]


def _contains_any(message: str, keywords: tuple[str, ...]) -> bool:
    return any(keyword in message for keyword in keywords)
