# -*- coding: utf-8 -*-
"""
ocr_page.py —— 纯图片的单页 PDF（海报 / 快速指南）→ Markdown

用法:
  python ocr_page.py <pdf> <out.md> [--title 标题] [--dpi 300]
"""
import argparse
import os
import sys

import numpy as np
import cv2
import pymupdf as fitz

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ocr_common import ocr_array, blocks, render_markdown, save_json  # noqa: E402


def ocr_tiled(bgr, strip_h=2400, overlap=140):
    """大图按横向条带切分识别，坐标合并为全图坐标，去重叠重复框。"""
    h, w = bgr.shape[:2]
    if h <= strip_h * 1.15:
        return ocr_array(bgr)
    boxes, y = [], 0
    while y < h:
        y1 = min(h, y + strip_h)
        sub = bgr[y:y1]
        for b in ocr_array(sub):
            b = dict(b)
            b["y0"] += y
            b["y1"] += y
            b["cy"] += y
            boxes.append(b)
        if y1 >= h:
            break
        y = y1 - overlap
    # 去重：同一文本且中心点接近
    kept = []
    for b in sorted(boxes, key=lambda x: -x["score"]):
        dup = False
        for k in kept:
            if b["text"] == k["text"] and abs(b["cy"] - k["cy"]) < 26 and abs(b["cx"] - k["cx"]) < 40:
                dup = True
                break
        if not dup:
            kept.append(b)
    return kept


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("pdf")
    ap.add_argument("out")
    ap.add_argument("--title", default="")
    ap.add_argument("--dpi", type=int, default=300)
    ap.add_argument("--strip", type=int, default=2400)
    a = ap.parse_args()

    doc = fitz.open(a.pdf)
    page = doc[0]
    pix = page.get_pixmap(matrix=fitz.Matrix(a.dpi / 72, a.dpi / 72),
                          colorspace=fitz.csRGB, alpha=False)
    arr = np.frombuffer(pix.samples, dtype=np.uint8).reshape(pix.height, pix.width, pix.n)
    bgr = cv2.cvtColor(arr[:, :, :3], cv2.COLOR_RGB2BGR)
    print(f"[ocr] {os.path.basename(a.pdf)}  {bgr.shape[1]}x{bgr.shape[0]}px @ {a.dpi}dpi")

    boxes = ocr_tiled(bgr, a.strip)
    md = render_markdown(blocks(boxes))
    title = a.title or os.path.splitext(os.path.basename(a.pdf))[0]
    head = [f"# {title}", "",
            f"> 来源文件：`{os.path.basename(a.pdf)}`（单页海报/指南，纯图片）  ",
            f"> 识别方式：图像 OCR（RapidOCR，{a.dpi}dpi）· 识别框 {len(boxes)} 个  ",
            f"> 注意：OCR 可能有少量错字，编号步骤与图示请对照原 PDF。", ""]
    txt = "\n".join(head) + "\n" + md + "\n"
    with open(a.out, "w", encoding="utf-8") as f:
        f.write(txt)
    save_json(a.out + ".json", boxes)
    print(f"[done] {a.out}  框={len(boxes)} 字符={len(txt)}")


if __name__ == "__main__":
    main()
