import rehypeShiki from "@shikijs/rehype";
import rehypeStringify from "rehype-stringify";
import remarkGfm from "remark-gfm";
import remarkParse from "remark-parse";
import remarkRehype from "remark-rehype";
import { unified } from "unified";
import { visit } from "unist-util-visit";

import type { Element, ElementContent, Root } from "hast";
import type { Root as MdastRoot } from "mdast";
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
    .use(escapeRawHtml)
    // 没有 rehype-raw：原始 HTML 已在 mdast 中转成文本，不会直接注入微信正文。
    .use(remarkRehype)
    .use(rehypeShiki, {
      theme: "one-dark-pro",
      transformers: [macWindow],
    })
    .use(rehypeWechatTheme, options)
    .use(rehypeStringify);

  // 代码行里的不换行空格最终写成实体，避免编辑器折叠连续空格。
  return String(await pipeline.process(markdown)).replaceAll("\u00a0", "&nbsp;");
};

/** mdast 的 raw/html 节点提前转为文本；到 rehype 再丢就来不及保留内容了。 */
const escapeRawHtml = () => (tree: MdastRoot): void => {
  visit(tree, "html", (node, index, parent) => {
    if (index !== undefined && parent) parent.children[index] = { type: "text", value: node.value };
  });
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
      children: [{ type: "text" as const, value: "●" }],
    }));
    const bar = {
      type: "element" as const,
      tagName: "section",
      properties: { style: frame.bar },
      children: dots,
    };
    // 保留 shiki 写的底色和默认文字色（one-dark-pro 的 #282c34 / #abb2bf），
    // 再往后拼自己的内边距和横滚。整体重建 properties 是为了顺手清掉
    // shiki 的 class / tabindex —— 它们用小写属性名（不是 className / tabIndex）。
    node.properties = { style: `${node.properties?.style ?? ""};${frame.pre}` };
    return {
      type: "element",
      tagName: "section",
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
  h1: "h1",
  h4: "h4",
  h5: "h5",
  h6: "h6",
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
  em: "em",
  del: "del",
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
    if ((node.tagName === "th" || node.tagName === "td") && typeof node.properties.align === "string") {
      node.properties.style = `${node.properties.style ?? ""}text-align:${node.properties.align};`;
    }
  });

  adaptTextLeaves(tree);
  visit(tree, "element", (node: Element) => {
    stripUnsafeProperties(node);
    if (node.tagName === "li") wrapListItemContent(node);
    if (node.tagName === "pre") preserveCodeLines(node);
  });
  stripInterTagWhitespace(tree);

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

/** 块级样式留在容器，文字叶子只继承字体排版，避免 margin/padding 被重复计算。 */
const inlineStyle = (style: string): string => {
  const inline = style
    .split(";")
    .filter((rule) =>
      /^(font-|line-height|color(?:\s*:|$)|letter-spacing|text-align|text-decoration|white-space)/.test(rule),
    )
    .join(";");
  return inline ? `${inline};` : "";
};

/** 子元素已写相同声明时不重复拼接，嵌套列表尤其不能累积一串 font-size。 */
const mergeStyle = (parent: string, own: string): string => {
  if (!own) return parent;
  const inherited = parent.split(";").filter((rule) => {
    const property = rule.split(":", 1)[0];
    return property && !own.includes(`${property}:`);
  });
  return [...inherited, own].filter(Boolean).join(";");
};

/** 文字叶子显式携带父块的排版，避免后台补 span 时只继承到默认字号。 */
const adaptTextLeaves = (node: Element | Root, inherited = ""): void => {
  if (node.type === "element" && node.tagName === "pre") return;
  const ownStyle = node.type === "element" ? node.properties.style : undefined;
  const style = typeof ownStyle === "string" ? inlineStyle(ownStyle) : "";
  const textStyle = mergeStyle(inherited, style);
  node.children = node.children.map((child) => {
    if (child.type === "text") {
      if (!child.value.trim()) return child;
      return leaf(child.value, textStyle);
    }
    if (child.type === "element") adaptTextLeaves(child, textStyle);
    return child;
  });
};

const leaf = (value: string, style: string): Element => ({
  type: "element",
  tagName: "span",
  properties: { leaf: "", style },
  children: [{ type: "text", value }],
});

/** 只保留渲染所需属性和编辑器叶子标记，避免原始输入带来脚本入口。 */
const stripUnsafeProperties = (node: Element): void => {
  const allowed = node.tagName === "span"
    ? ["style", "leaf"]
    : ["style", ...(node.tagName === "img" ? ["src", "alt"] : node.tagName === "a" ? ["href", "title"] : [])];
  for (const name of Object.keys(node.properties)) {
    if (!allowed.includes(name)) delete node.properties[name];
  }
  if (node.tagName === "a" && typeof node.properties.href === "string" &&
      !/^(https?:|mailto:|#)/i.test(node.properties.href)) {
    delete node.properties.href;
  }
  if (node.tagName === "img" && typeof node.properties.src === "string" &&
      !/^(https?:|data:image\/|[^\s:]+(?:\/|$))/i.test(node.properties.src)) {
    delete node.properties.src;
  }
};

/** 列表项的直接内容先分组，再包叶子；嵌套列表不能被并进文字段落。 */
const wrapListItemContent = (node: Element): void => {
  const groups: ElementContent[][] = [];
  for (const child of node.children) {
    if (child.type === "element" && ["ul", "ol"].includes(child.tagName)) {
      groups.push([child]);
    } else if (child.type !== "text" || child.value.trim()) {
      const last = groups.at(-1);
      if (last?.[0]?.type === "element" && ["ul", "ol"].includes(last[0].tagName)) groups.push([child]);
      else (last ?? groups[groups.push([]) - 1]!).push(child);
    }
  }
  node.children = groups.flatMap((group) => {
    const first = group[0];
    if (first?.type === "element" && ["p", "ul", "ol"].includes(first.tagName)) return group;
    return [{
      type: "element" as const,
      tagName: "span",
      properties: {},
      children: group,
    }];
  });
};

/** 每行用 code 包裹 leaf；空格用不换行空格，空行保留占位。 */
const preserveCodeLines = (pre: Element): void => {
  const code = pre.children.find((child): child is Element => child.type === "element" && child.tagName === "code");
  if (!code) return;
  // 行间不再输出换行文本：微信会删掉 pre 的 white-space:pre，
  // 那时换行会变成匿名行盒子，让每个 code 之间多出一整行高度。
  pre.children = code.children.flatMap((child) => {
    if (child.type !== "element" || child.tagName !== "span") return [];
    child.properties = { leaf: "" };
    visit(child, "text", (text) => {
      text.value = text.value.replaceAll(" ", "\u00a0");
    });
    if (!textOf(child)) child.children = [{ type: "text", value: "\u00a0" }];
    return [{ type: "element" as const, tagName: "code", properties: { style: "display:block;" }, children: [child] }];
  });
};

/** 标签间换行只是序列化噪音，pre 内的源码换行则必须原样保留。 */
const stripInterTagWhitespace = (node: Element | Root): void => {
  if (node.type === "element" && node.tagName === "pre") return;
  node.children = node.children.filter((child) => child.type !== "text" || child.value.trim());
  for (const child of node.children) {
    if (child.type === "element") stripInterTagWhitespace(child);
  }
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