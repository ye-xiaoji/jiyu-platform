import { cp, mkdir, rm } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const appRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const source = path.join(appRoot, "node_modules", "vditor", "dist");
const destination = path.join(appRoot, "public", "vditor", "dist");
const runtimeAssets = [
  "index.css",
  "js/lute",
  "js/icons",
  "js/i18n",
  "css/content-theme",
  "images/emoji",
];

try {
  await mkdir(path.dirname(destination), { recursive: true });
  await rm(destination, { recursive: true, force: true });
  for (const asset of runtimeAssets) {
    const assetSource = path.join(source, asset);
    const assetDestination = path.join(destination, asset);
    await mkdir(path.dirname(assetDestination), { recursive: true });
    await cp(assetSource, assetDestination, { recursive: true });
  }
  console.log(`Copied Vditor runtime assets to ${path.relative(appRoot, destination)}`);
} catch (error) {
  console.error("Failed to copy Vditor runtime assets.", error);
  process.exitCode = 1;
}
