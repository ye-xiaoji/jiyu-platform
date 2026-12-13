"""把在线文档页（HTML）抓成带元数据的 Markdown，供 RAG 文档层直接消费。

用法：
    python tools/fetch_docs.py jobs.json            # 抓取，输出到 jobs 里指定的 path
    python tools/fetch_docs.py jobs.json --dry      # 只打印解析结果，不写文件

jobs.json 为数组，每项：
{
  "url": "https://...",
  "path": "manuals/ubtech/xxx.md",       # 相对 data/ 的输出路径
  "vendor": "优必选 UBTECH",
  "model": "天工行者 Walker TienKung",
  "doc_type": "故障排查",
  "language": "zh",
  "version": "V2.0.7.x",
  "selector": "article",                 # 可选，正文容器 CSS 选择器
  "strip": ["nav", "footer"]             # 可选，额外剔除的选择器
}

设计要点：
- 只保留正文，剔除导航/侧边栏/页脚/“本页总览”/上一页下一页；
- 表格转 Markdown 表格（RAG 里表格整表保留，不切）；
- 图片保留 alt 与地址，但不下载（图注对客服有用，图本身后续再补）；
- 顶部写 YAML front matter，字段与 metadata/sources.csv 对齐。
"""

from __future__ import annotations

import argparse
import json
import re
import ssl
import sys
import urllib.request
from pathlib import Path

from bs4 import BeautifulSoup
from markdownify import markdownify as md

DATA = Path(__file__).resolve().parent.parent
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"

DROP_TAGS = ["script", "style", "nav", "footer", "aside", "noscript", "svg", "form", "button"]
DROP_SELECTORS = [
    ".theme-doc-toc-desktop", ".theme-doc-toc-mobile", ".pagination-nav",
    ".theme-doc-breadcrumbs", ".navbar", ".menu", ".table-of-contents",
    ".breadcrumb", ".sidebar", ".toc", "[class*=cookie]", "[class*=Cookie]",
    "#cookie", ".header", ".footer", ".nav",
]
DROP_TEXT = re.compile(r"^(本页总览|上一页|下一页|跳到主要内容|跳转到正文|目录|搜索|正在加载文档…?|只接受必要的cookie|好吧|同意)$")
DROP_LINE = re.compile(r"(我们如何使用cookie|Cookie政策|接受所有cookie|隐私政策更新)")


def fetch(url: str, timeout: int = 40) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept-Language": "zh-CN,zh;q=0.9"})
    ctx = ssl.create_default_context()
    try:
        with urllib.request.urlopen(req, timeout=timeout, context=ctx) as r:
            raw = r.read()
    except (ssl.SSLError, urllib.error.URLError) as e:
        # 厂商站点常见：证书过期/链不完整。只读公开文档，降级为不校验。
        if "CERTIFICATE" not in repr(e).upper() and not isinstance(e, ssl.SSLError):
            raise
        ctx = ssl._create_unverified_context()
        with urllib.request.urlopen(req, timeout=timeout, context=ctx) as r:
            raw = r.read()
    for enc in ("utf-8", "gb18030"):
        try:
            return raw.decode(enc)
        except UnicodeDecodeError:
            continue
    return raw.decode("utf-8", "ignore")


def pick_by_key(soup: BeautifulSoup, key: str, min_chars: int = 400):
    """取“包含关键短语、且文字最少”的容器——CMS 站点里通常正好是正文块。"""
    best = None
    for el in soup.find_all(True):
        if el.name in ("script", "style", "html", "body"):
            continue
        t = el.get_text(" ", strip=True)
        if len(t) < min_chars or key not in t:
            continue
        if best is None or len(t) < len(best.get_text(" ", strip=True)):
            best = el
    return best


def pick_root(soup: BeautifulSoup, selector: str | None, key: str | None = None):
    if key:
        node = pick_by_key(soup, key)
        if node:
            return node
    if selector:
        node = soup.select_one(selector)
        if node:
            return node
    for sel in ("article", "main", ".theme-doc-markdown", ".markdown", "#content", ".content", "body"):
        node = soup.select_one(sel)
        if node and len(node.get_text(strip=True)) > 200:
            return node
    return soup.body or soup


def clean_html(root, extra_strip: list[str]):
    for tag in DROP_TAGS:
        for n in root.find_all(tag):
            n.decompose()
    for sel in DROP_SELECTORS + extra_strip:
        try:
            for n in root.select(sel):
                n.decompose()
        except Exception:
            pass
    # 去掉纯导航性短文本块
    for n in root.find_all(["div", "span", "p", "li"]):
        if n.find(["div", "table", "ul", "ol", "pre", "img", "h1", "h2", "h3"]):
            continue
        txt = n.get_text(" ", strip=True)
        if txt and DROP_TEXT.match(txt):
            n.decompose()
    return root


def to_markdown(root) -> str:
    text = md(
        str(root),
        heading_style="ATX",
        bullets="-",
        strip=["span"],
        escape_asterisks=False,
        escape_underscores=False,
    )
    text = re.sub(r"\n{3,}", "\n\n", text)
    text = re.sub(r"[ \t]+\n", "\n", text)
    lines = [ln.rstrip() for ln in text.splitlines()]
    lines = [ln for ln in lines if not DROP_LINE.search(ln)]
    # 去掉连续重复的空行与孤立分隔线
    out, prev = [], None
    for ln in lines:
        if ln == prev and ln in ("", "---", "***"):
            continue
        out.append(ln)
        prev = ln
    return "\n".join(out).strip()


def front_matter(job: dict, title: str, chars: int) -> str:
    def q(v):
        v = str(v or "").replace('"', "'")
        return f'"{v}"'

    return "\n".join([
        "---",
        f"title: {q(title)}",
        f"vendor: {q(job.get('vendor'))}",
        f"model: {q(job.get('model'))}",
        f"doc_type: {q(job.get('doc_type'))}",
        f"language: {q(job.get('language', 'zh'))}",
        f"version: {q(job.get('version', ''))}",
        f"source_url: {q(job['url'])}",
        'official: "true"',
        f"chars: {chars}",
        f"fetched_at: {q(job.get('fetched_at', '2026-12-12'))}",
        "---",
        "",
    ])


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("jobs")
    ap.add_argument("--dry", action="store_true")
    ap.add_argument("--min-chars", type=int, default=150)
    a = ap.parse_args()

    jobs = json.loads(Path(a.jobs).read_text(encoding="utf-8"))
    ok, bad = 0, []
    for job in jobs:
        try:
            html = fetch(job["url"])
            if job.get("json_html"):
                payload = json.loads(html)
                html = payload.get(job.get("html_key", "html")) or ""
                if job.get("title_key") and payload.get(job["title_key"]):
                    job = {**job, "title": payload[job["title_key"]]}
            soup = BeautifulSoup(html, "lxml")
            root = pick_root(soup, job.get("selector"), job.get("key"))
            clean_html(root, job.get("strip", []))
            body = to_markdown(root)
            title = job.get("title") or (soup.title.get_text(strip=True) if soup.title else job["url"])
            if len(body) < a.min_chars:
                bad.append((job["url"], f"正文过短 {len(body)}"))
                print(f"[skip] {job['url']} 正文仅 {len(body)} 字")
                continue
            content = front_matter(job, title, len(body)) + body + "\n"
            if a.dry:
                print(f"=== {job['url']}\n{content[:1200]}\n")
            else:
                out = DATA / job["path"]
                out.parent.mkdir(parents=True, exist_ok=True)
                out.write_text(content, encoding="utf-8")
                print(f"[ok] {job['path']}  {len(body)} 字  <- {job['url']}")
            ok += 1
        except Exception as e:  # noqa: BLE001
            bad.append((job["url"], repr(e)))
            print(f"[fail] {job['url']}  {e!r}")
    print(f"\n完成 {ok} / {len(jobs)}；失败 {len(bad)}")
    for u, why in bad:
        print("  -", u, why)


if __name__ == "__main__":
    sys.exit(main())
