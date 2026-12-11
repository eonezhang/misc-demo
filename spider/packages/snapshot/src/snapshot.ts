import path from "node:path";
import { rewriteImageSources } from "@/assets";
import type { AssetFetcher, SnapshotTarget } from "@/save";
import { type SaveResult, saveSnapshot } from "@/save";
import type { PageSource } from "@/page-source";
import { htmlToMarkdown, titleOf } from "@/markdown";
import { SnapshotError, SnapshotErrorKind } from "@/errors";

export interface SnapshotOptions {
  url: string;
  /** 页面从哪来：浏览器（能带登录态）或直接 HTTP。 */
  source: PageSource;
  /** 图片从哪来。通常和 source 同源，也可以单独给一个纯 HTTP 的。 */
  assets: AssetFetcher;
  /** 写到哪里。不传时按标题生成文件名，目录必须给。 */
  target: Omit<SnapshotTarget, "fileName"> & { fileName?: string };
  /** 是否在 markdown 顶部加一级标题，默认加页面 title。 */
  heading?: boolean;
  /** 是否把改写后的 HTML 一并存盘，默认存。图片路径已换成本地，可直接用浏览器打开核对。 */
  saveHtml?: boolean;
}

export interface SnapshotResult extends SaveResult {
  /** 页面最终地址（跟随重定向后）。 */
  url: string;
  title: string;
}

/**
 * 完整流程：抓页面 -> 图片指向本地 -> 存 HTML -> HTML 转 Markdown -> 落盘。
 * 只做编排，每一步都能单独替换，不知道抓取和存储的实现细节。
 */
export const snapshotPage = async (options: SnapshotOptions): Promise<SnapshotResult> => {
  const page = await options.source.capture(options.url);
  // 优先用来源给的标题：extract 截取片段后 html 里已经没有 <title>
  const title = page.title || titleOf(page.html) || hostOf(page.url);

  const { html, assets } = rewriteImageSources(page.html, page.url, options.target.assetDir);

  let markdown: string;
  try {
    markdown = htmlToMarkdown(html, { title: options.heading === false ? undefined : title });
  } catch (cause) {
    throw new SnapshotError(SnapshotErrorKind.CONVERT, "HTML 转 Markdown 失败", page.url, { cause });
  }

  const saved = await saveSnapshot({
    target: {
      ...options.target,
      fileName: options.target.fileName ?? `${slugOf(title)}.md`,
    },
    // 存改写后的 HTML：图片已是本地路径，单独打开也能看到图
    html: options.saveHtml === false ? undefined : html,
    markdown,
    assets,
    fetcher: options.assets,
  });

  return { ...saved, url: page.url, title };
};

/** 标题转文件名：去掉路径分隔符和 Windows 不接受的字符，空标题兜底。 */
const slugOf = (title: string): string => {
  const cleaned = title
    .replace(/[\\/:*?"<>|]/g, " ")   // 文件系统保留字符
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, 80);                    // 大多数文件系统 255 字节上限，中文按 3 字节算
  return cleaned || "untitled";
};

const hostOf = (url: string): string => {
  try {
    return new URL(url).host;
  } catch {
    return path.basename(url) || "untitled";
  }
};