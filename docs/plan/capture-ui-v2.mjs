import { createHash } from 'node:crypto';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { openPage } from '../../app/frontend/scripts/perf/cdp.mjs';

const base = process.env.CAPTURE_BASE ?? 'http://localhost:5177';
const outputDir = 'docs/plan/assets/ui-v2';
const routes = [
  ['/login', 'login', '.auth-page'],
  ['/password-reset', 'password-reset', '.reset-panel'],
  ['/', 'home', '.home-page'],
  ['/mall', 'mall', '.catalog-grid'],
  ['/products/1', 'product-detail', '.product-page'],
  ['/cart', 'cart', '.cart-layout'],
  ['/checkout', 'checkout', '.checkout-layout'],
  ['/orders', 'orders', '.order-list'],
  ['/orders/1', 'order-detail', '.order-detail-layout'],
  ['/me', 'me', '.me-layout'],
  ['/community', 'community', '.community-list'],
  ['/community/publish', 'community-publish', '.publish-layout'],
  ['/posts/1', 'post-detail', '.detail-content'],
  ['/posts/1/edit', 'post-edit', '.publish-layout'],
  ['/forum', 'forum', '.article-list'],
  ['/ai', 'ai', '.ai-page'],
  ['/forum/publish', 'article-publish', '.article-editor-layout'],
  ['/articles/1', 'article-detail', '.article-body'],
  ['/articles/1/edit', 'article-edit', '.article-editor-layout'],
  ['/admin/login', 'admin-login', '.auth-page'],
  ['/admin/change-password', 'admin-change-password', '.security-panel'],
  ['/admin/', 'admin-home', '.admin-home-grid'],
  ['/admin/orders', 'admin-orders', '.admin-layout'],
  ['/admin/orders/1', 'admin-order-detail', '.admin-detail-grid'],
  ['/admin/content', 'admin-content', '.content-table'],
  ['/admin/products', 'admin-products', '.admin-page'],
  ['/admin/products/1', 'admin-product-edit', '.product-edit-grid'],
  ['/admin/purchase-intents', 'admin-purchase-intents', '.admin-layout'],
  ['/admin/users', 'admin-users', '.admin-layout'],
  ['/admin/ai', 'admin-ai', '.ai-chart-panel'],
  ['/admin/media', 'admin-media', '.media-admin-list'],
];

const manifest = JSON.parse(readFileSync('prototypes/v2-1/src/assets/placeholders/manifest.json', 'utf8'));
mkdirSync(outputDir, { recursive: true });

const browser = await openPage(`${base}/`, 9242);
const results = [];

try {
  await browser.cdp.command('Emulation.setDeviceMetricsOverride', {
    width: 1440,
    height: 900,
    deviceScaleFactor: 1,
    mobile: false,
  });

  for (const [path, name, marker] of routes) {
    await browser.cdp.command('Page.navigate', { url: `${base}${path}?slots=1` });
    const deadline = Date.now() + 12000;
    let state = null;
    let stableSamples = 0;
    let previousTextLength = -1;

    while (Date.now() < deadline) {
      state = await browser.cdp.evaluate(`(() => {
        const page = document.querySelector('.prototype-page, .auth-page, .brand-page, .home-page, .product-page, .admin-layout, .admin-page, .ai-page');
        // 只取该路由专属根节点，不含全局导航；同时纳入表单可见的 placeholder/value，避免表单页正文被低估。
        const controls = [...(page?.querySelectorAll('input, textarea, select, button, a') ?? [])].flatMap((node) => [node.value, node.getAttribute('placeholder'), node.getAttribute('aria-label'), node.getAttribute('id'), node.selectedOptions?.[0]?.textContent, node.textContent]);
        const content = ([page?.innerText ?? '', ...controls].filter(Boolean).join(' ')).replace(/\s+/g, ' ').trim();
        return {
          href: location.href,
          ready: document.readyState,
          marker: Boolean(document.querySelector(${JSON.stringify(marker)})),
          textLength: content.length,
          textSample: content,
          slots: [...document.querySelectorAll('.media-slot__badge')].map((node) => node.textContent?.trim() ?? ''),
          externalRequests: performance.getEntriesByType('resource').map((entry) => entry.name).filter((url) => {
            try { return new URL(url).origin !== location.origin; } catch { return false; }
          }),
        };
      })()`);

      if (state.textLength === previousTextLength) stableSamples += 1;
      else stableSamples = 0;
      previousTextLength = state.textLength;

      const routeReady = state.href.includes(`${base}${path}`) && state.ready === 'complete' && state.marker;
      if (routeReady && state.textLength >= 150 && stableSamples >= 2) break;
      await new Promise((resolve) => setTimeout(resolve, 100));
    }

    if (!state?.marker) throw new Error(`${path}: render marker not found (${marker})`);
    if (state.textLength < 150) throw new Error(`${path}: rendered content too short (${state.textLength})`);
    if (state.href !== `${base}${path}?slots=1`) throw new Error(`${path}: route mismatch (${state.href})`);

    const screenshot = await browser.cdp.command('Page.captureScreenshot', { format: 'png' });
    const bytes = Buffer.from(screenshot.data, 'base64');
    const md5 = createHash('md5').update(bytes).digest('hex').toUpperCase();
    writeFileSync(`${outputDir}/${name}.png`, bytes);
    const unknownSlots = state.slots.filter((slot) => !manifest.some((entry) => entry.slot === slot));
    const textHash = createHash('md5').update(state.textSample, 'utf8').digest('hex').toUpperCase();
    results.push({ path, screenshot: `${name}.png`, marker, textLength: state.textLength, textHash, slots: state.slots, unknownSlots, externalRequests: state.externalRequests, bytes: bytes.length, md5 });
  }
} finally {
  browser.close();
}

const duplicateHashes = Object.entries(Object.groupBy(results, (result) => result.md5)).filter(([, pages]) => pages.length > 1);
const duplicateTexts = Object.entries(Object.groupBy(results, (result) => result.textHash)).filter(([, pages]) => pages.length > 1);
const summary = {
  viewport: '1440x900',
  routeCount: results.length,
  externalRequestCount: results.reduce((count, result) => count + result.externalRequests.length, 0),
  unknownSlotCount: results.reduce((count, result) => count + result.unknownSlots.length, 0),
  minTextLength: Math.min(...results.map((result) => result.textLength)),
  emptyPages: results.filter((result) => result.textLength < 150).map((result) => result.path),
  duplicateHashes,
  duplicateTextLengths: duplicateTexts,
  routes: results,
};

if (summary.routeCount !== 31) throw new Error(`expected 31 routes, got ${summary.routeCount}`);
if (summary.externalRequestCount !== 0) throw new Error(`external requests: ${summary.externalRequestCount}`);
if (summary.unknownSlotCount !== 0) throw new Error(`unknown slots: ${summary.unknownSlotCount}`);
if (summary.emptyPages.length !== 0) throw new Error(`empty pages: ${summary.emptyPages.join(', ')}`);
if (duplicateHashes.length !== 0) throw new Error(`duplicate PNG hashes: ${JSON.stringify(duplicateHashes)}`);
if (duplicateTexts.length !== 0) throw new Error(`duplicate page text: ${JSON.stringify(duplicateTexts)}`);

writeFileSync(`${outputDir}/crawl.json`, JSON.stringify(summary, null, 2));
console.log(JSON.stringify({
  routeCount: summary.routeCount,
  externalRequestCount: summary.externalRequestCount,
  unknownSlotCount: summary.unknownSlotCount,
  minTextLength: summary.minTextLength,
  emptyPages: summary.emptyPages,
  duplicateHashCount: duplicateHashes.length,
  duplicateTextLengthCount: duplicateTexts.length,
  hashes: Object.fromEntries(results.map((result) => [result.path, result.md5])),
}, null, 2));
