"""本地手册向量检索。

规模假设：约 1 万条切块、512 维；进程内矩阵乘法足够，不引入外部向量库。
数据库只存向量与切块元数据，查询时按更新时间惰性刷新缓存。
"""

from __future__ import annotations

import asyncio
import logging
import re
import threading
import time
from dataclasses import dataclass
from pathlib import Path

import jieba
import numpy as np
import psycopg
from psycopg_pool import ConnectionPool
from rank_bm25 import BM25Okapi

from app.config import Settings
from app.embedding import EMBEDDING_DIM

logger = logging.getLogger("ai_service")
jieba.setLogLevel(logging.WARNING)
SERVICE_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_CACHE = SERVICE_ROOT / "models" / "fastembed"
RELOAD_INTERVAL_SECONDS = 2.0
MAX_CHUNKS_PER_SOURCE = 2
BRAND_LEVEL_HINTS = ("保修", "售后", "政策", "条款", "退换", "维修", "电池", "保养", "存放", "故障", "排查", "升级")


@dataclass(frozen=True)
class ManualHit:
    id: int
    chunk_id: str
    source_id: str
    source_title: str
    vendor: str
    model: str
    doc_type: str
    section: str
    text: str
    source_url: str
    score: float
    parent_id: str = ""
    parent_text: str = ""


class ManualIndex:
    def __init__(self, settings: Settings) -> None:
        self._dsn = settings.database_url.get_secret_value().strip()
        self._configured = settings.manuals_configured
        self._model_name = settings.embedding_model
        self._cache_dir = settings.embedding_cache_dir.strip() or str(DEFAULT_CACHE)
        self._threads = settings.embedding_threads
        self._top_k = settings.manual_top_k
        self._min_score = settings.manual_min_score
        self._hybrid_enabled = settings.hybrid_enabled
        self._bm25_min_score = settings.bm25_min_score
        self._bm25_weight = settings.bm25_weight
        self._model = None
        self._matrix: np.ndarray | None = None
        self._items: list[ManualHit] = []
        self._stamp: object = None
        self._checked_at = 0.0
        self._lock = threading.Lock()
        self._embed_lock = threading.Lock()
        self._vendor_keys: list[str] = []
        self._model_values: list[str] = []
        self._bm25: BM25Okapi | None = None
        self._pool: ConnectionPool | None = None

    @property
    def configured(self) -> bool:
        return self._configured

    @property
    def loaded(self) -> bool:
        return self._matrix is not None

    def warmup(self) -> None:
        if not self.configured:
            return
        try:
            self._refresh(force=True)
            self._ensure_model()
        except Exception as error:  # 数据库或模型不可用时不阻塞服务启动
            self._audit("warmup_failed", error)

    async def search(
        self, query: str, limit: int | None = None, vendor: str | None = None,
        model: str | None = None,
    ) -> list[ManualHit]:
        if not self.configured or not query.strip():
            return []
        return await asyncio.to_thread(self.search_sync, query, limit, vendor, model)

    def search_sync(
        self, query: str, limit: int | None = None, vendor: str | None = None,
        model: str | None = None,
    ) -> list[ManualHit]:
        if not query.strip():
            return []
        try:
            self._refresh()
            matrix, items = self._matrix, self._items
            if not items or matrix is None:
                return []
            if vendor is None:
                vendor = self._detect_vendor(query)
            if model is None:
                model = self._detect_model(query)
            vector = self._embed_query(query)
        except Exception as error:
            self._audit("search_failed", error)
            return []

        dense = matrix @ vector
        lexical = None
        if self._hybrid_enabled and self._bm25 is not None and _needs_lexical(query):
            try:
                lexical = np.asarray(self._bm25.get_scores(_tokenize(query)), dtype=np.float32)
            except Exception:
                lexical = None
        if vendor or model:
            brand_level = any(hint in query for hint in BRAND_LEVEL_HINTS)
            allowed = np.fromiter(
                (self._matches(item, vendor, model, brand_level) for item in items),
                dtype=bool, count=len(items),
            )
            if allowed.any():
                dense = np.where(allowed, dense, -1.0)
                if lexical is not None:
                    lexical = np.where(allowed, lexical, -1.0)
        if lexical is not None:
            # 稠密分为主、BM25 分为辅；BM25 先按本轮最高分归一化，避免长文档词频压过语义分。
            peak = float(lexical.max()) if lexical.size else 0.0
            lexical_norm = lexical / peak if peak > 0 else np.zeros_like(lexical)
            combined = dense + self._bm25_weight * lexical_norm
            eligible = (dense >= self._min_score) | (lexical >= self._bm25_min_score)
            scores = np.where(eligible, combined, -1.0)
            threshold = 0.0
        else:
            scores, threshold = dense, self._min_score
        # 多取一些候选，再按来源去重，避免同一份手册占满上下文。
        take = min(len(scores), max(self._top_k, limit or self._top_k) * 6)
        order = np.argsort(-scores)[:take]
        hits: list[ManualHit] = []
        per_source: dict[str, int] = {}
        for index in order:
            score = float(scores[index])
            if score < threshold:
                break
            item = items[int(index)]
            if per_source.get(item.source_id, 0) >= MAX_CHUNKS_PER_SOURCE:
                continue
            per_source[item.source_id] = per_source.get(item.source_id, 0) + 1
            hits.append(ManualHit(
                id=item.id, chunk_id=item.chunk_id, source_id=item.source_id,
                source_title=item.source_title, vendor=item.vendor, model=item.model,
                doc_type=item.doc_type, section=item.section, text=item.text,
                source_url=item.source_url, score=score,
                parent_id=item.parent_id, parent_text=item.parent_text,
            ))
            if len(hits) >= (limit or self._top_k):
                break
        return hits

    def _embed_query(self, query: str) -> np.ndarray:
        with self._embed_lock:
            self._ensure_model()
            vector = next(iter(self._model.query_embed([query])))
        value = np.asarray(vector, dtype=np.float32)
        norm = float(np.linalg.norm(value))
        return value / norm if norm > 0 else value

    def _ensure_model(self) -> None:
        if self._model is not None:
            return
        from fastembed import TextEmbedding

        self._model = TextEmbedding(
            model_name=self._model_name, cache_dir=self._cache_dir, threads=self._threads,
        )

    def _refresh(self, force: bool = False) -> None:
        now = time.monotonic()
        if not force and self._matrix is not None and now - self._checked_at < RELOAD_INTERVAL_SECONDS:
            return
        with self._lock:
            now = time.monotonic()
            if not force and self._matrix is not None and now - self._checked_at < RELOAD_INTERVAL_SECONDS:
                return
            self._checked_at = now
            with self._pooled().connection() as conn:
                with conn.cursor() as cur:
                    cur.execute("SELECT max(updated_at) FROM ai_chunk")
                    stamp = cur.fetchone()[0]
                    if not force and stamp == self._stamp and self._matrix is not None:
                        return
                    cur.execute(
                        "SELECT id, chunk_id, source_id, source_title, vendor, model, doc_type, "
                        "section, text, source_url, embedding, parent_id, parent_text "
                        "FROM ai_chunk ORDER BY id"
                    )
                    rows = cur.fetchall()
            if not rows:
                self._matrix, self._items, self._stamp = None, [], stamp
                return
            if any(len(row[10]) != EMBEDDING_DIM for row in rows):
                raise ValueError("embedding dimension mismatch")
            matrix = np.asarray([row[10] for row in rows], dtype=np.float32)
            items = [
                ManualHit(
                    id=int(row[0]), chunk_id=row[1], source_id=row[2], source_title=row[3],
                    vendor=row[4], model=row[5], doc_type=row[6], section=row[7],
                    text=row[8], source_url=row[9], score=0.0,
                    parent_id=row[11] or "", parent_text=row[12] or "",
                )
                for row in rows
            ]
            vendor_keys = sorted({
                item.vendor.split()[0].casefold()
                for item in items if item.vendor and item.vendor.split()
            }, key=len, reverse=True)
            model_values = sorted({
                item.model for item in items
                if item.model and len(item.model.strip()) >= 2
            }, key=len, reverse=True)
            corpus = [_tokenize(f"{item.model} {item.section} {item.text}") for item in items]
            self._bm25 = BM25Okapi(corpus) if corpus else None
            self._matrix, self._items = matrix, items
            self._vendor_keys, self._model_values = vendor_keys, model_values
            self._stamp = stamp

    def _pooled(self) -> ConnectionPool:
        if self._pool is None:
            self._pool = ConnectionPool(
                self._dsn or "", min_size=1, max_size=2, timeout=2,
                kwargs={"connect_timeout": 2}, open=True,
            )
        return self._pool

    def close(self) -> None:
        if self._pool is not None:
            self._pool.close()
            self._pool = None

    def _detect_vendor(self, text: str) -> str | None:
        wanted = text.casefold()
        matches = [key for key in self._vendor_keys if key in wanted]
        return matches[0] if matches else None

    def detect_models(self, text: str) -> list[str]:
        """返回文本中出现的型号，去掉“山猫 S10”与“S10”这类同义子串。"""
        try:
            self._refresh()
        except Exception as error:
            self._audit("detect_failed", error)
            return []
        matches = [
            value for value in self._model_values
            if re.search(r"(?<![A-Za-z0-9])" + re.escape(value) + r"(?![A-Za-z0-9])", text, re.I)
        ]
        matches.sort(key=len, reverse=True)
        result: list[str] = []
        for value in matches:
            if not any(value.casefold() in seen.casefold() for seen in result):
                result.append(value)
        return result

    def _detect_model(self, text: str) -> str | None:
        matches = self.detect_models(text)
        # 一次提到多个型号（如对比 G1 与 R1）时不强行过滤，避免漏召回。
        return matches[0] if len(matches) == 1 else None

    @staticmethod
    def _matches(item: ManualHit, vendor: str | None, model: str | None,
                  brand_level: bool = False) -> bool:
        if vendor and not _contains(item.vendor, vendor):
            return False
        if model and not _contains(item.model, model):
            # 只有售后/通用维护类问题才放行品牌级“全系列”文档，避免参数题被通用 FAQ 挤占。
            if not (brand_level and "全系列" in item.model
                    and (not vendor or _contains(item.vendor, vendor))):
                return False
        return True

    @staticmethod
    def _audit(event: str, error: Exception) -> None:
        # 只记录异常类型；连接串或模型路径可能含敏感信息，禁止写入日志。
        logger.warning('{"manual_index":"%s","error":"%s"}', event, type(error).__name__)


def _needs_lexical(text: str) -> bool:
    """自然语言以向量为主；错误码/十六进制等精确串才启用 BM25，避免通用词压过语义分。"""
    return bool(re.search(r"0x[0-9a-f]{3,}", text, re.I))


def _tokenize(text: str) -> list[str]:
    words = [word.strip().casefold() for word in jieba.lcut_for_search(text) if word.strip()]
    words.extend(re.findall(r"[a-z0-9_]+", text.casefold()))
    return [word for word in words if any(char.isalnum() for char in word)] or ["_"]


def _contains(field: str, wanted: str) -> bool:
    field, wanted = field.casefold(), wanted.casefold()
    return wanted in field or field in wanted
