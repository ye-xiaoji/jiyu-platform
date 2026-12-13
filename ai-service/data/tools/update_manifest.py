# -*- coding: utf-8 -*-
"""
update_manifest.py —— 把 ocr/ 下的文本侧车（*.md）写回 manifest.csv

- 新增列「文本文件」：该 PDF 对应的可用文本（OCR 或矢量抽取）
- 重算「可提取字符数」与「语料等级」：正文非空白字符数 ≥1200→A，≥400→B，否则 C
"""
import csv
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OCR = os.path.join(ROOT, "extracted")
MAN = os.path.join(ROOT, "manifest.csv")


def sidecar(stem):
    for name in (f"{stem}.ocr.md", f"{stem}.md"):
        p = os.path.join(OCR, name)
        if os.path.exists(p):
            return p
    return None


def body_chars(path):
    """去掉标题/引用块/目录后的正文非空白字符数"""
    txt = open(path, encoding="utf-8").read()
    keep, in_toc = [], False
    for ln in txt.splitlines():
        s = ln.strip()
        if s.startswith(">"):
            continue
        if s.startswith("## 目录"):
            in_toc = True
            continue
        if in_toc and s.startswith("## "):
            in_toc = False
        if in_toc or s.startswith("# "):
            continue
        keep.append(s)
    body = "".join(keep)
    return len(re.sub(r"\s", "", body))


def grade(n):
    return "A" if n >= 1200 else ("B" if n >= 400 else "C")


def main():
    with open(MAN, encoding="utf-8-sig", newline="") as f:
        rows = list(csv.DictReader(f))
    cols = list(rows[0].keys())
    if "文本文件" not in cols:
        cols.append("文本文件")

    changed = []
    for r in rows:
        # 原生 Markdown/DOCX 文档：自身即文本，不需要侧车
        if r["相对路径"].lower().endswith((".md", ".txt")):
            p = os.path.join(ROOT, r["相对路径"])
            if os.path.exists(p):
                n = body_chars(p)
                r["可提取字符数"] = str(n)
                # 原生 md 无 OCR 损失，短但有实质内容也至少给 B
                r["语料等级"] = "A" if n >= 1200 else ("B" if n >= 150 else "C")
                r["文本文件"] = r["相对路径"]
            continue
        stem = os.path.splitext(os.path.basename(r["相对路径"].replace("\\", "/")))[0]
        p = sidecar(stem)
        if not p:
            r["文本文件"] = ""
            continue
        n = body_chars(p)
        rel = os.path.relpath(p, ROOT).replace("\\", "/")
        is_ocr = ".ocr." in os.path.basename(p)
        g = grade(n) if is_ocr else "A"  # 矢量文本无识别损失，直接 A
        old = (r["可提取字符数"], r["语料等级"])
        r["可提取字符数"] = str(n)
        r["语料等级"] = g
        r["文本文件"] = rel
        if old != (str(n), g):
            changed.append((stem, old, (str(n), g)))

    with open(MAN, "w", encoding="utf-8-sig", newline="") as f:
        w = csv.DictWriter(f, fieldnames=cols)
        w.writeheader()
        w.writerows(rows)

    for stem, old, new in changed:
        print(f"  {stem}: {old} → {new}")
    print(f"[done] manifest.csv 更新 {len(changed)} 行，含文本侧车 {sum(1 for r in rows if r['文本文件'])} 个")


if __name__ == "__main__":
    main()
