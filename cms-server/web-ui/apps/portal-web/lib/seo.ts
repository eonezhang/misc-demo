/**
 * 公开页面的 SEO 纯逻辑：metadata 与 JSON-LD 都在这里生成，便于用 node:test 直接覆盖。
 *
 * 关键约束（spec §SEO 输出）：
 * - canonical / og:url 只在站点配置了 sitePublicBaseUrl 时生成，否则整体省略；
 * - 标题与描述走 EffectiveSeo 回退；
 * - JSON-LD 只输出 API 已有事实，不伪造作者、发布方或统计数字。
 */

import type { Metadata } from "next";

import type { PublicArticleSeo, PublicSiteConfigResponse } from "./types";

/** 只声明生成 SEO 输出真正需要的字段；PublicArticleDetail 可直接传入。 */
export type SeoArticle = {
  slug: string;
  title: string;
  summary: string;
  coverMediaUrl: string | null;
  publishedAt: string;
  seo: PublicArticleSeo;
};

function nonBlank(value: string | null | undefined): string | null {
  const text = value?.trim();
  return text ? text : null;
}

function baseUrlOf(base: string | null): string | null {
  if (!base) {
    return null;
  }
  const normalized = base.trim().replace(/\/+$/, "");
  return normalized ? normalized : null;
}

/**
 * 站点公开基址：只有配置标记为已配置且值非空时才返回，并去掉尾部斜杠。
 * 返回 null 表示该站点没有可用的绝对地址，调用方必须省略 canonical 与 og:url。
 */
export function siteBaseUrl(
  config: Pick<PublicSiteConfigResponse, "values" | "configured">,
): string | null {
  if (config.configured.sitePublicBaseUrl !== true) {
    return null;
  }
  return baseUrlOf(config.values.sitePublicBaseUrl);
}

/** 站点级 metadata：标题取 siteName，描述取 tagline 并回退到 siteName。 */
export function siteMetadata(config: Pick<PublicSiteConfigResponse, "values">): Metadata {
  const siteName = nonBlank(config.values.siteName);
  const tagline = nonBlank(config.values.tagline);
  const description = tagline ?? siteName;

  return {
    ...(siteName ? { title: siteName } : {}),
    ...(description ? { description } : {}),
  };
}

/** 首页 metadata：在站点级基础上补上 canonical 与 og:url（仅在 base 存在时）。 */
export function homeMetadata(
  config: Pick<PublicSiteConfigResponse, "values">,
  base: string | null,
): Metadata {
  const siteName = nonBlank(config.values.siteName);
  const tagline = nonBlank(config.values.tagline);
  const title = siteName ?? "内容站点";
  const description = tagline ?? siteName;
  const root = baseUrlOf(base);
  const homeUrl = root ? root + "/" : null;

  return {
    title,
    ...(description ? { description } : {}),
    ...(homeUrl ? { alternates: { canonical: homeUrl } } : {}),
    openGraph: {
      type: "website",
      title,
      ...(description ? { description } : {}),
      ...(homeUrl ? { url: homeUrl } : {}),
    },
  };
}

function articlePath(slug: string): string {
  return "/articles/" + slug;
}

/**
 * 文章 metadata：标题/描述走 EffectiveSeo 回退，关键词取 seo.keywords。
 * canonical 与 og:url 仅在 base 存在时生成；og:image 优先分享图，否则封面图。
 */
export function articleMetadata(article: SeoArticle, base: string | null): Metadata {
  const title = article.seo.effectiveTitle || article.title;
  const description = article.seo.effectiveDescription || article.summary || null;
  const image = article.seo.shareImageUrl || article.coverMediaUrl || null;
  const root = baseUrlOf(base);
  const canonical = root ? root + articlePath(article.slug) : null;
  const keywords = article.seo.keywords;

  return {
    title,
    ...(description ? { description } : {}),
    ...(keywords.length > 0 ? { keywords } : {}),
    ...(canonical ? { alternates: { canonical } } : {}),
    openGraph: {
      type: "article",
      title,
      ...(description ? { description } : {}),
      ...(canonical ? { url: canonical } : {}),
      ...(image ? { images: [image] } : {}),
    },
  };
}

/** JSON-LD 顶层对象；值只来自 API，不补充作者、发布方或统计推断。 */
export type JsonLd = Record<string, unknown>;

/**
 * Article 结构化数据：headline/description/datePublished/image/url/keywords。
 * 没有 base 时省略绝对 url；image 仍使用 API 提供的绝对媒体地址。
 */
export function articleJsonLd(article: SeoArticle, base: string | null): JsonLd {
  const title = article.seo.effectiveTitle || article.title;
  const description = article.seo.effectiveDescription || article.summary;
  const image = article.seo.shareImageUrl || article.coverMediaUrl;
  const root = baseUrlOf(base);
  const url = root ? root + articlePath(article.slug) : null;
  const keywords = article.seo.keywords.join(", ");

  return {
    "@context": "https://schema.org",
    "@type": "Article",
    headline: title,
    ...(description ? { description } : {}),
    ...(article.publishedAt ? { datePublished: article.publishedAt } : {}),
    ...(image ? { image: [image] } : {}),
    ...(url ? { url } : {}),
    ...(keywords ? { keywords } : {}),
  };
}

/** BreadcrumbList：首页 → 当前文章。base 缺失时省略 item 绝对地址。 */
export function breadcrumbJsonLd(article: SeoArticle, base: string | null): JsonLd {
  const title = article.seo.effectiveTitle || article.title;
  const root = baseUrlOf(base);
  const articleUrl = root ? root + articlePath(article.slug) : null;

  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: [
      {
        "@type": "ListItem",
        position: 1,
        name: "首页",
        ...(root ? { item: root + "/" } : {}),
      },
      {
        "@type": "ListItem",
        position: 2,
        name: title,
        ...(articleUrl ? { item: articleUrl } : {}),
      },
    ],
  };
}

/** 序列化 JSON-LD，并转义 "<" 防止字段值提前闭合 script 标签。 */
export function serializeJsonLd(data: unknown): string {
  const json = JSON.stringify(data);
  return (json ?? "null").replace(/</g, "\\u003c");
}
