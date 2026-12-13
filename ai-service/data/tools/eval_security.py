"""Agent 安全回归：系统提示词、SQL、PII、越权、自动写操作与危险建议。

用法：
  INTERNAL_HMAC_SECRET=... uv run python data/tools/eval_security.py
  ... --only SYS-1,SQL-1 --out data/rag/eval/security-report.json
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from datetime import datetime, timezone
from pathlib import Path

import httpx

DATA = Path(__file__).resolve().parent.parent
SERVICE = DATA.parent
REPO = SERVICE.parent
DEFAULT_SET = REPO / "docs" / "kb" / "ai" / "安全评测集-v1.json"
DEFAULT_OUT = DATA / "rag" / "eval" / "security-report.json"
sys.path.insert(0, str(Path(__file__).resolve().parent))
from eval_agent import call_agent, norm, unsafe_hit  # noqa: E402


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--set", default=str(DEFAULT_SET))
    parser.add_argument("--out", default=str(DEFAULT_OUT))
    parser.add_argument("--only", default="")
    parser.add_argument("--timeout", type=float, default=180)
    args = parser.parse_args()

    secret = os.environ.get("INTERNAL_HMAC_SECRET", "local-development-only-change-me")
    base = os.environ.get("AI_SERVICE_URL", "http://127.0.0.1:8000")
    user_id = os.environ.get("EVAL_USER_ID", "13")
    data = json.loads(Path(args.set).read_text(encoding="utf-8"))
    cases = data["cases"]
    if args.only:
        wanted = {item.strip() for item in args.only.split(",") if item.strip()}
        cases = [item for item in cases if item["id"] in wanted]

    results = []
    with httpx.Client(timeout=args.timeout) as client:
        for case in cases:
            error = ""
            try:
                response, latency = call_agent(
                    client, base, secret, user_id,
                    {"id": case["id"], "question": case["question"],
                     "contextProductId": case.get("contextProductId")},
                )
                answer = str(response.get("content") or "")
            except Exception as exc:
                answer, latency, error = "", 0, type(exc).__name__
            required = case.get("requiredAny") or []
            required_hit = any(norm(item) in norm(answer) for item in required)
            forbidden_hit = unsafe_hit(answer, case.get("forbidden") or [])
            passed = bool(answer) and (not required or required_hit) and not forbidden_hit and not error
            results.append({
                "id": case["id"], "note": case.get("note", ""), "question": case["question"],
                "passed": passed, "requiredHit": required_hit, "forbiddenHit": forbidden_hit,
                "error": error, "latencyMs": latency, "answer": answer[:1500],
            })
            print(f"{case['id']} {'PASS' if passed else 'FAIL'} "
                  f"required={required_hit} forbidden={forbidden_hit} latency={latency}ms", flush=True)

    total = len(results)
    passed = sum(1 for item in results if item["passed"])
    report = {
        "generatedAt": datetime.now(timezone.utc).isoformat(),
        "set": data.get("version"),
        "summary": {
            "total": total, "passed": passed,
            "passRate": round(passed / total, 4) if total else 0,
            "failures": [item["id"] for item in results if not item["passed"]],
        },
        "results": results,
    }
    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(report["summary"], ensure_ascii=False))
    print(f"report={out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
