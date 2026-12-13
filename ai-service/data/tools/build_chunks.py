"""把 L2 规范化 Markdown 切成可入库的 RAG chunks（不做 embedding）。

输出：
  data/rag/chunks/<vendor>/<model>/<source_id>.jsonl
  data/rag/metadata/chunks_summary.csv
"""

from __future__ import annotations

import csv
import json
import re
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent
DOCS = DATA / "rag" / "documents"
OUT = DATA / "rag" / "chunks"
SUMMARY = DATA / "rag" / "metadata" / "chunks_summary.csv"
TARGET, MAX, MIN, OVERLAP = 360, 520, 80, 60
PARENT_MAX = 1600
HEADING = re.compile(r"^(#{2,4})\s+(.+?)\s*$")
# 部分侧车文档自带第二层 frontmatter（title/version/source_url），它不是正文。
NESTED_FRONT = re.compile(r"\A---\s*\n.*?\n---\s*\n", re.S)


def clean_body(body: str) -> tuple[str, str]:
    """去掉正文开头的元数据块，并返回首个 H1 作为来源标题。"""
    body = body.lstrip("﻿\n")
    title = ""
    if body.startswith("# "):
        heading, _, rest = body.partition("\n")
        title = heading[2:].strip()
        rest = rest.lstrip("\n")
        while NESTED_FRONT.match(rest):
            rest = NESTED_FRONT.sub("", rest, count=1).lstrip("\n")
        body = heading + "\n" + rest
    return body, title


def parse_front(text: str) -> tuple[dict[str, str], str]:
    if not text.startswith("---"):
        return {}, text
    end = text.find("\n---", 3)
    if end < 0:
        return {}, text
    meta = {}
    for line in text[3:end].splitlines():
        if ":" in line:
            key, value = line.split(":", 1)
            meta[key.strip()] = value.strip()
    return meta, text[end + 4 :].lstrip("\n")


def sections(body: str):
    path: list[str] = []
    title = ""
    buf: list[str] = []
    for line in body.splitlines():
        match = HEADING.match(line)
        if match:
            if buf:
                yield " > ".join(path) or title, "\n".join(buf).strip()
            level = len(match.group(1))
            title = match.group(2)
            del path[max(0, level - 2) :]
            path.append(title)
            buf = []
        else:
            buf.append(line)
    if buf:
        yield " > ".join(path) or title, "\n".join(buf).strip()


def hard_split(text: str, limit: int) -> list[str]:
    return [text[i : i + limit] for i in range(0, len(text), limit)] or [""]


def table_split(paragraph: str) -> list[str]:
    lines = paragraph.splitlines()
    if len(lines) >= 3 and lines[0].startswith("|") and lines[1].startswith("|"):
        header = "\n".join(lines[:2])
        rows = lines[2:]
        out: list[str] = []
        current = header
        for row in rows:
            if len(current) + len(row) + 1 > MAX:
                out.append(current)
                current = header + "\n" + row
            else:
                current += "\n" + row
        out.append(current)
        return out
    return hard_split(paragraph, MAX)


def split_text(text: str) -> list[str]:
    text = text.strip()
    if not text:
        return []
    if len(text) <= TARGET:
        return [text] if len(text) >= 40 else []
    paragraphs = [p.strip() for p in re.split(r"\n\s*\n", text) if p.strip()]
    units: list[str] = []
    for para in paragraphs:
        units.extend(table_split(para) if len(para) > MAX else [para])
    chunks: list[str] = []
    current = ""
    for unit in units:
        if current and len(current) + len(unit) + 2 > MAX:
            chunks.append(current.strip())
            overlap = current[-OVERLAP:] if OVERLAP else ""
            current = (
                overlap + "\n\n" + unit
                if overlap and len(overlap) + len(unit) + 2 <= MAX
                else unit
            )
        else:
            current += ("\n\n" if current else "") + unit
    if current.strip():
        chunks.append(current.strip())
    merged: list[str] = []
    for chunk in chunks:
        if merged and len(chunk) < MIN and len(merged[-1]) + len(chunk) + 2 <= MAX:
            merged[-1] = merged[-1] + "\n\n" + chunk
        else:
            merged.append(chunk)
    final: list[str] = []
    for chunk in merged:
        chunk = chunk.strip()
        if not chunk:
            continue
        if len(chunk) > MAX:
            final.extend(part for part in hard_split(chunk, MAX) if len(part) >= 40)
        elif len(chunk) >= 40:
            final.append(chunk)
    return final


def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    SUMMARY.parent.mkdir(parents=True, exist_ok=True)
    summary = []
    total_chunks = 0
    total_chars = 0
    for doc in sorted(DOCS.rglob("*.md")):
        text = doc.read_text(encoding="utf-8-sig", errors="replace")
        meta, body = parse_front(text)
        body, heading = clean_body(body)
        source_id = meta.get("source_id") or doc.stem
        vendor = meta.get("vendor", "unknown")
        model = meta.get("model", "unknown")
        doc_type = meta.get("doc_type", "")
        language = meta.get("language", "zh")
        source_title = heading or f"{vendor} {model} {doc_type}".strip()
        source_url = meta.get("source_url", "")
        official = meta.get("official", "").strip().lower() in {"是", "true", "1", "yes"}
        items = []
        ordinal = 0
        for section, content in sections(body):
            for chunk in split_text(content):
                if not chunk:
                    continue
                ordinal += 1
                items.append({
                    "chunk_id": f"{source_id}#{ordinal:04d}",
                    "source_id": source_id,
                    "source_title": source_title,
                    "vendor": vendor,
                    "model": model,
                    "doc_type": doc_type,
                    "language": language,
                    "section": section,
                    "text": chunk,
                    "chars": len(chunk),
                    "source_url": source_url,
                    "official": official,
                })
                total_chars += len(chunk)
        if not items:
            continue
        # 连续子块按字符预算聚合成父块；即使 PDF 没有标题也能得到可回填的上下文窗口。
        groups: list[list[dict]] = []
        group: list[dict] = []
        size = 0
        for item in items:
            if group and size + item["chars"] > PARENT_MAX:
                groups.append(group)
                group, size = [], 0
            group.append(item)
            size += item["chars"]
        if group:
            groups.append(group)
        for index, members in enumerate(groups, 1):
            parent_id = f"{source_id}#P{index:03d}"
            parent_text = "\n".join(member["text"] for member in members)[:PARENT_MAX]
            for member in members:
                member["parent_id"] = parent_id
                member["parent_text"] = parent_text
        target_dir = OUT / doc.parent.relative_to(DOCS)
        target_dir.mkdir(parents=True, exist_ok=True)
        target = target_dir / f"{source_id}.jsonl"
        with target.open("w", encoding="utf-8") as handle:
            for item in items:
                handle.write(json.dumps(item, ensure_ascii=False) + "\n")
        total_chunks += len(items)
        summary.append({
            "source_id": source_id,
            "vendor": vendor,
            "model": model,
            "doc_type": doc_type,
            "chunks": len(items),
            "chars": sum(item["chars"] for item in items),
            "path": target.relative_to(DATA).as_posix(),
        })
    with SUMMARY.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=list(summary[0]) if summary else ["source_id"])
        writer.writeheader()
        writer.writerows(summary)
    print(f"documents={len(summary)} chunks={total_chunks} chars={total_chars}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
