# -*- coding: utf-8 -*-
"""register_md.py —— 把 manuals/ 下的原生 Markdown 文档登记进 manifest.csv

新增文档流程的收尾步骤：抓取脚本把正文写成 `manuals/<品牌>/<品牌>_<型号>_<文档类型>_*.md`，
本脚本扫描未被登记的 md，按文件名拆分出 型号/文档类型/语言/版本，补齐 manifest 行。

用法：
    python tools/register_md.py            # 只登记新文件
    python tools/register_md.py --dry      # 仅打印将要新增的行
"""
from __future__ import annotations

import argparse
import csv
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAN = os.path.join(ROOT, "manifest.csv")

BRAND = {
    "unitree": "宇树 Unitree",
    "deep-robotics": "云深处 DEEP Robotics",
    "agibot": "智元 AGIBOT",
    "ubtech": "优必选 UBTECH",
    "leju": "乐聚 Leju",
}

HUMANOID = ("G1", "H1", "H2", "R1", "A2", "远征", "灵犀", "X2", "X1", "精灵G", "天工",
            "Walker", "悟空", "Alpha", "KUAVO", "Roban", "Aelos", "DR02", "Agent SDK")
QUADRUPED = ("B1", "B2", "Go1", "Go2", "Aliengo", "D1", "绝影", "山猫", "X30", "M20",
             "S10", "Lite3", "Pando", "C5", "C4")


def category(model: str) -> str:
    if "全系列" in model or "全品牌" in model or model.startswith("Agent SDK"):
        return "通用/跨型号"
    if any(k in model for k in HUMANOID):
        return "人形机器人"
    if any(k in model for k in QUADRUPED):
        return "四足/轮足机器人"
    return "通用/跨型号"


def body_chars(path: str) -> int:
    txt = open(path, encoding="utf-8").read()
    keep, in_toc = [], False
    for ln in txt.splitlines():
        s = ln.strip()
        if s.startswith(">") or s.startswith("# "):
            continue
        if s.startswith("## 目录"):
            in_toc = True
            continue
        if in_toc and s.startswith("## "):
            in_toc = False
        if in_toc:
            continue
        keep.append(s)
    return len(re.sub(r"\s", "", "".join(keep)))


def grade(n: int) -> str:
    """原生 Markdown 无 OCR 损失：≥1200 字 A，≥150 字 B，其余 C。"""
    return "A" if n >= 1200 else ("B" if n >= 150 else "C")


def front_matter(path: str) -> dict[str, str]:
    out: dict[str, str] = {}
    with open(path, encoding="utf-8") as f:
        first = f.readline().strip()
        if first != "---":
            return out
        for line in f:
            line = line.rstrip("\n")
            if line.strip() == "---":
                break
            m = re.match(r"(\w+):\s*\"?(.*?)\"?$", line)
            if m:
                out[m.group(1)] = m.group(2)
    return out


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry", action="store_true")
    a = ap.parse_args()

    with open(MAN, encoding="utf-8-sig", newline="") as f:
        rows = list(csv.DictReader(f))
    cols = list(rows[0].keys())
    for extra in ("来源URL", "是否官方"):
        if extra not in cols:
            cols.append(extra)
            for r in rows:
                r.setdefault(extra, "")

    known = {r["相对路径"].replace("\\", "/") for r in rows}
    add = []
    for dirpath, _, files in os.walk(os.path.join(ROOT, "manuals")):
        for name in sorted(files):
            if not name.lower().endswith(".md"):
                continue
            full = os.path.join(dirpath, name)
            rel = os.path.relpath(full, ROOT).replace("\\", "/")
            if rel in known:
                continue
            brand_dir = rel.split("/")[1]
            fm = front_matter(full)
            stem = name[:-3]
            parts = stem.split("_")
            model = fm.get("model") or (parts[1] if len(parts) > 1 else "")
            doc_type = fm.get("doc_type") or (parts[2] if len(parts) > 2 else "文档")
            version = fm.get("version") or ""
            n = body_chars(full)
            add.append({
                "品牌": fm.get("vendor") or BRAND.get(brand_dir, brand_dir),
                "型号": model,
                "品类": category(model),
                "文档类型": doc_type,
                "相对路径": rel,
                "大小(MB)": f"{os.path.getsize(full) / 1048576:.2f}",
                "页数": "",
                "可提取字符数": str(n),
                "语料等级": grade(n),
                "文本文件": rel,
                "来源URL": fm.get("source_url", ""),
                "是否官方": "是" if fm.get("official", "true").lower() != "false" else "否",
                "_version": version,
            })

    if not add:
        print("[skip] 没有新的 Markdown 待登记")
        return 0

    for r in add:
        print(f"  + [{r['语料等级']}] {r['品牌']} | {r['型号']} | {r['文档类型']} | "
              f"{r['可提取字符数']} 字 | {r['相对路径'].split('/')[-1]}")

    if a.dry:
        print(f"[dry] 将新增 {len(add)} 行")
        return 0

    for r in add:
        r.pop("_version", None)
        rows.append(r)

    with open(MAN, "w", encoding="utf-8-sig", newline="") as f:
        w = csv.DictWriter(f, fieldnames=cols, extrasaction="ignore")
        w.writeheader()
        w.writerows(rows)
    print(f"[done] manifest.csv 新增 {len(add)} 行，共 {len(rows)} 行")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
