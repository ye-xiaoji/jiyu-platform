import { openPage, parseArg, waitForPage } from "./cdp.mjs";

const url = parseArg("url", "http://localhost:5173/");
const runs = Number.parseInt(parseArg("runs", "3"), 10);
const page = await openPage(url, Number.parseInt(parseArg("port", "9229")));
const results = [];
try {
  await page.cdp.command("Page.addScriptToEvaluateOnNewDocument", {
    source: `
    window.__jiyuLcp = 0;
    window.__jiyuCls = 0;
    if (PerformanceObserver.supportedEntryTypes.includes('largest-contentful-paint')) {
      new PerformanceObserver((list) => { window.__jiyuLcp = list.getEntries().at(-1)?.startTime ?? window.__jiyuLcp; }).observe({ type: 'largest-contentful-paint', buffered: true });
    }
    if (PerformanceObserver.supportedEntryTypes.includes('layout-shift')) {
      new PerformanceObserver((list) => { for (const entry of list.getEntries()) if (!entry.hadRecentInput) window.__jiyuCls += entry.value; }).observe({ type: 'layout-shift', buffered: true });
    }
  `,
  });
  for (let index = 0; index < runs; index += 1) {
    await page.cdp.command("Page.reload", { ignoreCache: true });
    await waitForPage(page.cdp);
    await new Promise((resolve) => setTimeout(resolve, 1000));
    results.push(
      await page.cdp.evaluate(`(() => {
      const paints = performance.getEntriesByType('paint');
      const navigation = performance.getEntriesByType('navigation')[0];
      return {
        fcpMs: paints.find((entry) => entry.name === 'first-contentful-paint')?.startTime ?? null,
        lcpMs: window.__jiyuLcp || null,
        cls: window.__jiyuCls,
        requestCount: performance.getEntriesByType('resource').length,
        domContentLoadedMs: navigation?.domContentLoadedEventEnd ?? null,
        loadEventMs: navigation?.loadEventEnd ?? null,
      };
    })()`),
    );
  }
} finally {
  page.close();
}

const median = (key) => {
  const values = results
    .map((result) => result[key])
    .filter((value) => typeof value === "number")
    .sort((a, b) => a - b);
  return values.length ? values[Math.floor(values.length / 2)] : null;
};
console.log(
  JSON.stringify(
    {
      url,
      runs: results,
      median: {
        fcpMs: median("fcpMs"),
        lcpMs: median("lcpMs"),
        cls: median("cls"),
        requestCount: median("requestCount"),
      },
    },
    null,
    2,
  ),
);
