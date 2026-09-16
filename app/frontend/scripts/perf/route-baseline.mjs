import { readFileSync } from "node:fs";
import { join } from "node:path";

const root = process.cwd();
const apps = ["web", "admin"];
const reports = apps.map((app) => {
  const path = join(root, "apps", app, "src", "router", "index.ts");
  const source = readFileSync(path, "utf8");
  const totalRoutes = [...source.matchAll(/path:\s*["'`]/g)].length - 1;
  const lazyRoutes = [...source.matchAll(/component:\s*\(\)\s*=>\s*import\(/g)].length;
  return { app, totalRoutes, lazyRoutes, staticComponentRoutes: totalRoutes - lazyRoutes };
});
console.log(JSON.stringify({ generatedAt: new Date().toISOString(), apps: reports }, null, 2));
