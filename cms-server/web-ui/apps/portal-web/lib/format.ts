const longDate = new Intl.DateTimeFormat("zh-CN", {
  year: "numeric",
  month: "long",
  day: "numeric",
});
const shortDate = new Intl.DateTimeFormat("zh-CN", {
  year: "numeric",
  month: "short",
  day: "numeric",
});

export function formatPublishedAt(
  publishedAt: string | null | undefined,
  style: "long" | "short",
): string {
  if (!publishedAt) return "";
  return (style === "long" ? longDate : shortDate).format(new Date(publishedAt));
}

/**
 * 站根相对路径；公开 URL 由 Host 重写后不含 siteCode。
 * slug 在这里编码，卡片链接、canonical 与 sitemap 因此始终一致。
 */
export function articlePath(slug: string): string {
  return `/articles/${encodeURIComponent(slug)}`;
}

/** 专题详情与 sitemap、canonical 共用的站内路径。 */
export function topicPath(slug: string): string {
  return `/topics/${encodeURIComponent(slug)}`;
}
