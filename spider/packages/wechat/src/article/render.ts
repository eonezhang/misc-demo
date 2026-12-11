import rehypeShiki from "@shikijs/rehype";
import rehypeStringify from "rehype-stringify";
import remarkGfm from "remark-gfm";
import remarkParse from "remark-parse";
import remarkRehype from "remark-rehype";
import { unified } from "unified";
import { visit } from "unist-util-visit";

import type { Element, Root } from "hast";
import type { ShikiTransformer } from "shiki";
import { ErrorKind, WechatError } from "@/errors";
import { frame, theme } from "@/article/theme";

export interface WechatArticleOptions {
  /**
   * 正文标题。与正文第一个 h1 相同时把它删掉，避免和 Draft.title 重复；
   * 不传就原样保留 markdown 自己的标题。
   */
  title?: string;
  /** 把 markdown 里的图片地址换成微信能显示的地址（通常是图床上传后的 URL）。 */
  resolveImage?: (src: string) => Promise<string>;
}

/**
 * Markdown -> 微信正文 HTML。
 *
 * 微信只认内联 style：`<style>` 标签会被删掉，`class` 留得住但没有样式表可查。
 * 所以这里的主题不是一份 CSS，而是把样式逐个缝到标签上的插件；
 * 代码高亮用 shiki，它输出的 token 颜色本来就是内联 style，正好兼容。
 */
export const markdownToWechatHtml = async (
  markdown: string,
  options: WechatArticleOptions = {},
): Promise<string> => {
  const pipeline = unified()
    .use(remarkParse)
    .use(remarkGfm)
    // allowDangerousHtml 让行内 html 活下来，微信正文里本来就允许少数标签
    .use(remarkRehype)
    .use(rehypeShiki, {
      theme: "one-dark-pro",
      transformers: [macWindow],
    })
    .use(rehypeWechatTheme, options)
    .use(rehypeStringify);

  return String(await pipeline.process(markdown));
};

/**
 * 把每个 `<pre>` 包进 macOS 窗口：标题栏放三个圆点，下面是代码。
 *
 * 写成 shiki transformer 而不是普通 rehype 插件，是因为只有这里能直接读到
 * 代码块的语言（`this.options.lang`），不必先用 data-* 属性把语言名搬一遍。
 */
const macWindow: ShikiTransformer = {
  pre(node) {
    const dots = frame.dots.map((color) => ({
      type: "element" as const,
      tagName: "span",
      properties: { style: frame.dot(color) },
      children: [],
    }));
    const bar = {
      type: "element" as const,
      tagName: "div",
      properties: { style: frame.bar },
      children: dots,
    };
    // 保留 shiki 写的底色和默认文字色（one-dark-pro 的 #282c34 / #abb2bf），
    // 再往后拼自己的内边距和横滚。整体重建 properties 是为了顺手清掉
    // shiki 的 class / tabindex —— 它们用小写属性名（不是 className / tabIndex）。
    node.properties = { style: `${node.properties?.style ?? ""};${frame.pre}` };
    return {
      type: "element",
      tagName: "div",
      properties: { style: frame.wrap },
      children: [bar, { ...node }],
    };
  },
};

/** 取正文第一个 h1 的文字当标题，没有就是空串。供调用方给 Draft.title 用。 */
export const markdownTitle = (markdown: string): string => {
  const match = /^#\s+(.+)$/m.exec(markdown);
  return match?.[1]?.trim() ?? "";
};

/** 支持的标签 → 主题键。没列出的标签不动。 */
const STYLED: Record<string, keyof typeof theme> = {
  h2: "h2",
  h3: "h3",
  p: "p",
  blockquote: "blockquote",
  ul: "ul",
  ol: "ol",
  li: "li",
  table: "table",
  th: "th",
  td: "td",
  a: "a",
  strong: "strong",
  img: "img",
};

/**
 * 缝主题样式，顺带清掉 shiki 留下的 class 和 tabindex。
 *
 * shiki 用的是小写属性名 `class` / `tabindex`，不是 hast 标准的
 * `className` / `tabIndex` —— 按后者删不掉，这两个属性会一路进微信正文。
 */
const rehypeWechatTheme = (options: WechatArticleOptions) => async (tree: Root) => {
  // pre 里的节点不走主题：代码块已有自己的底色，再套正文样式会盖掉它
  const inPre = new Set<Element>();
  visit(tree, "element", (node) => {
    if (node.tagName !== "pre") return;
    visit(node, "element", (child) => {
      inPre.add(child);
    });
  });

  visit(tree, "element", (node: Element) => {
    if (node.tagName === "pre") return; // 已由 macWindow 处理
    if (inPre.has(node)) {
      // 代码块内部：保留 shiki 的颜色 style，只清掉无用的 class（含 span.line）
      delete node.properties.class;
      delete node.properties.tabindex;
      return;
    }

    if (node.tagName === "code") {
      node.properties.style = theme.codeInline; // 行内代码
      return;
    }
    const key = STYLED[node.tagName];
    if (key) node.properties.style = theme[key];
  });

  // 图片要换成微信能访问的地址。上传是异步的，所以这一步必须放在 transformer 里，
  // 不能等字符串化之后再拿正则去改。
  if (options.resolveImage) {
    const pairs: { node: Element; src: string }[] = [];
    visit(tree, "element", (node: Element) => {
      if (node.tagName !== "img") return;
      const src = node.properties.src;
      if (typeof src === "string") pairs.push({ node, src });
    });
    for (const { node, src } of pairs) {
      node.properties.src = await replaceImage(src, options.resolveImage);
    }
  }

  if (options.title) dropDuplicateTitle(tree, options.title);
};

/** 上传失败就整篇不发布：带半截图片链接的文章比不发更糟。 */
const replaceImage = async (src: string, resolve: (src: string) => Promise<string>): Promise<string> => {
  try {
    return await resolve(src);
  } catch (cause) {
    throw new WechatError(
      ErrorKind.CONTENT,
      `图片处理失败：${src}（${cause instanceof Error ? cause.message : String(cause)}）`,
    );
  }
};

/** 正文第一个 h1 与 Draft.title 相同时删掉，否则文章标题会出现两遍。 */
const dropDuplicateTitle = (tree: Root, title: string): void => {
  const first = tree.children.find((child) => child.type === "element" && child.tagName === "h1");
  if (!first || first.type !== "element") return;
  const text = textOf(first).trim();
  if (text === title.trim()) {
    tree.children.splice(tree.children.indexOf(first), 1);
  }
};

const textOf = (node: Element): string =>
  node.children.map((child) => (child.type === "text" ? child.value : child.type === "element" ? textOf(child) : "")).join("");