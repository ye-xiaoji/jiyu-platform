"""本地手册向量检索：过滤、去重、阈值与降级。"""

import asyncio
import time

import numpy as np
import pytest

from app.config import Settings
from app.manuals import ManualHit, ManualIndex
from app.retrieval import collect
from app.tools import ToolError


def item(chunk_id, source_id, title, vendor="宇树 Unitree", model="G1", score=0.0):
    return ManualHit(
        id=int(chunk_id.split("#")[1]), chunk_id=chunk_id, source_id=source_id,
        source_title=title, vendor=vendor, model=model, doc_type="产品手册", section="开机",
        text="短按电源键一次，再长按两秒开机。", source_url="https://example.invalid", score=score,
    )


def index(vectors, items):
    settings = Settings(
        _env_file=None, internal_hmac_secret="x", database_url="postgresql://unused",
        embedding_cache_dir="unused",
    )
    value = ManualIndex(settings)
    value._matrix = np.asarray(vectors, dtype=np.float32)
    value._items = items
    value._vendor_keys = sorted({entry.vendor.split()[0].casefold() for entry in items})
    value._model_values = sorted({entry.model for entry in items}, key=len, reverse=True)
    value._stamp = 1
    value._checked_at = time.monotonic()
    value._refresh = lambda force=False: None
    value._embed_query = lambda query: np.asarray([1.0, 0.0], dtype=np.float32)
    return value


def test_model_filter_keeps_same_model_and_dedupes_source():
    items = [
        item("g1#1", "g1", "G1 手册", model="G1"),
        item("g1#2", "g1", "G1 手册", model="G1"),
        item("g1#3", "g1", "G1 手册", model="G1"),
        item("r1#1", "r1", "R1 手册", model="R1"),
    ]
    value = index([[1, 0], [0.99, 0], [0.98, 0], [0.97, 0]], items)
    hits = value.search_sync("宇树 G1 怎么开机", limit=4)
    assert [hit.source_id for hit in hits] == ["g1", "g1"]
    assert all(hit.model == "G1" for hit in hits)


def test_two_models_in_query_does_not_filter():
    items = [item("g1#1", "g1", "G1 手册", model="G1"), item("r1#1", "r1", "R1 手册", model="R1")]
    value = index([[1, 0], [0.96, 0.1]], items)
    hits = value.search_sync("G1 和 R1 对比", limit=2)
    assert {hit.source_id for hit in hits} == {"g1", "r1"}


def test_min_score_filters_weak_hits():
    items = [item("g1#1", "g1", "G1 手册")]
    value = index([[0.1, 0.99]], items)
    assert value.search_sync("完全无关的问题") == []


def test_embedding_failure_degrades_to_empty():
    value = index([[1, 0]], [item("g1#1", "g1", "G1 手册")])

    def boom(query):
        raise RuntimeError("model unavailable")

    value._embed_query = boom
    assert value.search_sync("开机") == []


def test_empty_query_and_unconfigured_index_are_safe():
    value = index([[1, 0]], [item("g1#1", "g1", "G1 手册")])
    assert value.search_sync("   ") == []
    unconfigured = ManualIndex(Settings(_env_file=None, internal_hmac_secret="x"))
    assert asyncio.run(unconfigured.search("开机")) == []


class ManualTools:
    configured = True
    manuals_configured = True

    def __init__(self):
        self.calls = []

    def models_in_text(self, text):
        return ["山猫 S10", "G1"] if "对比" in text or "差异" in text else []

    async def product_detail(self, user, trace, product_id):
        return {"id": 7, "title": "宇树 G1 人形机器人", "brand": "宇树 Unitree"}

    async def search_products(self, user, trace, query, limit=5):
        self.calls.append(("products.search", query, limit))
        return {"items": []}

    async def search_articles(self, user, trace, query, limit=3):
        return {"items": []}

    async def recent_orders(self, user, trace, limit=3):
        return {"items": []}

    async def search_manuals(self, user, trace, query, limit=5):
        self.calls.append(("manuals.search", query, limit))
        return {"items": [{
            "id": 11, "chunkId": "g1#1", "sourceId": "g1", "sourceTitle": "宇树 G1 官方文档",
            "vendor": "宇树 Unitree", "model": "G1", "docType": "产品手册", "section": "开机",
            "text": "短按电源键一次，再长按两秒。", "sourceUrl": "https://example.invalid", "score": 0.8,
        }]}


def test_support_collect_injects_manual_and_source():
    tools = ManualTools()
    retrieval = asyncio.run(collect(tools, "42", "trace", "开机没反应", 7, 3, workflow="support"))
    assert any(call[0] == "manuals.search" for call in tools.calls)
    assert [source["type"] for source in retrieval.sources] == ["PRODUCT", "MANUAL"]
    assert retrieval.sources[1] == {"type": "MANUAL", "id": 11, "title": "宇树 G1 官方文档"}
    assert "短按电源键" in retrieval.reference
    assert "来源ID=g1" in retrieval.reference


class FailingManualTools(ManualTools):
    async def search_manuals(self, user, trace, query, limit=5):
        raise ToolError("failed")


def test_detect_models_collapses_substrings():
    items = [
        item("g1#1", "g1", "G1 手册", model="G1"),
        item("s10#1", "s10", "S10 手册", model="S10"),
        item("cat#1", "cat", "山猫 S10 手册", model="山猫 S10"),
        item("r1#1", "r1", "R1 手册", model="R1"),
    ]
    value = index([[1, 0]] * 4, items)
    assert value.detect_models("G1 和山猫 S10 对比") == ["山猫 S10", "G1"]
    assert set(value.detect_models("G1 和 R1 对比")) == {"G1", "R1"}


def test_buyer_comparison_searches_each_detected_model():
    tools = ManualTools()
    asyncio.run(collect(tools, "42", "trace", "G1 和山猫 S10 对比", 7, 3, workflow="buyer"))
    queries = [call[1] for call in tools.calls if call[0] == "products.search"]
    assert queries == ["山猫 S10", "G1"]


def test_order_question_does_not_search_manuals():
    tools = ManualTools()
    asyncio.run(collect(tools, "42", "trace", "我的订单发货了吗", None, 3, workflow="support"))
    assert not any(call[0] == "manuals.search" for call in tools.calls)


def test_buyer_with_context_product_searches_manual():
    tools = ManualTools()
    asyncio.run(collect(tools, "42", "trace", "如何开机", 7, 3, workflow="buyer"))
    assert any(call[0] == "manuals.search" for call in tools.calls)


def test_manual_failure_does_not_break_other_retrieval():
    retrieval = asyncio.run(collect(FailingManualTools(), "42", "trace", "开机没反应", 7, 3,
                                     workflow="support"))
    assert [source["type"] for source in retrieval.sources] == ["PRODUCT"]
    assert "商品" in retrieval.reference
