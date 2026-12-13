"""把 data/manifest.csv 的原始 PDF/OCR 侧车转换为 RAG 文档层。

不做 embedding、不改动原始 PDF；输出：
  data/rag/documents/<vendor>/<model>/<source_id>.md
  data/rag/metadata/sources.csv
"""

from __future__ import annotations

import csv
import hashlib
import re
import subprocess
import sys
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent
MANIFEST = DATA / "manifest.csv"
OUT = DATA / "rag"
DOCS = OUT / "documents"
META = OUT / "metadata"


def clean(value: str | None) -> str:
    return (value or "").strip()


def safe_component(value: str, fallback: str) -> str:
    value = re.sub(r'[<>:"/\\|?*\x00-\x1f]', "-", clean(value))
    value = re.sub(r"\s+", "-", value).strip(".-")
    return value or fallback


def language_of(*values: str) -> str:
    text = " ".join(values)
    if "英文" in text or re.search(r"\bEnglish\b", text, re.I):
        return "en"
    return "zh"


def extract_pdf(path: Path) -> tuple[str, str]:
    if not path.is_file():
        return "", "missing_raw"
    try:
        result = subprocess.run(
            ["pdftotext", "-layout", "-enc", "UTF-8", str(path), "-"],
            capture_output=True,
            timeout=180,
        )
    except FileNotFoundError:
        return "", "pdftotext_missing"
    except subprocess.TimeoutExpired:
        return "", "pdftotext_timeout"
    if result.returncode != 0:
        return "", "pdftotext_failed"
    text = result.stdout.decode("utf-8", errors="replace").strip()
    return text, "ok" if text else "empty_text"


def main() -> int:
    rows = list(csv.DictReader(MANIFEST.open(encoding="utf-8-sig", newline="")))
    DOCS.mkdir(parents=True, exist_ok=True)
    META.mkdir(parents=True, exist_ok=True)
    counters: dict[str, int] = {}
    sources: list[dict[str, str]] = []

    for row in rows:
        raw_rel = clean(row.get("相对路径"))
        if not raw_rel:
            continue
        raw = DATA / raw_rel
        vendor_dir = raw_rel.split("/")[1] if raw_rel.startswith("manuals/") else "misc"
        vendor = clean(row.get("品牌")) or vendor_dir
        model = clean(row.get("型号")) or "unknown"
        doc_type = clean(row.get("文档类型")) or "文档"
        language = language_of(raw.name, doc_type, clean(row.get("型号")))
        key = f"{vendor_dir}-{safe_component(model, 'model')}"
        counters[key] = counters.get(key, 0) + 1
        source_id = f"{key}-{counters[key]:02d}"

        sidecar = clean(row.get("文本文件"))
        if sidecar:
            side_path = DATA / sidecar
            text = side_path.read_text(encoding="utf-8-sig", errors="replace") if side_path.is_file() else ""
            status = "sidecar" if text else "sidecar_missing"
        else:
            text, status = extract_pdf(raw)

        # 文档自带的 H1 降为 H2：正文标题已在 front-matter 之后统一给出，避免一篇文档多个 H1
        text = re.sub(r"(?m)^#\s+", "## ", text).strip()
        checksum = hashlib.sha256(text.encode("utf-8")).hexdigest()[:16] if text else ""
        model_dir = safe_component(model, "model")
        target_dir = DOCS / vendor_dir / model_dir
        target_dir.mkdir(parents=True, exist_ok=True)
        target = target_dir / f"{source_id}.md"

        front = [
            "---",
            f"source_id: {source_id}",
            f"vendor: {vendor}",
            f"model: {model}",
            f"category: {clean(row.get('品类'))}",
            f"doc_type: {doc_type}",
            f"language: {language}",
            f"raw_path: {raw_rel}",
            f"pages: {clean(row.get('页数'))}",
            f"manifest_chars: {clean(row.get('可提取字符数'))}",
            f"grade: {clean(row.get('语料等级'))}",
            f"text_status: {status}",
            f"text_sha256_16: {checksum}",
            f"source_url: {clean(row.get('来源URL'))}",
            f"official: {clean(row.get('是否官方')) or '是'}",
            "---",
            "",
            f"# {vendor} {model} - {doc_type}",
            "",
        ]
        body = text if text else "_（未提取到文本；需要 OCR 或补充文字版）_"
        target.write_text("\n".join(front) + body + "\n", encoding="utf-8")

        sources.append({
            "source_id": source_id,
            "vendor": vendor,
            "model": model,
            "category": clean(row.get("品类")),
            "doc_type": doc_type,
            "language": language,
            "raw_path": raw_rel,
            "text_path": target.relative_to(DATA).as_posix(),
            "pages": clean(row.get("页数")),
            "chars": str(len(text)),
            "grade": clean(row.get("语料等级")),
            "text_status": status,
            "text_sha256_16": checksum,
            "source_url": clean(row.get("来源URL")),
            "official": clean(row.get("是否官方")) or "是",
        })

    with (META / "sources.csv").open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=list(sources[0]) if sources else ["source_id"])
        writer.writeheader()
        writer.writerows(sources)

    status_counts: dict[str, int] = {}
    for item in sources:
        status_counts[item["text_status"]] = status_counts.get(item["text_status"], 0) + 1
    print(f"documents={len(sources)} status={status_counts}")
    print(f"output={OUT}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
