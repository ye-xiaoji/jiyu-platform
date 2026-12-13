# -*- coding: utf-8 -*-
"""
ocr_sheet.py —— 印刷拼版 PDF → 逐页 Markdown

适用：一页 PDF 上排了整本说明书的拼版/刀模文件（如优必选 Alpha Ebot、悟空）。
流程：低分辨率检测页面网格 → 按网格以 300dpi 逐页栅格化 → 逐页 OCR → 按页码排序输出。

用法:
  python ocr_sheet.py <pdf> <out.md> [--title 标题] [--dpi 300] [--debug 预览.png]
"""
import argparse
import os
import re
import sys

import numpy as np
import cv2
import pymupdf as fitz

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ocr_common import ocr_array, blocks, render_markdown, save_json  # noqa: E402

DETECT_DPI = 100


# ---------- 网格检测 ----------
def _runs(idx, min_len=1):
    out, s, prev = [], None, None
    for x in idx:
        if s is None:
            s = prev = x
        elif x == prev + 1:
            prev = x
        else:
            if prev - s + 1 >= min_len:
                out.append((s, prev))
            s = prev = x
    if s is not None and prev - s + 1 >= min_len:
        out.append((s, prev))
    return out


def _max_run(v):
    best = cur = 0
    for x in v:
        if x:
            cur += 1
        else:
            if cur > best:
                best = cur
            cur = 0
    return max(best, cur)


def _h_rules(m, min_ratio=0.35):
    """找出跨越画布大部分宽度的横线 y"""
    H, W = m.shape
    ys = []
    for y in range(H):
        idx = np.where(m[y])[0]
        if len(idx) < W * min_ratio:
            continue
        if max((b - a + 1) for a, b in _runs(idx, 1)) > W * min_ratio:
            ys.append(y)
    return ys


def _uniform_chain(xs, tol=0.12):
    """从候选竖线中挑出等间距最长链（页面左右边界）"""
    if len(xs) < 3:
        return xs
    diffs = [xs[i + 1] - xs[i] for i in range(len(xs) - 1)]
    pitch = float(np.median(diffs))
    keep = [xs[0]]
    for i, d in enumerate(diffs):
        if abs(d - pitch) <= pitch * tol:
            keep.append(xs[i + 1])
    if len(keep) < 3:  # 回退：取最常用间距重新走一遍
        hist = {}
        for d in diffs:
            hist[d] = hist.get(d, 0) + 1
        pitch = float(max(hist.items(), key=lambda kv: (kv[1], -kv[0]))[0])
        keep = [x for i, x in enumerate(xs) if i == 0 or abs(xs[i] - xs[i - 1] - pitch) <= pitch * tol]
    return keep


def _v_runs(m, min_len):
    """返回所有长度 > min_len 的竖向连续段 [(x, y0, y1)]"""
    H, W = m.shape
    out = []
    for x in range(W):
        col = m[:, x]
        cur = 0
        for y in range(H):
            if col[y]:
                cur += 1
            else:
                if cur >= min_len:
                    out.append((x, y - cur, y - 1))
                cur = 0
        if cur >= min_len:
            out.append((x, H - cur, H - 1))
    return out


def detect_grid(gray):
    """返回 (col_starts, bands, 说明)，基于“页框竖线”的纵向范围推断行带。"""
    m = (gray < 235).astype(np.uint8)
    H, W = m.shape

    segs = _v_runs(m, int(H * 0.12))
    if not segs:
        return None, None, "未检出竖线段"
    # 按纵向范围聚类（8px 容差）
    clusters = {}
    for x, y0, y1 in segs:
        key = (round(y0 / 8.0), round(y1 / 8.0))
        clusters.setdefault(key, []).append((x, y0, y1))

    cands = []
    for key, items in clusters.items():
        if len(items) < 3:
            continue
        y0 = int(np.median([i[1] for i in items]))
        y1 = int(np.median([i[2] for i in items]))
        cands.append({"n": len(items), "y0": y0, "y1": y1, "h": y1 - y0,
                      "xs": sorted(i[0] for i in items)})
    if not cands:
        return None, None, "竖线段过于零散"

    # 找“高度相近、上下相邻”的一对，作为两行页面
    best, best_score = None, -1
    for a in cands:
        for b in cands:
            if b["y0"] <= a["y1"]:
                continue
            if abs(a["h"] - b["h"]) > a["h"] * 0.12:
                continue
            if b["y0"] - a["y1"] > a["h"] * 0.9:
                continue
            score = a["n"] + b["n"]
            if score > best_score:
                best, best_score = (a, b), score
    if best:
        bands = [(best[0]["y0"], best[0]["y1"]), (best[1]["y0"], best[1]["y1"])]
        pools = [best[0]["xs"], best[1]["xs"]]
    else:
        top = sorted(cands, key=lambda c: -c["n"])[0]
        bands = [(top["y0"], top["y1"])]
        pools = [top["xs"]]

    # 列：把两行里共有的竖线位置合并，取等间距链
    xs = sorted(set(pools[0]) | (set(pools[1]) if len(pools) > 1 else set()))
    xs = [(a + b) // 2 for a, b in _runs(np.array(xs), 1)]
    chain = _uniform_chain(xs)
    if len(chain) < 3:
        return None, bands, f"竖线 {len(xs)} 条但不成等间距，无法切列"
    pitch = float(np.median([chain[i + 1] - chain[i] for i in range(len(chain) - 1)]))
    return chain[:-1], bands, f"页框竖线→{len(chain) - 1}列 pitch={pitch:.1f} 行={len(bands)}"


# ---------- 主流程 ----------
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("pdf")
    ap.add_argument("out")
    ap.add_argument("--title", default="")
    ap.add_argument("--dpi", type=int, default=300)
    ap.add_argument("--debug", default="")
    ap.add_argument("--order", default="auto", choices=["auto", "grid"])
    a = ap.parse_args()

    doc = fitz.open(a.pdf)
    page = doc[0]
    pt_w, pt_h = page.rect.width, page.rect.height
    dpi = DETECT_DPI
    pix = page.get_pixmap(matrix=fitz.Matrix(dpi / 72, dpi / 72),
                          colorspace=fitz.csRGB, alpha=False)
    arr = np.frombuffer(pix.samples, dtype=np.uint8).reshape(pix.height, pix.width, pix.n)
    gray = cv2.cvtColor(arr[:, :, :3], cv2.COLOR_RGB2GRAY)
    H, W = gray.shape
    sx, sy = pt_w / W, pt_h / H

    col_starts, bands, note = detect_grid(gray)
    print(f"[detect] {note}  画布={W}x{H}")
    if col_starts is None:
        print("[error] 网格检测失败，请改用 ocr_page.py 整页识别")
        sys.exit(2)

    # 列宽 = 等间距
    starts = [int(round(c)) for c in col_starts]
    pitch = float(np.median([starts[i + 1] - starts[i] for i in range(len(starts) - 1)])) if len(starts) > 1 else (W - starts[0])
    targets = []
    for bi, (top, bot) in enumerate(bands):
        for ci, x0 in enumerate(starts):
            x1 = int(round(x0 + pitch))
            targets.append((bi, ci, max(0, x0 - 2), top - 2, min(W, x1 - 2), bot + 2))
    print(f"[detect] 子页 {len(targets)} 个，逐页 {a.dpi}dpi 识别中…")

    if a.debug:
        dbg = cv2.cvtColor(gray, cv2.COLOR_GRAY2BGR)
        for _, _, x0, y0, x1, y1 in targets:
            cv2.rectangle(dbg, (x0, y0), (x1, y1), (0, 0, 255), 2)
        cv2.imwrite(a.debug, dbg)

    def crop_ocr(rect_px, dpi=300):
        x0, y0, x1, y1 = rect_px
        clip = fitz.Rect(x0 * sx, y0 * sy, x1 * sx, y1 * sy)
        p = page.get_pixmap(matrix=fitz.Matrix(dpi / 72, dpi / 72),
                            clip=clip, colorspace=fitz.csRGB, alpha=False)
        im = np.frombuffer(p.samples, dtype=np.uint8).reshape(p.height, p.width, p.n)
        return cv2.cvtColor(im[:, :, :3], cv2.COLOR_RGB2BGR)

    pages = []
    for n, (bi, ci, x0, y0, x1, y1) in enumerate(targets, 1):
        im = crop_ocr((x0, y0, x1, y1), a.dpi)
        boxes = ocr_array(im)

        # 页下沿的印刷页码（P1..Pn / 封面 / 封底）
        label = None
        lab_boxes = ocr_array(crop_ocr((x0, y1 + 2, x1, min(H, y1 + 56)), 300))
        for b in lab_boxes:
            t = b["text"].strip().replace(" ", "")
            if re.fullmatch(r"[Pp]\s*\d{1,2}", t):
                label = "P" + re.sub(r"\D", "", t)
                break
            if t in ("封面", "封底"):
                label = t
                break

        # 页眉角标里的章节号（用于生成目录）
        badge = ""
        ph, pw = im.shape[0], im.shape[1]
        for b in boxes:
            t = b["text"].strip()
            if re.fullmatch(r"0?\d{1,2}", t) and b["x0"] < pw * 0.35 and b["y0"] < ph * 0.12:
                badge = t
                break

        body = [b for b in boxes
                if not (re.fullmatch(r"[Pp]\s*\d{1,2}|封面|封底", b["text"].strip().replace(" ", ""))
                        or re.fullmatch(r"0?\d{1,2}", b["text"].strip()))]
        md = render_markdown(blocks(body))
        first = next((ln for ln in md.splitlines() if ln.strip() and not ln.startswith("#")), "")
        first = re.sub(r"^[-•\s]+", "", first)
        pages.append({"band": bi, "col": ci, "label": label, "badge": badge,
                      "first_line": first[:40], "md": md, "nbox": len(boxes)})
        print(f"   子页{n:02d} 行{bi} 列{ci} 页码={label} 章节={badge} 框={len(boxes)} 字={len(md)}")

    # 排序：封面 → P1..Pn → 封底。
    # 印刷拼版常把“后半本+封面封底”排在第一行，故带封面的那一条排在后面。
    cover_band = next((p["band"] for p in pages if p["label"] == "封面"), None)
    if a.order == "grid" or cover_band is None:
        pages.sort(key=lambda p: (p["band"], p["col"]))
    else:
        pages.sort(key=lambda p: (1 if p["band"] == cover_band else 0, p["col"], p["band"]))
    for i, p in enumerate(pages):
        if p["label"] == "封面":
            pages.insert(0, pages.pop(i))
            break
    for i, p in enumerate(pages):
        if p["label"] == "封底":
            pages.insert(len(pages) - 1, pages.pop(i))
            break

    title = a.title or os.path.splitext(os.path.basename(a.pdf))[0]
    out = [f"# {title}", "",
           f"> 来源文件：`{os.path.basename(a.pdf)}`（印刷拼版单页，已按子页切分）  ",
           f"> 识别方式：图像 OCR（RapidOCR），{len(pages)} 个子页  ",
           f"> 排版说明：原件为拼版印刷文件，页码为原书上印刷的 P 编号；已按封面→正文→封底重排。  ",
           f"> 注意：OCR 结果可能有少量错字，关键参数请对照原 PDF 复核。", "",
           "## 目录", ""]
    for p in pages:
        head = p["label"] or f"行{p['band'] + 1}列{p['col'] + 1}"
        out.append(f"- {head}：{p['first_line'] or '（整幅图片）'}")
    out.append("")
    for pg in pages:
        head = pg["label"] or f"行{pg['band'] + 1}列{pg['col'] + 1}"
        out.append(f"## {head}")
        out.append("")
        if pg["md"]:
            out.append(pg["md"])
        else:
            out.append("_（本页无可识别文字，多为整幅图片）_")
        out.append("")
    txt = "\n".join(out)

    with open(a.out, "w", encoding="utf-8") as f:
        f.write(txt)
    save_json(a.out + ".json", pages)
    print(f"[done] 写入 {a.out}  字符数={len(txt)}")


if __name__ == "__main__":
    main()
