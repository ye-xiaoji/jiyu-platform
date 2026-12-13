# -*- coding: utf-8 -*-
"""
ocr_common.py —— OCR 公共模块
- RapidOCR 单页识别 → 带坐标的文本框
- XY-Cut 递归投影切分 → 近似阅读顺序
- 文本清理 / 标题识别 / Markdown 输出
"""
import re
import json

import numpy as np
import cv2

# ---------- OCR ----------

_engine = None


def get_engine():
    global _engine
    if _engine is None:
        from rapidocr_onnxruntime import RapidOCR
        _engine = RapidOCR()
    return _engine


def ocr_array(bgr):
    """对 numpy BGR 图像做 OCR，返回 [{x0,y0,x1,y1,cx,cy,text,score}]"""
    engine = get_engine()
    res, _ = engine(bgr)
    out = []
    if not res:
        return out
    for item in res:
        box, text, score = item[0], item[1], item[2]
        xs = [float(p[0]) for p in box]
        ys = [float(p[1]) for p in box]
        out.append({
            "x0": min(xs), "x1": max(xs),
            "y0": min(ys), "y1": max(ys),
            "cx": sum(xs) / 4.0, "cy": sum(ys) / 4.0,
            "text": text.strip(), "score": float(score),
        })
    return [b for b in out if b["text"]]


# ---------- XY-Cut 阅读顺序 ----------

def _groups_by(intervals, gap_min):
    """给定 [(lo,hi),...]，按间隙切分，返回索引分组的列表（按 lo 升序）"""
    order = sorted(range(len(intervals)), key=lambda i: intervals[i][0])
    groups, cur = [], [order[0]]
    cur_hi = intervals[order[0]][1]
    for i in order[1:]:
        lo, hi = intervals[i]
        if lo - cur_hi > gap_min:
            groups.append(cur)
            cur = [i]
        else:
            cur.append(i)
        cur_hi = max(cur_hi, hi)
    groups.append(cur)
    return groups


def xy_cut(boxes, gap_v=None, gap_h=None):
    """递归投影切分，返回近似阅读顺序的文本框序列。

    gap_v: 判为“分栏”的最小水平空白宽度；gap_h: 判为“换行块”的最小垂直空白高度。
    未指定时按框高度中位数自适应。
    """
    if not boxes:
        return []
    if len(boxes) == 1:
        return list(boxes)

    hs = sorted(b["y1"] - b["y0"] for b in boxes)
    med_h = hs[len(hs) // 2]
    if gap_v is None:
        gap_v = max(18.0, med_h * 0.9)
    if gap_h is None:
        gap_h = max(6.0, med_h * 0.42)

    # 先尝试竖向切（分栏）
    x_iv = [(b["x0"], b["x1"]) for b in boxes]
    vg = _groups_by(x_iv, gap_v)
    if len(vg) > 1:
        out = []
        for g in vg:
            out.extend(xy_cut([boxes[i] for i in g], gap_v, gap_h))
        return out

    # 再尝试横向切（分段）
    y_iv = [(b["y0"], b["y1"]) for b in boxes]
    hg = _groups_by(y_iv, gap_h)
    if len(hg) > 1:
        out = []
        for g in hg:
            out.extend(xy_cut([boxes[i] for i in g], gap_v, gap_h))
        return out

    return sorted(boxes, key=lambda b: (round(b["y0"] / max(med_h * 0.6, 1)), b["x0"]))


def blocks(boxes, gap_v=None, gap_h=None):
    """把文本框聚成块（每块内部顺序已排好），用于段落输出。"""
    if not boxes:
        return []
    hs = sorted(b["y1"] - b["y0"] for b in boxes)
    med_h = hs[len(hs) // 2]
    if gap_h is None:
        gap_h = max(8.0, med_h * 0.9)
    if gap_v is None:
        gap_v = max(24.0, med_h * 1.6)

    ordered = xy_cut(boxes, gap_v, gap_h)
    out, cur, cur_y1 = [], [], None
    for b in ordered:
        if cur and b["y0"] - cur_y1 > gap_h and b["x0"] >= min(c["x0"] for c in cur) - med_h * 3:
            out.append(cur)
            cur = []
        cur.append(b)
        cur_y1 = max(b["y1"], cur_y1 or 0)
    if cur:
        out.append(cur)
    return out


# ---------- 文本清理 ----------

CJK = r"\u4e00-\u9fff\u3000-\u303f\uff00-\uffef"
_TERM = "。！？；：…）”’】》」』.!?;:"


def clean_text(t):
    t = t.replace("\u200b", "").replace("\xa0", " ")
    t = re.sub(r"[ \t]{2,}", " ", t)
    t = re.sub(r"\s+([，。、；：？！）】》])", r"\1", t)
    t = re.sub(r"([（【《])\s+", r"\1", t)
    return t.strip()


def cjk_ratio(s):
    if not s:
        return 0.0
    n = len(re.findall(f"[{CJK}]", s))
    return n / len(s)


def join_lines(lines):
    """把同一块内的行拼成段落；中文直接拼接，英文补空格。"""
    if not lines:
        return ""
    buf = lines[0]
    for nxt in lines[1:]:
        prev = buf.rstrip()
        if not prev:
            buf = nxt
            continue
        if prev.endswith(tuple("，、；：（(,;")) or (prev and prev[-1] not in _TERM and cjk_ratio(prev) > 0.4):
            buf = prev + nxt.lstrip()
        elif prev[-1] in _TERM:
            buf = prev + nxt
        else:
            buf = prev + " " + nxt
    return buf


_HEAD = re.compile(r"^(\d{1,2})\s*[\.、,，]?\s*(\S.{1,18})$")
_SEC = re.compile(r"^([一二三四五六七八九十]{1,3})\s*[、\.]\s*(\S.{1,20})$")


def as_heading(line):
    """判断一行是否是章节标题，是则返回 markdown 标题。"""
    s = line.strip()
    if not s or len(s) > 24:
        return None
    m = _HEAD.match(s)
    if m and cjk_ratio(s) > 0.4 and not re.search(r"[，。；]$", s):
        return f"### {m.group(1)}. {m.group(2)}"
    m = _SEC.match(s)
    if m and cjk_ratio(s) > 0.4 and not re.search(r"[，。；]$", s):
        return f"### {m.group(1)}、{m.group(2)}"
    return None


_BUL = "·•▪●◆■□◦‣∙·"


def split_bullets(s):
    """把被合并进同一段的多条项目符号拆开"""
    parts, cur = [], ""
    for i, ch in enumerate(s):
        if ch in _BUL and (i == 0 or s[i - 1] in "。！？；，、）)】》 " or s[i - 1] in _BUL):
            if cur.strip():
                parts.append(cur.strip())
            cur = ""
        else:
            cur += ch
    if cur.strip():
        parts.append(cur.strip())
    return parts


def render_markdown(blk_list, min_score=0.45):
    """blk_list: list[list[box]] → markdown 正文"""
    lines = []
    for blk in blk_list:
        blk = [b for b in blk if b["score"] >= min_score or len(b["text"]) > 8]
        if not blk:
            continue
        blk.sort(key=lambda b: (round(b["cy"] / 8.0), b["x0"]))
        texts = [clean_text(b["text"]) for b in blk]
        if len(texts) == 1:
            lines.append(texts[0])
        elif all(len(t) <= 14 for t in texts):
            lines.extend(texts)
        else:
            lines.append(join_lines(texts))
    out, prev_blank = [], False
    for ln in lines:
        ln = ln.strip()
        if not ln:
            continue
        # 项目符号条目
        items = split_bullets(ln)
        if len(items) > 1:
            if not prev_blank:
                out.append("")
            out.extend("- " + it for it in items)
            prev_blank = False
            continue
        hd = as_heading(ln)
        if hd:
            if not prev_blank:
                out.append("")
            out.append(hd)
            out.append("")
            prev_blank = True
            continue
        if not prev_blank:
            out.append("")
        out.append(ln)
        prev_blank = False
    return "\n".join(out).strip()


def save_json(path, obj):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=1)


def imread_unicode(path):
    """cv2.imread 不支持中文路径，用 fromfile 兜底"""
    data = np.fromfile(path, dtype=np.uint8)
    return cv2.imdecode(data, cv2.IMREAD_COLOR)
