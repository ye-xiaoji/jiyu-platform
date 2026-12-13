"""跑 32 条种子问题，统计手册召回的 hit@k 与 MRR。

用法：
  DATABASE_URL=... uv run python data/tools/eval_retrieval.py
  uv run python data/tools/eval_retrieval.py --out data/rag/eval/retrieval-report.json
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent
SERVICE = DATA.parent
sys.path.insert(0, str(SERVICE))

from app.config import Settings  # noqa: E402
from app.manuals import ManualIndex  # noqa: E402

QUESTIONS = DATA / "rag" / "eval" / "questions.seed.jsonl"


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--questions", default=str(QUESTIONS))
    parser.add_argument("--out", default="")
    parser.add_argument("--limit", type=int, default=5)
    args = parser.parse_args()
    dsn = os.environ.get("DATABASE_URL", "").strip()
    if not dsn and not (os.environ.get("PGHOST") and os.environ.get("PGPASSWORD")):
        raise SystemExit("DATABASE_URL or PGHOST/PGPASSWORD is required")
    settings = Settings(
        _env_file=None, internal_hmac_secret=os.environ.get("INTERNAL_HMAC_SECRET", "local-eval"),
        database_url=dsn,
    )
    index = ManualIndex(settings)
    index.warmup()
    if not index.loaded:
        raise SystemExit("manual index is not loaded; check ai_chunk and model cache")

    all_rows = [json.loads(line) for line in Path(args.questions).read_text(encoding="utf-8").splitlines() if line]
    rows = [row for row in all_rows if not row.get("negative")]
    negative = len(all_rows) - len(rows)
    hits = {k: 0 for k in (1, 3, 5)}
    reciprocal = 0.0
    failures = []
    details = []
    for row in rows:
        expected = set(row.get("expected_sources") or [])
        found = index.search_sync(row["question"], limit=args.limit)
        ranked = [hit.source_id for hit in found]
        ranks = [i + 1 for i, source in enumerate(ranked) if source in expected]
        rank = min(ranks) if ranks else None
        for k in hits:
            if rank is not None and rank <= k:
                hits[k] += 1
        if rank:
            reciprocal += 1 / rank
        else:
            failures.append({
                "id": row["id"], "question": row["question"], "expected": sorted(expected),
                "returned": ranked,
            })
        details.append({
            "id": row["id"], "question": row["question"], "expected": sorted(expected),
            "rank": rank, "returned": [
                {"source_id": hit.source_id, "source_title": hit.source_title,
                 "section": hit.section, "score": round(hit.score, 4)}
                for hit in found
            ],
        })
    total = len(rows)
    report = {
        "questions": total,
        "negativeQuestions": negative,
        "hit@1": round(hits[1] / total, 4),
        "hit@3": round(hits[3] / total, 4),
        "hit@5": round(hits[5] / total, 4),
        "mrr": round(reciprocal / total, 4),
        "failures": failures,
        "details": details,
    }
    print(json.dumps({k: report[k] for k in ("questions", "hit@1", "hit@3", "hit@5", "mrr")},
                     ensure_ascii=False))
    if failures:
        print(f"failures={len(failures)}")
        for failure in failures:
            print(f"  {failure['id']} expected={failure['expected']} returned={failure['returned'][:3]}")
    if args.out:
        Path(args.out).write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"report={args.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
