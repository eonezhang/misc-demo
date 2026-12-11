import { createHash } from "node:crypto";

/** 一个待下载的图片：原始地址 + 它在磁盘上的相对位置。 */
export interface AssetRef {
  url: string;
  /** 相对于 markdown 文件所在目录的路径，例如 `assets/ab12cd34.png`。 */
  localPath: string;
}

export interface RewriteResult {
  html: string;
  assets: AssetRef[];
}

/** img 标签：捕获属性区，用来按需改写 src / data-src / srcset。 */
const IMG_TAG = /<img\b[^>]*>/gi;
// 前面不能是 - 或单词字符：否则 src 会先匹配上 data-src 里的 src，改错属性
const ATTR = (name: string) =>
  new RegExp(`(?<![-\\w])${name}\\s*=\\s*"([^"]*)"|(?<![-\\w])${name}\\s*=\\s*'([^']*)'`, "i");

/**
 * 把正文里的图片指向本地 `assets/`，同时返回清单供后续下载。
 * 懒加载页面把真图放在 data-src，所以优先用它，再退回 src。
 *
 * 两头都拿不到真图时，这个 img 是占位符（微信的 1x1 透明 SVG），
 * 整段删掉 —— 留着只会让 markdown 里多一个打不开的 `data:image/svg+xml`。
 *
 * shortcut: 用正则改 img 标签而不是真解析 DOM，属性值里出现 `>` 会截断；正文 HTML 已解析过、非用户输入，够用
 */
export const rewriteImageSources = (html: string, pageUrl: string, assetDir = "assets"): RewriteResult => {
  const assets: AssetRef[] = [];
  const seen = new Map<string, string>();

  const rewritten = html.replace(IMG_TAG, (tag) => {
    // 用 || 而不是 ??：data-src="" 是空字符串，没填过的懒加载图会停在这里
    const raw = attrOf(tag, "data-src") || attrOf(tag, "src");
    if (!raw) return ""; // 两头都空，占位符
    if (isPlaceholder(raw)) return ""; // 1x1 透明 SVG，没有内容可存
    // base64 内联位图已经在 HTML 里，不用也不该去下载
    if (raw.startsWith("data:")) return tag;

    const absolute = resolveUrl(raw, pageUrl);
    if (!absolute) return tag;

    // 同一张图出现多次只下载一次
    let localPath = seen.get(absolute);
    if (!localPath) {
      // 微信的图片地址没有后缀（/sz_mmecoa_png/xxx），真实格式写在 data-type 里
      localPath = `${assetDir}/${fileNameOf(absolute, attrOf(tag, "data-type"))}`;
      seen.set(absolute, localPath);
      assets.push({ url: absolute, localPath });
    }

    return setAttr(setAttr(tag, "src", localPath), "data-src", "");
  });

  return { html: rewritten, assets };
};

/**
 * `data:` 内联图：SVG 基本是占位符（微信把真图藏到 data-src，未触发时挂 1x1 透明块）；
 * base64 的位图是真实内容，保留原样，它自己就能渲染。
 */
const isPlaceholder = (raw: string): boolean => raw.startsWith("data:image/svg");

const attrOf = (tag: string, name: string): string | null => {
  const match = ATTR(name).exec(tag);
  const value = match?.[1] ?? match?.[2];
  return value === undefined ? null : value.trim();
};

const setAttr = (tag: string, name: string, value: string): string => {
  const pattern = ATTR(name);
  if (pattern.test(tag)) return tag.replace(pattern, `${name}="${value}"`);
  if (!value) return tag;
  // 没有该属性时插到标签名之后
  return tag.replace(/^<img\b/i, `<img ${name}="${value}"`);
};

const resolveUrl = (raw: string, base: string): string | null => {
  try {
    return new URL(raw, base).href;
  } catch {
    return null;
  }
};

/** 用地址哈希命名，避免不同目录同名图互相覆盖，也天然去重。 */
const fileNameOf = (url: string, typeHint: string | null): string => {
  const hash = createHash("sha1").update(url).digest("hex").slice(0, 12);
  return `${hash}${extensionOf(url, typeHint)}`;
};

const KNOWN_IMAGE_TYPES = new Set(["png", "jpg", "jpeg", "gif", "webp", "svg", "bmp", "avif"]);

/**
 * 只认常见的图片后缀；带查询串的地址按 URL 解析后再取 pathname。
 * 地址里没有后缀时（微信的图全这样）用标签上的 data-type，最后才回退 .jpg。
 */
const extensionOf = (url: string, typeHint: string | null): string => {
  let pathname: string;
  try {
    pathname = new URL(url).pathname;
  } catch {
    pathname = url;
  }
  const match = /\.(png|jpe?g|gif|webp|svg|bmp|avif)$/i.exec(pathname);
  if (match) return `.${match[1]!.toLowerCase()}`;

  const hint = typeHint?.toLowerCase() ?? "";
  if (KNOWN_IMAGE_TYPES.has(hint)) return hint === "jpeg" ? ".jpg" : `.${hint}`;
  return ".jpg";
};