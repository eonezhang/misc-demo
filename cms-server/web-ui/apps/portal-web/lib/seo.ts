/**
 * 公开页面的 SEO 纯逻辑：metadata 与 JSON-LD 都在这里生成，便于用 node:test 直接覆盖。
 *
 * 关键约束（spec §SEO 输出）：
 * - canonical / og:url 只在站点配置了 sitePublicBaseUrl 时生成，否则整体省略；
 * - 标题与描述走 EffectiveSeo 回退；
 * - JSON-LD 的作者缺失时使用站点配置名称，发布方始终使用该名称；不补统计数字。
 */

import type { Metadata } from "next";

import { articlePath } from "@/lib/format";
import { nonBlank } from "@/lib/text";
import type { PublicArticleSeo, PublicSiteConfigResponse } from "@/lib/types";
import { withoutTrailingSlashes } from "@/lib/url";

/** 只声明生成 SEO 输出真正需要的字段；PublicArticleDetail 可直接传入。 */
export type SeoArticle = {
  slug: string;
  title: string;
  summary: string;
  coverMediaUrl: string | null;
  publishedAt: string;
  authorUsername?: string | null;
  seo: PublicArticleSeo;
};

function baseUrlOf(base: string | null): string | null {
  if (!base) {
    return null;
  }
  return withoutTrailingSlashes(base) || null;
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

/**
 * 首页 metadata：在站点级基础上补上 canonical 与 og:url（仅在 base 存在时）。
 * 站点没有名称时省略 title 与 og:title——不编造任何站点标题。
 */
export function homeMetadata(
  config: Pick<PublicSiteConfigResponse, "values">,
  base: string | null,
): Metadata {
  const siteName = nonBlank(config.values.siteName);
  const tagline = nonBlank(config.values.tagline);
  const description = tagline ?? siteName;
  const root = baseUrlOf(base);
  const homeUrl = root ? root + "/" : null;

  return {
    ...(siteName ? { title: siteName } : {}),
    ...(description ? { description } : {}),
    ...(homeUrl ? { alternates: { canonical: homeUrl } } : {}),
    openGraph: {
      type: "website",
      ...(siteName ? { title: siteName } : {}),
      ...(description ? { description } : {}),
      ...(homeUrl ? { url: homeUrl } : {}),
    },
  };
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

/** JSON-LD 顶层对象；只输出 API 或站点配置中的事实。 */
export type JsonLd = Record<string, unknown>;

/**
 * Article 结构化数据：作者优先使用文章值，缺失时回退站点名称；
 * dateModified 表示当前公开版本的发布时间，避免包含未发布草稿的修改。
 */
export function articleJsonLd(
  article: SeoArticle,
  base: string | null,
  siteName: string | null = null,
): JsonLd {
  const title = article.seo.effectiveTitle || article.title;
  const description = article.seo.effectiveDescription || article.summary;
  const image = article.seo.shareImageUrl || article.coverMediaUrl;
  const root = baseUrlOf(base);
  const url = root ? root + articlePath(article.slug) : null;
  const keywords = article.seo.keywords.join(", ");
  const articleAuthor = nonBlank(article.authorUsername);
  const publisherName = nonBlank(siteName);
  const authorName = articleAuthor ?? publisherName;

  return {
    "@context": "https://schema.org",
    "@type": "Article",
    headline: title,
    ...(description ? { description } : {}),
    ...(article.publishedAt
      ? { datePublished: article.publishedAt, dateModified: article.publishedAt }
      : {}),
    ...(authorName
      ? {
          author: {
            "@type": articleAuthor ? "Person" : "Organization",
            name: authorName,
          },
        }
      : {}),
    ...(publisherName
      ? {
          publisher: {
            "@type": "Organization",
            name: publisherName,
            ...(root ? { url: root } : {}),
          },
        }
      : {}),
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
