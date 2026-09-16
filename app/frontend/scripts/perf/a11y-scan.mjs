import { openPage, parseArg, waitForPage } from "./cdp.mjs";

const url = parseArg("url", "http://localhost:5173/");
const page = await openPage(url, Number.parseInt(parseArg("port", "9230")));
try {
  await waitForPage(page.cdp);
  await new Promise((resolve) => setTimeout(resolve, 500));
  const result = await page.cdp.evaluate(`(() => {
    const interactive = [...document.querySelectorAll('button, a, input, select, textarea, [tabindex]')];
    const missingName = interactive.filter((el) => !el.getAttribute('aria-label') && !el.textContent?.trim() && !el.getAttribute('title')).length;
    const hiddenFocus = interactive.filter((el) => el.getAttribute('tabindex') === '-1').length;
    const focus = document.createElement('button');
    focus.textContent = 'focus probe';
    focus.style.position = 'fixed';
    focus.style.left = '-10000px';
    document.body.append(focus);
    focus.focus();
    const outline = getComputedStyle(focus).outlineStyle;
    focus.remove();
    const motion = getComputedStyle(document.documentElement).getPropertyValue('prefers-reduced-motion');
    return {
      title: document.title,
      interactiveCount: interactive.length,
      missingAccessibleName: missingName,
      tabindexMinusOneCount: hiddenFocus,
      focusProbeOutline: outline,
      hasReducedMotionMediaRule: [...document.styleSheets].some((sheet) => { try { return [...sheet.cssRules].some((rule) => rule.conditionText?.includes('prefers-reduced-motion')); } catch { return false; } }),
      bodyTextLength: document.body.innerText.length,
    };
  })()`);
  console.log(JSON.stringify({ url, result }, null, 2));
} finally {
  page.close();
}
