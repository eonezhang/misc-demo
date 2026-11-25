/**
 * 文章正文可见性的纯逻辑。
 *
 * 后端在正文被遮蔽时根本不返回 bodyHtml / bodyMarkdown，前端不可能"先拿到再藏起来"；
 * 因此这里的判定只看字段是否存在，并保证受限结果永远不携带正文 HTML。
 * bodyMarkdown 从不参与展示：门户只渲染后端净化过的 bodyHtml。
 */

import type { AccessPolicy } from "./types";

export type ArticleBodyInput = {
  readonly bodyHtml?: string | null;
  readonly bodyMarkdown?: string | null;
  readonly preview?: string | null;
  readonly summary?: string | null;
  readonly accessPolicy: AccessPolicy;
};

/** 中性提示：不提供登录/订阅入口，只解释正文为何不可见。 */
export const SUBSCRIBED_BODY_NOTICE = "本文正文仅对订阅读者开放。";
export const UNAVAILABLE_BODY_NOTICE = "本文暂无可展示的正文。";

/**
 * 全文渲染：html 只来自 API 的 bodyHtml。
 * 受限渲染：只带 preview 与中性提示，没有 html 字段，杜绝把 preview 当正文。
 */
export type ArticleBody =
  | { readonly kind: "full"; readonly html: string }
  | { readonly kind: "restricted"; readonly preview: string; readonly notice: string };

function nonBlank(value: string | null | undefined): string | null {
  const text = value?.trim();
  return text ? text : null;
}

export function resolveArticleBody(article: ArticleBodyInput): ArticleBody {
  const html = article.bodyHtml;
  if (html && html.trim()) {
    return { kind: "full", html };
  }

  const preview = nonBlank(article.preview) ?? nonBlank(article.summary) ?? "";
  const notice =
    article.accessPolicy === "SUBSCRIBED" ? SUBSCRIBED_BODY_NOTICE : UNAVAILABLE_BODY_NOTICE;
  return { kind: "restricted", preview, notice };
}
