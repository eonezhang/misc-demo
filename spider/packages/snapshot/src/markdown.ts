import TurndownService from "turndown";

/** 永远不是正文的标签。nodeName 是大写。 */
const JUNK_TAGS = new Set(["SCRIPT", "STYLE", "NOSCRIPT", "SVG", "IFRAME", "TEMPLATE", "CANVAS"]);

export interface HtmlToMarkdownOptions {
  /** 结果顶部插入的一级标题；不传就不加。 */
  title?: string;
}

/**
 * HTML -> Markdown。只做格式翻译，图片地址在此刻已经是本地相对路径，
 * 所以不需要再关心下载。
 */
export const htmlToMarkdown = (html: string, options: HtmlToMarkdownOptions = {}): string => {
  const turndown = new TurndownService({
    headingStyle: "atx",       // # 标题比 ==== 下划线更通用
    hr: "---",
    bulletListMarker: "-",
    codeBlockStyle: "fenced",  // ``` 包裹，比四空格缩进更耐粘贴
    emDelimiter: "_",
  });

  // 浏览器抓来的整页里有大量内联脚本和样式，turndown 默认把它们当正文吐出来
  // （一篇文章能吐出几 MB 的 JS 源码）。这些标签永远不是正文，直接摘掉。
  // 用 nodeName 而不是标签数组：svg 不属于 HTMLElementTagNameMap。
  turndown.remove((node) => JUNK_TAGS.has(node.nodeName));

  // 空链接（只剩图标或纯锚点）在 markdown 里是噪音，直接丢掉
  turndown.addRule("stripEmptyLinks", {
    filter: (node) => node.nodeName === "A" && !node.textContent?.trim(),
    replacement: () => "",
  });

  // 公众号/富文本编辑器用 section 当段落或续行。turndown 把未知标签按块级处理，
  // 会把它前后的文字拆成两段 —— 列表项因此散架。正文里 section 一律当行内。
  turndown.addRule("inlineSection", {
    filter: ["section", "article"],
    replacement: (content) => content,
  });

  const body = turndown.turndown(bodyOf(html)).trim();
  if (!options.title) return body;
  // 正文首行已经是同一个标题（公众号正文自带 h1），不再重复插一遍
  if (leadingHeading(body) === options.title) return body;
  return `# ${options.title}\n\n${body}`;
};

/** 取正文开头的 `# xxx` 文字，没有就是空串。 */
const leadingHeading = (markdown: string): string => {
  const match = /^#\s+(.+)$/m.exec(markdown.trimStart());
  return match?.[1]?.trim() ?? "";
};

/**
 * 只取 body。整份 HTML 直接转换会把 head 里的 title / style / meta 也当成正文，
 * 标题于是出现两次。
 */
const bodyOf = (html: string): string => {
  const match = /<body\b[^>]*>([\s\S]*)<\/body>/i.exec(html);
  if (match) return match[1] ?? html;
  // 没有 body 标签（片段）：扣掉 head 部分
  return html.replace(/<head\b[^>]*>[\s\S]*?<\/head>/i, "");
};

/** 从 HTML 里取 `document.title` 等价物，供文件命名和 Markdown 标题使用。 */
export const titleOf = (html: string): string => {
  const match = /<title[^>]*>([\s\S]*?)<\/title>/i.exec(html);
  return decodeEntities(match?.[1] ?? "").replace(/\s+/g, " ").trim();
};

/** 只处理命名实体和数字实体，够覆盖标题里的常见转义。 */
const decodeEntities = (value: string): string =>
  value
    .replace(/&#(\d+);/g, (_, code: string) => String.fromCodePoint(Number(code)))
    .replace(/&#x([0-9a-f]+);/gi, (_, code: string) => String.fromCodePoint(parseInt(code, 16)))
    .replace(/&nbsp;/g, " ")
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'");