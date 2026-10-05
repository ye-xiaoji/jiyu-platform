import DOMPurify from "dompurify";
import MarkdownIt from "markdown-it";
import { safeMediaUrl } from "./media";

// Markdown 先关闭原生 HTML，再经 DOMPurify 二次消毒，双层防线避免 XSS；breaks 保留历史纯文本换行。
const renderer = new MarkdownIt({ html: false, linkify: true, breaks: true });
const defaultImage = renderer.renderer.rules.image;

renderer.renderer.rules.image = (tokens, index, options, env, self) => {
  const token = tokens[index];
  const source = token.attrGet("src");
  const safeSource = safeMediaUrl(
    typeof source === "string" ? source : source == null ? null : String(source),
  );
  if (!safeSource) return "";
  token.attrSet("src", safeSource);
  return defaultImage
    ? defaultImage(tokens, index, options, env, self)
    : self.renderToken(tokens, index, options);
};

export function renderMarkdown(source: string) {
  return DOMPurify.sanitize(renderer.render(source || "")).replaceAll(
    "<img ",
    '<img loading="lazy" ',
  );
}
