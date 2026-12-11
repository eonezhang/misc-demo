import { mkdir, writeFile } from "node:fs/promises";
import path from "node:path";
import { SnapshotError, SnapshotErrorKind } from "@/errors";
import type { AssetRef } from "@/assets";

/** 磁盘位置：一个 markdown 文件加一个图片目录。 */
export interface SnapshotTarget {
  /** 目录，markdown 和 assets/ 都写在这里。 */
  dir: string;
  /** markdown 文件名，例如 `article.md`。 */
  fileName: string;
  /** 图片子目录名，默认 `assets`，必须和 rewriteImageSources 用的保持一致。 */
  assetDir?: string;
}

export interface SaveResult {
  markdownPath: string;
  /** 原始 HTML 的落盘位置；没传 html 就没有这一项。 */
  htmlPath?: string;
  /** 实际下载成功的图片路径。缺图不算整体失败，记下来由调用方决定。 */
  savedAssets: string[];
  /** 下载失败的图片地址。 */
  failedAssets: { url: string; reason: string }[];
}

/** 抓取一张图片的内容。与 PageSource 分开，因为图片不走浏览器渲染。 */
export interface AssetFetcher {
  fetchBytes(url: string): Promise<Uint8Array>;
}

export interface SaveOptions {
  target: SnapshotTarget;
  /** 原始 HTML。给了就在 markdown 旁边存一份同名 .html，转换出问题时能回头查。 */
  html?: string;
  markdown: string;
  assets: AssetRef[];
  fetcher: AssetFetcher;
}

/**
 * 落盘：建目录 -> 下载图片 -> 写 markdown。
 * 图片失败不抛错，而是把它在 markdown 里的引用一并删掉 —— 正文已经拿到，
 * 丢一张图不该让整篇作废，但也不该留下一个指向不存在文件的死链。
 */
export const saveSnapshot = async (options: SaveOptions): Promise<SaveResult> => {
  const { target, assets, fetcher } = options;
  const assetDir = target.assetDir ?? "assets";

  try {
    await mkdir(path.join(target.dir, assetDir), { recursive: true });
  } catch (cause) {
    throw new SnapshotError(SnapshotErrorKind.IO, `无法创建目录 ${target.dir}`, undefined, { cause });
  }

  const savedAssets: string[] = [];
  const failedAssets: { url: string; reason: string }[] = [];

  for (const asset of assets) {
    try {
      const bytes = await fetcher.fetchBytes(asset.url);
      const fullPath = path.join(target.dir, asset.localPath);
      await writeFile(fullPath, bytes);
      savedAssets.push(fullPath);
    } catch (cause) {
      failedAssets.push({ url: asset.url, reason: messageOf(cause) });
    }
  }

  const markdown = dropFailedImages(options.markdown, failedAssets.map((f) => localPathOf(assets, f.url)));

  const markdownPath = path.join(target.dir, target.fileName);
  const htmlPath = options.html === undefined ? undefined : path.join(target.dir, htmlNameOf(target.fileName));

  try {
    await writeFile(markdownPath, markdown, "utf8");
    if (htmlPath !== undefined) await writeFile(htmlPath, options.html!, "utf8");
  } catch (cause) {
    throw new SnapshotError(SnapshotErrorKind.IO, `无法写入 ${markdownPath}`, undefined, { cause });
  }

  return { markdownPath, htmlPath, savedAssets, failedAssets };
};

/** `article.md` -> `article.html`，和 markdown 同名同目录。 */
const htmlNameOf = (fileName: string): string => `${fileName.replace(/\.md$/i, "")}.html`;

const localPathOf = (assets: AssetRef[], url: string): string =>
  assets.find((asset) => asset.url === url)?.localPath ?? "";

/** 把指向缺失文件的 `![alt](path)` 整段删掉，其他内容原样保留。 */
const dropFailedImages = (markdown: string, localPaths: string[]): string => {
  return localPaths.reduce((text, localPath) => {
    if (!localPath) return text;
    const escaped = localPath.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
    return text.replace(new RegExp(`!\\[[^\\]]*\\]\\(${escaped}\\)`, "g"), "");
  }, markdown);
};

const messageOf = (cause: unknown): string => (cause instanceof Error ? cause.message : String(cause));