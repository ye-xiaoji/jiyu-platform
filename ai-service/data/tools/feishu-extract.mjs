// 飞书公开知识库文档 -> 本地 HTML/PDF 提取器 v2
// 改进：识别 data-block-type=table，按单元格坐标重组成真表格；跳过表内叶子块
const fs = await import("node:fs/promises");
const path = await import("node:path");

const BASE = process.env.ROBOT_MANUALS_DIR ?? "robot-manuals";
const ABS_BASE = path.resolve(BASE).replace(/\\/g, "/");
const BUILD = BASE + "/_build";
const DOCS = JSON.parse(await fs.readFile(BUILD + "/feishu-jobs.json", "utf8"));

const task = await useTaskSpace("robot manuals");
const page = task.page("p2");
const SEL = ".bear-web-x-container";

const collect = () => {
  const el = document.querySelector(".bear-web-x-container");
  if (!el) return { items: [] };
  const items = [];
  const nodes = Array.from(el.querySelectorAll("[data-block-id]"));
  const tableIds = new Set();
  nodes.forEach((n) => {
    if (n.dataset.blockType === "table") tableIds.add(n.dataset.blockId);
  });

  const tableHtml = (t) => {
    const cells = Array.from(t.querySelectorAll('[data-block-type="table_cell"]'));
    const rows = [];
    for (const c of cells) {
      const r = c.getBoundingClientRect();
      if (r.width < 2 || r.height < 2) continue;
      const txt = (c.innerText || "").replace(/\u200b/g, "").replace(/\n+/g, " ").trim();
      const top = Math.round(r.top);
      let row = rows.find((x) => Math.abs(x.top - top) <= 4);
      if (!row) { row = { top: top, cells: [] }; rows.push(row); }
      row.cells.push({ left: Math.round(r.left), txt: txt });
    }
    rows.sort((a, b) => a.top - b.top);
    if (!rows.length) return null;
    const body = rows.map((row) => {
      row.cells.sort((a, b) => a.left - b.left);
      return "<tr>" + row.cells.map((c) => "<td>" + c.txt.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;") + "</td>").join("") + "</tr>";
    }).join("");
    return "<table>" + body + "</table>";
  };

  for (const n of nodes) {
    const t = n.dataset.blockType;
    const id = n.dataset.blockId;
    // 跳过表格内部的单元格/文本块（由表格整体输出）
    const owner = n.parentElement ? n.parentElement.closest('[data-block-type="table"]') : null;
    if (owner && t !== "table") continue;
    if (t === "table") {
      const html = tableHtml(n);
      if (html) items.push({ id: "tbl" + id, kind: "table", html: html });
      continue;
    }
    if (n.querySelector("[data-block-id]")) continue; // 其它容器块
    const text = (n.innerText || "").replace(/\u200b/g, "").trim();
    if (!text) continue;
    items.push({ id: id, kind: "leaf", type: t || "", cls: (n.className || "").toString(), text: text });
  }
  return { items: items, top: el.scrollTop, sh: el.scrollHeight, ch: el.clientHeight };
};

const one = async (job) => {
  await page.goto(job.url);
  await page.waitForSelector(SEL, { timeout: 30000 });
  await page.waitForTimeout(1200);

  const order = [];
  const map = new Map();
  let top = 0;
  let emptyStreak = 0;
  let stuck = 0;
  let prevTop = -1;

  for (let i = 0; i < 500; i++) {
    const r = await page.evaluate(collect);
    if (!r.items.length) {
      emptyStreak++;
    } else {
      emptyStreak = 0;
      const ids = r.items.map((x) => x.id);
      let k = 0;
      const maxK = Math.min(200, ids.length, order.length);
      for (let j = maxK; j >= 1; j--) {
        let ok = true;
        for (let m = 0; m < j; m++) {
          if (order[order.length - j + m] !== ids[m]) { ok = false; break; }
        }
        if (ok) { k = j; break; }
      }
      if (k === 0 && order.length && ids.indexOf(order[order.length - 1]) >= 0) {
        k = ids.indexOf(order[order.length - 1]) + 1;
      }
      for (let m = k; m < r.items.length; m++) {
        const it = r.items[m];
        if (!map.has(it.id)) order.push(it.id);
        const prev = map.get(it.id);
        if (!prev) map.set(it.id, it);
        else if (it.kind === "table" && it.html.length > (prev.html || "").length) map.set(it.id, it);
      }
    }
    const maxTop = r.sh - r.ch;
    if (r.top >= maxTop - 5) break;
    let next = Math.min(maxTop, r.top + Math.floor(r.ch * 0.75));
    if (Math.abs(r.top - prevTop) < 10) { stuck++; next = Math.min(maxTop, r.top + r.ch); } else { stuck = 0; }
    if (stuck > 8) break;
    prevTop = r.top;
    top = next;
    await page.evaluate((args) => { document.querySelector(args.sel).scrollTop = args.t; }, { sel: SEL, t: top });
    await page.waitForTimeout(r.items.length ? 320 : 550);
  }

  const esc = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
  const parts = [];
  let tables = 0;
  for (const id of order) {
    const it = map.get(id);
    if (!it) continue;
    if (it.kind === "table") { parts.push('<div class="tblwrap">' + it.html + "</div>"); tables++; continue; }
    const ty = it.type || "";
    if (ty === "heading1") { parts.push("<h1>" + esc(it.text) + "</h1>"); continue; }
    if (ty === "heading2") { parts.push("<h2>" + esc(it.text) + "</h2>"); continue; }
    if (ty === "heading3") { parts.push("<h3>" + esc(it.text) + "</h3>"); continue; }
    if (ty === "heading4" || ty === "heading5") { parts.push("<h4>" + esc(it.text) + "</h4>"); continue; }
    if (ty === "code") { parts.push("<pre><code>" + esc(it.text) + "</code></pre>"); continue; }
    if (ty === "quote" || ty === "quote_container") { parts.push("<blockquote>" + esc(it.text) + "</blockquote>"); continue; }
    if (ty === "ordered") { parts.push('<p class="li-ol">' + esc(it.text) + "</p>"); continue; }
    if (ty === "bullet") { parts.push('<p class="li-ul">' + esc(it.text) + "</p>"); continue; }
    parts.push("<p>" + esc(it.text) + "</p>");
  }

  const body = parts.join("\n");
  const html = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
body{font-family:"Microsoft YaHei","PingFang SC",sans-serif;font-size:14px;line-height:1.7;color:#111;max-width:900px;margin:0 auto;padding:20px}
h1{font-size:20px;border-bottom:2px solid #333;padding-bottom:6px;margin:26px 0 10px}
h2{font-size:17px;margin:20px 0 8px}h3{font-size:15px;margin:16px 0 6px}h4{font-size:14px}
table{border-collapse:collapse;width:100%;margin:10px 0;font-size:12px}
td{border:1px solid #999;padding:4px 6px;vertical-align:top}
pre{background:#f6f6f6;padding:8px;font-size:11.5px;white-space:pre-wrap;overflow:auto}
blockquote{border-left:3px solid #ccc;margin:8px 0;padding-left:10px;color:#444}
p{margin:5px 0}.li-ol,.li-ul{margin:3px 0 3px 14px}
.cover{text-align:center;padding-top:320px;page-break-after:always}
.tblwrap{page-break-inside:avoid}
</style></head><body>
<div class="cover"><div style="font-size:28px;font-weight:700">${esc(job.name)}</div>
<div style="margin-top:12px;color:#666;font-size:13px">智元 AGIBOT 官方公开知识库 · 抓取于 2026-12-11</div>
<div style="margin-top:6px;color:#999;font-size:11px">${esc(job.url)}</div></div>
${body}</body></html>`;

  const hp = BUILD + "/" + job.out + ".html";
  await fs.writeFile(hp, html, "utf8");
  const rel = path.relative(path.resolve(BASE), path.resolve(hp)).replace(/\\/g, "/");
  try { await page.goto("file:///" + ABS_BASE.replace(/^\/+/, "") + "/" + rel); } catch (e) {}
  await page.waitForTimeout(1500);

  const { data } = await page.cdp("Page.printToPDF", {
    printBackground: true, paperWidth: 8.27, paperHeight: 11.69,
    marginTop: 0.6, marginBottom: 0.6, marginLeft: 0.6, marginRight: 0.6,
    displayHeaderFooter: true,
    headerTemplate: '<div style="font-size:8px;width:100%;text-align:center;color:#999">' + job.header + "</div>",
    footerTemplate: '<div style="font-size:8px;width:100%;text-align:center;color:#666"><span class="pageNumber"></span> / <span class="totalPages"></span></div>',
  }, { timeout: 300000 });
  const buf = Buffer.from(data, "base64");
  await fs.mkdir(BASE + "/" + job.dir, { recursive: true });
  await fs.writeFile(BASE + "/" + job.dir + "/" + job.out + ".pdf", buf);
  const chars = parts.join("").replace(/<[^>]+>/g, "").length;
  console.log("OK", job.out, (buf.length / 1024 / 1024).toFixed(1) + "MB", "blocks=" + order.length, "tables=" + tables, "chars=" + chars);
  return { out: job.out, blocks: order.length, tables: tables, chars: chars };
};

const results = [];
for (const job of DOCS) {
  try { results.push(await one(job)); } catch (e) { console.log("FAIL", job.out, e.message.slice(0, 90)); }
}
console.log(JSON.stringify(results, null, 1));
