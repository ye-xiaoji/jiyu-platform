import { gzip as gzipBuffer } from "node:zlib";
import { promisify } from "node:util";
import { existsSync, readFileSync, readdirSync, statSync } from "node:fs";
import { join, relative } from "node:path";

const gzip = promisify(gzipBuffer);
const root = process.cwd();

function files(dir) {
  if (!existsSync(dir)) return [];
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const path = join(dir, entry.name);
    return entry.isDirectory() ? files(path) : [path];
  });
}

async function appReport(app) {
  const dist = join(root, "apps", app, "dist");
  const entries = files(dist);
  const rows = [];
  for (const path of entries) {
    const bytes = statSync(path).size;
    const compressed = await gzip(readFileSync(path), { level: 9 });
    rows.push({
      file: relative(dist, path).replaceAll("\\", "/"),
      bytes,
      gzipBytes: compressed.length,
    });
  }
  rows.sort((a, b) => b.bytes - a.bytes);
  const indexPath = join(dist, "index.html");
  const indexHtml = existsSync(indexPath) ? readFileSync(indexPath, "utf8") : "";
  const referenced = [...indexHtml.matchAll(/(?:src|href)="([^"]+)"/g)].map((match) =>
    match[1].replace(/^\//, ""),
  );
  const assets = rows.filter((row) => referenced.includes(row.file));
  return {
    app,
    fileCount: rows.length,
    totalBytes: rows.reduce((sum, row) => sum + row.bytes, 0),
    totalGzipBytes: rows.reduce((sum, row) => sum + row.gzipBytes, 0),
    indexReferencedFiles: referenced,
    indexReferencedBytes: assets.reduce((sum, row) => sum + row.bytes, 0),
    largest: rows.slice(0, 10),
  };
}

console.log(
  JSON.stringify(
    {
      generatedAt: new Date().toISOString(),
      apps: await Promise.all([appReport("web"), appReport("admin")]),
    },
    null,
    2,
  ),
);
