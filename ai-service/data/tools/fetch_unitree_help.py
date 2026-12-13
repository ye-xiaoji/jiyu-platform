"""抓取宇树客户服务「帮助中心」全部问答，按型号聚合成 Markdown。

来源：https://serviceconsole.unitree.com/index.html#/help
接口：
  GET https://robot-api.unitree.com/doc?space=help&locale=zh     文档树（478 篇）
  GET <url>                                                       每篇的 Markdown 正文

输出：
  manuals/unitree/unitree_<型号>_常见问题FAQ_zh_<日期>.md
  extracted/_raw_json/unitree_help_<日期>.jsonl                  原文留档（含 path/url/正文）
"""

from __future__ import annotations

import argparse
import json
import re
import ssl
import sys
import time
import subprocess
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent
TREE = "https://robot-api.unitree.com/doc?space=help&locale=zh"
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36"
CTX = ssl.create_default_context()
CTX.check_hostname = False
CTX.verify_mode = ssl.CERT_NONE


def get(url: str, tries: int = 3) -> str:
    """用 curl 取：该 CDN 会拒绝非浏览器 TLS 指纹（python urllib 直接 567）。"""
    last = None
    for i in range(tries):
        cmd = ["curl", "-sSL", "--ssl-no-revoke", "--max-time", "45",
               "-A", UA, "-H", "Referer: https://serviceconsole.unitree.com/",
               "-H", "Accept: application/json,text/plain,*/*", url]
        r = subprocess.run(cmd, capture_output=True)
        if r.returncode == 0 and r.stdout:
            return r.stdout.decode("utf-8", "ignore")
        last = f"curl rc={r.returncode} {r.stderr.decode('utf-8','ignore')[:120]}"
        time.sleep(1.2 * (i + 1))
    raise RuntimeError(f"{url} -> {last}")


def walk(nodes, path, out):
    for n in nodes:
        name = (n.get("name") or n.get("title") or "").strip()
        kids = n.get("children") or []
        if kids:
            walk(kids, path + [name], out)
        elif n.get("url"):
            out.append({
                "path": path[1:] if len(path) > 1 else path,  # 去掉顶层“产品使用/售后处理…”
                "group": path[0] if path else "",
                "name": name,
                "url": n["url"],
                "path_id": n.get("path"),
                "updated": n.get("updateTime"),
            })


def bundle(articles):
    """同一型号下，按二级目录分组，输出 markdown 小节。"""
    lines = []
    cur = None
    for a in articles:
        sub = " / ".join(a["path"][1:]) if len(a["path"]) > 1 else (a["group"] or "通用")
        if sub != cur:
            lines.append("")
            lines.append(f"### {sub}")
            lines.append("")
            cur = sub
        lines.append(f"#### {a['name']}")
        if a.get("updated"):
            lines.append(f"<!-- 更新于 {a['updated']} -->")
        body = (a.get("body") or "").strip()
        if not body:
            body = "_（原文为空或仅为图片）_"
        lines.append("")
        lines.append(body)
        lines.append("")
    return "\n".join(lines)


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--date", default="2026-12-12")
    ap.add_argument("--workers", type=int, default=6)
    a = ap.parse_args()

    tree = json.loads(get(TREE))
    arts: list[dict] = []
    walk(tree["data"]["directory"], [], arts)
    print(f"[tree] {len(arts)} 篇问答")

    def fetch_one(item):
        try:
            item = dict(item)
            item["body"] = get(item["url"])
            return item
        except Exception as e:  # noqa: BLE001
            print("  [fail]", item["name"][:30], e)
            item = dict(item)
            item["body"] = ""
            return item

    with ThreadPoolExecutor(max_workers=a.workers) as ex:
        done = list(ex.map(fetch_one, arts))
    got = sum(1 for d in done if d["body"].strip())
    print(f"[fetch] 有正文 {got} / {len(done)}")

    raw = DATA / "extracted" / "_raw_json" / f"unitree_help_{a.date}.jsonl"
    raw.parent.mkdir(parents=True, exist_ok=True)
    with raw.open("w", encoding="utf-8") as f:
        for d in done:
            f.write(json.dumps(d, ensure_ascii=False) + "\n")
    print(f"[raw] {raw.relative_to(DATA)}")

    groups = defaultdict(list)
    for d in done:
        model = d["path"][0] if d["path"] else "通用"
        groups[model].append(d)

    total = 0
    for model, items in sorted(groups.items(), key=lambda kv: -len(kv[1])):
        safe = re.sub(r'[<>:"/\\|?*\s]+', "", model) or "通用"
        body = bundle(sorted(items, key=lambda x: (x["path"], x["name"])))
        text = "\n".join([
            "---",
            f'title: "宇树 {model} 常见问题与故障排查（帮助中心全量）"',
            'vendor: "宇树 Unitree"',
            f'model: "{model}"',
            'doc_type: "常见问题FAQ"',
            'language: "zh"',
            f'version: "{a.date} 抓取"',
            'source_url: "https://serviceconsole.unitree.com/index.html#/help"',
            'official: "true"',
            f"articles: {len(items)}",
            '---',
            "",
            f"# 宇树 {model} 常见问题与故障排查",
            "",
            f"> 来自宇树官方客户服务帮助中心，共 {len(items)} 篇问答，抓取于 {a.date}。",
            "> 每节标题为原始问句，可直接作为客服问答的召回单元。",
            "",
            body,
            "",
        ])
        out = DATA / "manuals" / "unitree" / f"unitree_{safe}_常见问题FAQ_zh_{a.date}.md"
        out.write_text(text, encoding="utf-8")
        total += len(items)
        print(f"[ok] {out.name}  {len(items)} 篇  {len(text)} 字")
    print(f"[done] {total} 篇归档")


if __name__ == "__main__":
    sys.exit(main())
