import { ErrorKind, WechatError } from "@/errors";
import type { WechatJson } from "@/http";
import {
  RemoteSource,
  publishStatusOf,
  type Draft,
  type PublicationResult,
  type RemoteArticle,
  type RemoteArticleSummary,
} from "@/types";

/** 微信的 id / url 可能是字符串也可能是数字，统一成字符串；缺失时为空串。 */
export const asText = (value: unknown): string =>
  typeof value === "string" ? value : typeof value === "number" ? String(value) : "";

export const arrayOf = (value: unknown): WechatJson[] => (Array.isArray(value) ? (value as WechatJson[]) : []);

const toDate = (epochSeconds: unknown): Date | null => {
  const seconds = Number(epochSeconds ?? 0);
  return seconds > 0 ? new Date(seconds * 1000) : null;
};

export const firstNews = (news: unknown): WechatJson => {
  const item = Array.isArray(news) ? news[0] : news;
  return (item ?? {}) as WechatJson;
};

/** 列表项 -> 摘要。草稿的 id 在 media_id，已发布的在 article_id。 */
export const toSummary = (source: RemoteSource, item: WechatJson): RemoteArticleSummary => {
  const news = firstNews(item.content?.news_item);
  const first = Object.keys(news).length > 0 ? news : item;
  return {
    source,
    sourceId: source === RemoteSource.DRAFT ? asText(item.media_id) : asText(item.article_id),
    title: asText(first.title),
    author: asText(first.author),
    digest: asText(first.digest),
    coverUrl: asText(first.thumb_url),
    updatedAt: toDate(item.update_time),
    remoteUrl: asText(item.url),
  };
};

/** 详情 -> 正文。没有 thumb_url 时退而取正文里的第一张图当封面。 */
export const toArticle = (
  source: RemoteSource,
  sourceId: string,
  first: WechatJson,
  remoteUrl: string | null,
): RemoteArticle => {
  if (Object.keys(first).length === 0) {
    throw new WechatError(ErrorKind.CONTENT, "公众号里找不到这篇文章");
  }
  const html = asText(first.content);
  return {
    source,
    sourceId,
    title: asText(first.title),
    author: asText(first.author),
    digest: asText(first.digest),
    html,
    contentSourceUrl: asText(first.content_source_url),
    coverUrl: asText(first.thumb_url) || firstImageUrl(html),
    updatedAt: toDate(first.update_time),
    remoteUrl,
  };
};

/** 发布状态 -> 领域结果。 */
export const toPublication = (publishId: string, body: WechatJson): PublicationResult => {
  const details = body.article_detail?.item;
  const first = Array.isArray(details) ? details[0] : undefined;
  const articleId = asText(body.article_id);
  const articleUrl = asText(first?.article_url);
  return {
    publishId,
    status: publishStatusOf(Number(body.publish_status ?? 3)),
    articleId: articleId || null,
    articleUrl: articleUrl || null,
  };
};

/** 领域草稿 -> 微信 draft/add 的单篇结构。 */
export const articleBody = (draft: Draft): Record<string, unknown> => ({
  title: draft.title,
  author: draft.author ?? "",
  digest: draft.digest ?? "",
  content: draft.html,
  content_source_url: draft.contentSourceUrl ?? "",
  thumb_media_id: draft.thumbMediaId,
  need_open_comment: draft.needOpenComment ? 1 : 0,
  only_fans_can_comment: draft.onlyFansCanComment ? 1 : 0,
});

const firstImageUrl = (html: string): string => {
  const match = /(?:src|data-src)\s*=\s*["']([^"']+)["']/i.exec(html);
  return match?.[1] ?? "";
};