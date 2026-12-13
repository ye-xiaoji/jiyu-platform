"""把 L4 切块写入 ai_chunk，并生成 512 维中文 embedding。

用法：
  uv run python data/tools/ingest_chunks.py
  uv run python data/tools/ingest_chunks.py --rebuild
  uv run python data/tools/ingest_chunks.py --limit 200 --dry-run

连接串优先读 DATABASE_URL；否则用 DB_* 或 libpq 的 PGHOST/PGPASSWORD 等变量。
模型默认从 ai-service/models/fastembed 加载，也可用 FASTEMBED_CACHE_PATH 覆盖。
本脚本只写 ai_chunk，不修改业务表。
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
from pathlib import Path

import psycopg
from fastembed import TextEmbedding

DATA = Path(__file__).resolve().parent.parent
CHUNKS = DATA / "rag" / "chunks"
SERVICE = DATA.parent
DEFAULT_CACHE = SERVICE / "models" / "fastembed"
sys.path.insert(0, str(SERVICE))
from app.embedding import EMBEDDING_DIM, EMBEDDING_MODEL, embedding_text  # noqa: E402

DEFAULT_MODEL = EMBEDDING_MODEL


def dsn_from_env() -> str:
    url = os.environ.get("DATABASE_URL", "").strip()
    if url:
        return url
    password = os.environ.get("DB_PASSWORD") or os.environ.get("PGPASSWORD", "")
    if not password:
        raise SystemExit("DATABASE_URL, DB_PASSWORD or PGPASSWORD is required")
    return psycopg.conninfo.make_conninfo(
        host=os.environ.get("DB_HOST") or os.environ.get("PGHOST", "127.0.0.1"),
        port=os.environ.get("DB_PORT") or os.environ.get("PGPORT", "5432"),
        dbname=os.environ.get("DB_NAME") or os.environ.get("PGDATABASE", "jiyu"),
        user=os.environ.get("DB_USERNAME") or os.environ.get("PGUSER", "postgres"),
        password=password,
    )


def read_chunks(limit: int | None) -> list[dict]:
    rows: list[dict] = []
    for path in sorted(CHUNKS.rglob("*.jsonl")):
        with path.open(encoding="utf-8") as handle:
            for line in handle:
                line = line.strip()
                if not line:
                    continue
                item = json.loads(line)
                text = str(item.get("text", "")).strip()
                if not text:
                    continue
                rows.append(item)
                if limit and len(rows) >= limit:
                    return rows
    return rows


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--rebuild", action="store_true", help="忽略 content_hash，重算全部切块")
    parser.add_argument("--limit", type=int, default=0, help="只处理前 N 条，用于冒烟")
    parser.add_argument("--batch-size", type=int, default=64)
    parser.add_argument("--dry-run", action="store_true", help="只统计，不写库、不加载模型")
    parser.add_argument("--model", default=os.environ.get("EMBEDDING_MODEL", DEFAULT_MODEL))
    parser.add_argument("--cache-dir", default=os.environ.get("FASTEMBED_CACHE_PATH", str(DEFAULT_CACHE)))
    args = parser.parse_args()

    limit = args.limit or None
    chunks = read_chunks(limit)
    if not chunks:
        raise SystemExit("no chunks found")
    print(f"chunks={len(chunks)} model={args.model} cache={args.cache_dir}")
    if args.dry_run:
        return 0

    dsn = dsn_from_env()
    with psycopg.connect(dsn) as conn:
        with conn.cursor() as cur:
            cur.execute("SELECT to_regclass('public.ai_chunk')")
            if cur.fetchone()[0] is None:
                raise SystemExit("ai_chunk is missing; run backend Flyway migration V30+ first")
            cur.execute("SELECT chunk_id, content_hash, embedding_model, parent_id, parent_text FROM ai_chunk")
            existing = {row[0]: (row[1], row[2], row[3], row[4]) for row in cur.fetchall()}
            wanted = {item["chunk_id"] for item in chunks}

        todo = []
        metadata_updates = []
        for item in chunks:
            digest = hashlib.sha256(item["text"].encode("utf-8")).hexdigest()
            previous = existing.get(item["chunk_id"])
            parent = (str(item.get("parent_id", ""))[:180], str(item.get("parent_text", ""))[:1800])
            if not args.rebuild and previous is not None and previous[:2] == (digest, args.model):
                if previous[2:] != parent:
                    metadata_updates.append((parent[0], parent[1], item["chunk_id"]))
                continue
            todo.append((item, digest))
        print(f"up_to_date={len(chunks) - len(todo)} to_embed={len(todo)} parent_updates={len(metadata_updates)}")
        if not todo and not metadata_updates:
            return 0
        if metadata_updates:
            with conn.cursor() as cur:
                cur.executemany(
                    "UPDATE ai_chunk SET parent_id = %s, parent_text = %s, updated_at = now() WHERE chunk_id = %s",
                    metadata_updates,
                )
            conn.commit()
        if not todo:
            return 0

        model = TextEmbedding(model_name=args.model, cache_dir=args.cache_dir)
        sql = """
            INSERT INTO ai_chunk (
                chunk_id, source_id, source_title, vendor, model, doc_type, language, section,
                text, chars, source_url, official, content_hash, embedding_model, embedding_dim,
                parent_id, parent_text, embedding, updated_at
            ) VALUES (
                %s, %s, %s, %s, %s, %s, %s, %s,
                %s, %s, %s, %s, %s, %s, %s,
                %s, %s, %s, now()
            )
            ON CONFLICT (chunk_id) DO UPDATE SET
                source_id = EXCLUDED.source_id,
                source_title = EXCLUDED.source_title,
                vendor = EXCLUDED.vendor,
                model = EXCLUDED.model,
                doc_type = EXCLUDED.doc_type,
                language = EXCLUDED.language,
                section = EXCLUDED.section,
                text = EXCLUDED.text,
                chars = EXCLUDED.chars,
                source_url = EXCLUDED.source_url,
                official = EXCLUDED.official,
                content_hash = EXCLUDED.content_hash,
                embedding_model = EXCLUDED.embedding_model,
                embedding_dim = EXCLUDED.embedding_dim,
                parent_id = EXCLUDED.parent_id,
                parent_text = EXCLUDED.parent_text,
                embedding = EXCLUDED.embedding,
                updated_at = now()
            WHERE ai_chunk.content_hash IS DISTINCT FROM EXCLUDED.content_hash
               OR ai_chunk.embedding_model IS DISTINCT FROM EXCLUDED.embedding_model
        """
        written = 0
        for start in range(0, len(todo), args.batch_size):
            batch = todo[start:start + args.batch_size]
            vectors = list(model.passage_embed([embedding_text(item) for item, _ in batch]))
            rows = []
            for (item, digest), vector in zip(batch, vectors):
                if len(vector) != EMBEDDING_DIM:
                    raise SystemExit(f"unexpected embedding_dim={len(vector)}")
                rows.append((
                    item["chunk_id"], item["source_id"], str(item.get("source_title", ""))[:300],
                    str(item.get("vendor", ""))[:120], str(item.get("model", ""))[:120],
                    str(item.get("doc_type", ""))[:80], str(item.get("language", "zh"))[:16],
                    str(item.get("section", ""))[:500], item["text"], int(item["chars"]),
                    str(item.get("source_url", ""))[:500], bool(item.get("official", True)),
                    digest, args.model, EMBEDDING_DIM,
                    str(item.get("parent_id", ""))[:180], str(item.get("parent_text", ""))[:1800],
                    [float(value) for value in vector],
                ))
            with conn.cursor() as cur:
                cur.executemany(sql, rows)
            conn.commit()
            written += len(rows)
            print(f"embedded={written}/{len(todo)}", flush=True)

        if not limit:
            with conn.cursor() as cur:
                stale = [chunk_id for chunk_id in existing if chunk_id not in wanted]
                if stale:
                    cur.execute("DELETE FROM ai_chunk WHERE chunk_id = ANY(%s)", (stale,))
                    conn.commit()
                cur.execute("SELECT count(*), count(DISTINCT source_id) FROM ai_chunk")
                total, sources = cur.fetchone()
                print(f"table_chunks={total} sources={sources} removed={len(stale)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
