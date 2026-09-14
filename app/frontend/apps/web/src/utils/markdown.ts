import DOMPurify from "dompurify";
import MarkdownIt from "markdown-it";

// Markdown 先关闭原生 HTML，再经 DOMPurify 二次消毒，双层防线避免 XSS；breaks 保留历史纯文本换行。
const renderer = new MarkdownIt({ html: false, linkify: true, breaks: true });

export function renderMarkdown(source: string) {
  return DOMPurify.sanitize(renderer.render(source || "")).replaceAll("<img ", '<img loading="lazy" ');
}
