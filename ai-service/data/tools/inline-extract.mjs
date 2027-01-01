// 智元中文站「站内全文渲染」手册页 -> PDF
const fs = await import("node:fs/promises");
const path = await import("node:path");

const BASE = process.env.ROBOT_MANUALS_DIR ?? "robot-manuals";
const ABS_BASE = path.resolve(BASE).replace(/\\/g, "/");
const BUILD = BASE + "/_build";
const JOBS = JSON.parse(await fs.readFile(BUILD + "/inline-jobs.json", "utf8"));

const task = await useTaskSpace("robot manuals");
const page = task.page("p1");

const esc = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

for (const job of JOBS) {
  await page.goto(job.url);
  await page.waitForTimeout(1800);
  const info = await page.evaluate(() => {
    const body = document.querySelector(".doc-center__body");
    const crumb = document.querySelector(".doc-center__crumb");
    const head = document.querySelector(".doc-center__head");
    return {
      title: document.title,
      len: body ? body.innerText.length : 0,
      html: body ? body.innerHTML : "",
      headHtml: head ? head.innerHTML : "",
      crumb: crumb ? crumb.innerText.replace(/\s+/g, " ").slice(0, 120) : "",
      links: Array.from(document.querySelectorAll("a")).filter(a => /agirobot\.feishu\.cn\/wiki|\.pdf/i.test(a.href)).map(a => a.href),
    };
  });
  if (info.len < 3000) {
    console.log("SKIP", job.out, "inline chars=" + info.len, "| links:", JSON.stringify(info.links.slice(0, 3)));
    continue;
  }
  // 图片改绝对地址，去掉懒加载属性
  const bodyHtml = info.html
    .replace(/<script[\s\S]*?<\/script>/gi, "")
    .replace(/<style[\s\S]*?<\/style>/gi, "")
    .replace(/data-src="/gi, 'src="')
    .replace(/src="\/(?!\/)/gi, 'src="https://www.agibot.com.cn/');

  const html = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
body{font-family:"Microsoft YaHei","PingFang SC",sans-serif;font-size:14px;line-height:1.7;color:#111;max-width:900px;margin:0 auto;padding:20px}
h1{font-size:20px;border-bottom:2px solid #333;padding-bottom:6px;margin:24px 0 10px}
h2{font-size:17px;margin:18px 0 8px}h3{font-size:15px;margin:14px 0 6px}h4{font-size:14px}
table{border-collapse:collapse;width:100%;margin:10px 0;font-size:12px}
td,th{border:1px solid #999;padding:4px 6px;vertical-align:top}
pre{background:#f6f6f6;padding:8px;font-size:11.5px;white-space:pre-wrap;overflow:auto}
blockquote{border-left:3px solid #ccc;margin:8px 0;padding-left:10px;color:#444}
p{margin:5px 0}img{max-width:100%;height:auto}
.cover{text-align:center;padding-top:320px;page-break-after:always}
</style></head><body>
<div class="cover"><div style="font-size:28px;font-weight:700">${esc(job.name)}</div>
<div style="margin-top:12px;color:#666;font-size:13px">智元 AGIBOT 官方文档中心 · 抓取于 2026-12-11</div>
<div style="margin-top:6px;color:#999;font-size:11px">${esc(job.url)}</div></div>
<div class="body">${bodyHtml}</div></body></html>`;

  const hp = BUILD + "/" + job.out + ".html";
  await fs.writeFile(hp, html, "utf8");
  const rel = path.relative(path.resolve(BASE), path.resolve(hp)).replace(/\\/g, "/");
  try { await page.goto("file:///" + ABS_BASE.replace(/^\/+/, "") + "/" + rel); } catch (e) {}
  await page.waitForTimeout(2000);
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
  console.log("OK", job.out, (buf.length / 1024 / 1024).toFixed(1) + "MB", "chars=" + info.len, "|", info.crumb);
}
