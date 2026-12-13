"""Java 内部只读工具客户端。

Java 侧 `/internal/v1/tools/*` 使用与本服务对称的 HMAC 鉴权；用户身份只来自签名上下文，
这里不发送任何业务写操作，也不在日志中记录查询原文。
"""

import hashlib
import hmac
import json
import logging
import time

import httpx
from langchain_core.tools import StructuredTool
from pydantic import BaseModel, Field, ValidationError

from app.config import Settings
from app.manuals import ManualIndex

logger = logging.getLogger("ai_service")


class ToolError(Exception):
    """工具调用失败；调用方降级为无参考资料回答，不得让整轮请求失败。"""


class ToolBudget:
    """单轮工具调用预算：条数上限由配置控制，避免一次问答触发过多下游查询。"""

    def __init__(self, max_calls: int) -> None:
        self._remaining = max(0, max_calls)

    @property
    def available(self) -> bool:
        return self._remaining > 0

    def spend(self) -> None:
        if self._remaining <= 0:
            raise ToolError("tool budget exhausted")
        self._remaining -= 1


class JavaTools:
    def __init__(
        self, settings: Settings, client: httpx.AsyncClient, manuals: ManualIndex | None = None
    ) -> None:
        self._settings = settings
        self._client = client
        self.manuals = manuals

    @property
    def configured(self) -> bool:
        return self._settings.tools_configured

    @property
    def manuals_configured(self) -> bool:
        return bool(self.manuals and self.manuals.configured)

    async def search_manuals(
        self, user_id: str, trace_id: str, query: str, limit: int = 5
    ) -> dict:
        if self.manuals is None:
            return {"items": []}
        started = time.monotonic()
        try:
            hits = await self.manuals.search(query, limit=limit)
            payload = {"items": [
                {
                    "id": hit.id, "chunkId": hit.chunk_id, "sourceId": hit.source_id,
                    "sourceTitle": hit.source_title, "vendor": hit.vendor, "model": hit.model,
                    "docType": hit.doc_type, "section": hit.section, "text": hit.text,
                    "parentId": hit.parent_id, "parentText": hit.parent_text,
                    "sourceUrl": hit.source_url, "score": round(hit.score, 4),
                }
                for hit in hits
            ]}
            self._audit("manuals.search", "ok", started, payload)
            return payload
        except Exception:
            self._audit("manuals.search", "failed", started, None)
            return {"items": []}

    async def search_products(
        self, user_id: str, trace_id: str, query: str, limit: int = 5
    ) -> dict:
        return await self._call(
            "POST",
            "/internal/v1/tools/products/search",
            user_id,
            trace_id,
            {"query": query, "limit": limit},
            "products.search",
        )

    async def product_detail(self, user_id: str, trace_id: str, product_id: int) -> dict:
        return await self._call(
            "GET", f"/internal/v1/tools/products/{int(product_id)}", user_id, trace_id, None,
            "products.detail",
        )

    async def search_articles(
        self, user_id: str, trace_id: str, query: str, limit: int = 3
    ) -> dict:
        return await self._call(
            "POST",
            "/internal/v1/tools/articles/search",
            user_id,
            trace_id,
            {"query": query, "limit": limit},
            "articles.search",
        )

    async def cart_summary(self, user_id: str, trace_id: str) -> dict:
        return await self._call("GET", "/internal/v1/tools/cart", user_id, trace_id, None,
                                "cart.summary")

    async def recent_orders(self, user_id: str, trace_id: str, limit: int = 3) -> dict:
        return await self._call("GET", "/internal/v1/tools/orders/recent", user_id, trace_id, None,
                                "orders.recent", params={"limit": limit})

    async def admin_overview(self, user_id: str, trace_id: str) -> dict:
        return await self._call("GET", "/internal/v1/tools/admin/overview", user_id, trace_id, None,
                                "admin.overview")

    async def _call(
        self,
        method: str,
        path: str,
        user_id: str,
        trace_id: str,
        payload: dict | None,
        tool: str,
        params: dict | None = None,
    ) -> dict:
        body = b""
        if payload is not None:
            body = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode()
        timestamp = str(int(time.time()))
        # canonical 只包含 path；query 通过 params 发送，与 Java getRequestURI() 一致。
        signature = self._signature(timestamp, method, path, body)
        headers = {
            "Content-Type": "application/json",
            "X-Internal-Timestamp": timestamp,
            "X-Internal-Signature": signature,
            "X-User-Id": user_id,
            "X-Trace-Id": trace_id,
        }
        base = self._settings.java_internal_base_url.rstrip("/")
        started = time.monotonic()
        try:
            response = await self._client.request(
                method,
                base + path,
                content=body or None,
                headers=headers,
                params=params,
                timeout=self._settings.tool_timeout_seconds,
            )
            if response.status_code // 100 != 2:
                raise ToolError(f"tool status {response.status_code}")
            payload = self._unwrap(response.json())
            self._audit(tool, "ok", started, payload)
            return payload
        except ToolError:
            self._audit(tool, "failed", started, None)
            raise
        except (httpx.HTTPError, ValueError) as error:
            self._audit(tool, "failed", started, None)
            raise ToolError("tool unavailable") from error

    @staticmethod
    def _audit(tool: str, status: str, started: float, payload: dict | None) -> None:
        """只记录工具名、状态、耗时与结果条数；不记录查询原文（可能含 PII）。"""
        items = payload.get("items") if isinstance(payload, dict) else None
        count = len(items) if isinstance(items, list) else (1 if payload else 0)
        logger.info(json.dumps({
            "tool": tool, "status": status,
            "duration_ms": round((time.monotonic() - started) * 1000), "items": count,
        }))

    def _signature(self, timestamp: str, method: str, path: str, body: bytes) -> str:
        payload = f"{timestamp}\n{method.upper()}\n{path}\n{hashlib.sha256(body).hexdigest()}"
        secret = self._settings.java_internal_secret.get_secret_value().encode()
        return hmac.new(secret, payload.encode(), hashlib.sha256).hexdigest()

    @staticmethod
    def _unwrap(payload: object) -> dict:
        # Java 侧沿用 ApiResponse 信封，只接受 OK 且带 data 的响应。
        if isinstance(payload, dict) and payload.get("code") == "OK" and isinstance(
            payload.get("data"), dict
        ):
            return payload["data"]
        raise ToolError("tool response invalid")


class ProductSearchInput(BaseModel):
    query: str = Field(min_length=1, max_length=2000)
    limit: int = Field(default=5, ge=1, le=5)


class ArticleSearchInput(BaseModel):
    query: str = Field(min_length=1, max_length=2000)
    limit: int = Field(default=3, ge=1, le=3)


class ProductDetailInput(BaseModel):
    product_id: int = Field(gt=0)


class CartSummaryInput(BaseModel):
    pass


class RecentOrdersInput(BaseModel):
    limit: int = Field(default=3, ge=1, le=5)


class AdminOverviewInput(BaseModel):
    pass


class ManualSearchInput(BaseModel):
    query: str = Field(min_length=1, max_length=2000)
    limit: int = Field(default=5, ge=1, le=8)


class ReadOnlyTools:
    """将单轮身份绑定到只读 Tool，参数中不开放用户或签名字段。"""

    def __init__(self, java: JavaTools, user_id: str, trace_id: str):
        self._java = java
        self.configured = java.configured
        self.manuals_configured = getattr(java, "manuals_configured", False)
        self.calls: list[dict] = []

        async def products_search(query: str, limit: int = 5) -> dict:
            return await java.search_products(user_id, trace_id, query, limit)

        async def products_detail(product_id: int) -> dict:
            return await java.product_detail(user_id, trace_id, product_id)

        async def articles_search(query: str, limit: int = 3) -> dict:
            return await java.search_articles(user_id, trace_id, query, limit)

        async def cart_summary() -> dict:
            return await java.cart_summary(user_id, trace_id)

        async def orders_recent(limit: int = 3) -> dict:
            return await java.recent_orders(user_id, trace_id, limit)

        async def admin_overview() -> dict:
            return await java.admin_overview(user_id, trace_id)

        async def manuals_search(query: str, limit: int = 5) -> dict:
            return await java.search_manuals(user_id, trace_id, query, limit)

        self.tools = {
            "admin.overview": StructuredTool.from_function(
                coroutine=admin_overview, name="admin.overview", description="只读查询管理端概览计数。",
                args_schema=AdminOverviewInput,
            ),
            "orders.recent": StructuredTool.from_function(
                coroutine=orders_recent, name="orders.recent", description="只读查询当前用户最近订单。",
                args_schema=RecentOrdersInput,
            ),
            "products.search": StructuredTool.from_function(
                coroutine=products_search, name="products.search", description="只读搜索在售商品。",
                args_schema=ProductSearchInput,
            ),
            "products.detail": StructuredTool.from_function(
                coroutine=products_detail, name="products.detail", description="只读查询商品与 SKU。",
                args_schema=ProductDetailInput,
            ),
            "articles.search": StructuredTool.from_function(
                coroutine=articles_search, name="articles.search", description="只读搜索可见文章。",
                args_schema=ArticleSearchInput,
            ),
            "cart.summary": StructuredTool.from_function(
                coroutine=cart_summary, name="cart.summary", description="只读查询当前用户购物车。",
                args_schema=CartSummaryInput,
            ),
            "manuals.search": StructuredTool.from_function(
                coroutine=manuals_search, name="manuals.search",
                description="只读检索厂商手册与故障资料，返回段落、章节和来源。",
                args_schema=ManualSearchInput,
            ),
        }

    def models_in_text(self, text: str) -> list[str]:
        manuals = getattr(self._java, "manuals", None)
        return manuals.detect_models(text) if manuals is not None else []

    async def _invoke(self, name: str, arguments: dict) -> dict:
        self.calls.append({"name": name, "kind": "read", "arguments": arguments})
        try:
            return await self.tools[name].ainvoke(arguments)
        except ValidationError as error:
            raise ToolError("tool arguments invalid") from error

    # 保持 collect 的现有接口；实际身份只使用构造时绑定的已认证上下文。
    async def search_products(self, user_id: str, trace_id: str, query: str, limit: int = 5) -> dict:
        return await self._invoke("products.search", {"query": query, "limit": limit})

    async def product_detail(self, user_id: str, trace_id: str, product_id: int) -> dict:
        return await self._invoke("products.detail", {"product_id": product_id})

    async def search_articles(self, user_id: str, trace_id: str, query: str, limit: int = 3) -> dict:
        return await self._invoke("articles.search", {"query": query, "limit": limit})

    async def cart_summary(self, user_id: str, trace_id: str) -> dict:
        return await self._invoke("cart.summary", {})

    async def recent_orders(self, user_id: str, trace_id: str, limit: int = 3) -> dict:
        return await self._invoke("orders.recent", {"limit": limit})

    async def admin_overview(self, user_id: str, trace_id: str) -> dict:
        return await self._invoke("admin.overview", {})

    async def search_manuals(self, user_id: str, trace_id: str, query: str, limit: int = 5) -> dict:
        return await self._invoke("manuals.search", {"query": query, "limit": limit})
