import { mkdirSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import { openPage, waitForPage } from "./cdp.mjs";

const cases = [
  ["web-home", "http://localhost:5175/"],
  ["web-community", "http://localhost:5175/community"],
  ["web-mall", "http://localhost:5175/mall"],
  ["admin-login", "http://localhost:5176/"],
];
const outputDir = resolve(process.cwd(), "../../docs/plan/assets/ui-baseline");
mkdirSync(outputDir, { recursive: true });
for (let index = 0; index < cases.length; index += 1) {
  const [name, url] = cases[index];
  const page = await openPage(url, 9240 + index);
  try {
    await waitForPage(page.cdp);
    await new Promise((resolveDelay) => setTimeout(resolveDelay, 1500));
    const screenshot = await page.cdp.command("Page.captureScreenshot", {
      format: "png",
      captureBeyondViewport: false,
    });
    writeFileSync(resolve(outputDir, `${name}.png`), Buffer.from(screenshot.data, "base64"));
  } finally {
    page.close();
  }
}
console.log(`saved ${cases.length} screenshots to ${outputDir}`);
