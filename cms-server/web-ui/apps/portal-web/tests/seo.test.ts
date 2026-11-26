import assert from "node:assert/strict";
import test from "node:test";

import type { PublicSiteConfigResponse, SiteConfigConfigured, SiteConfigValues } from "@/lib/types";
import {
  articleJsonLd,
  articleMetadata,
  breadcrumbJsonLd,
  homeMetadata,
  serializeJsonLd,
  siteBaseUrl,
  siteMetadata,
  type SeoArticle,
} from "@/lib/seo";

function siteConfig(
  overrides: {
    values?: Partial<SiteConfigValues>;
    configured?: Partial<SiteConfigConfigured>;
  } = {},
): PublicSiteConfigResponse {
  return {
    siteCode: "huatian",
    values: {
      siteName: "华天",
      tagline: "慢下来，读一点",
      logoMediaId: null,
      icpNumber: null,
      contactEmail: null,
      footerText: null,
      defaultKeywords: [],
      timezone: "Asia/Shanghai",
      maxTagsPerArticle: null,
      summaryMaxLength: null,
      mediaAccessPrefix: null,
      sitePublicBaseUrl: "https://huatian.example.test",
      ...overrides.values,
    },
    configured: {
      siteName: true,
      tagline: true,
      logoMediaId: false,
      icpNumber: false,
      contactEmail: false,
      footerText: false,
      defaultKeywords: false,
      timezone: true,
      maxTagsPerArticle: false,
      summaryMaxLength: false,
      mediaAccessPrefix: false,
      sitePublicBaseUrl: true,
      ...overrides.configured,
    },
  };
}

test("siteBaseUrl returns the configured public base without a trailing slash", () => {
  assert.equal(siteBaseUrl(siteConfig()), "https://huatian.example.test");
  assert.equal(
    siteBaseUrl(siteConfig({ values: { sitePublicBaseUrl: "https://huatian.example.test/" } })),
    "https://huatian.example.test",
  );
});

test("siteBaseUrl ignores a value that is not marked configured", () => {
  assert.equal(siteBaseUrl(siteConfig({ configured: { sitePublicBaseUrl: false } })), null);
});

test("siteBaseUrl ignores blank and missing values", () => {
  assert.equal(siteBaseUrl(siteConfig({ values: { sitePublicBaseUrl: "   " } })), null);
  assert.equal(siteBaseUrl(siteConfig({ values: { sitePublicBaseUrl: null } })), null);
});
test("siteMetadata uses siteName for title and tagline for description", () => {
  const metadata = siteMetadata(siteConfig());
  assert.equal(metadata.title, "华天");
  assert.equal(metadata.description, "慢下来，读一点");
});

test("siteMetadata falls back from a missing tagline to the site name", () => {
  const metadata = siteMetadata(siteConfig({ values: { tagline: null } }));
  assert.equal(metadata.title, "华天");
  assert.equal(metadata.description, "华天");
});

test("homeMetadata adds an absolute canonical and og:url only when a base exists", () => {
  const metadata = homeMetadata(siteConfig(), "https://huatian.example.test");
  assert.equal(metadata.title, "华天");
  assert.equal(metadata.alternates?.canonical, "https://huatian.example.test/");
  assert.equal(
    (metadata.openGraph as { url?: string } | undefined)?.url,
    "https://huatian.example.test/",
  );
});

test("homeMetadata omits canonical and og:url without a base", () => {
  const metadata = homeMetadata(siteConfig(), null);
  assert.equal(metadata.alternates, undefined);
  assert.equal((metadata.openGraph as { url?: string } | undefined)?.url, undefined);
});

test("homeMetadata omits the canonical when sitePublicBaseUrl is not configured", () => {
  const config = siteConfig({ configured: { sitePublicBaseUrl: false } });
  const metadata = homeMetadata(config, siteBaseUrl(config));

  assert.equal(metadata.alternates, undefined);
});

test("homeMetadata omits title and og:title when the site has no name", () => {
  const metadata = homeMetadata(siteConfig({ values: { siteName: null } }), null);

  assert.equal(metadata.title, undefined);
  assert.equal(metadata.description, "慢下来，读一点");
  assert.equal(openGraphOf(metadata).title, undefined);
});

test("homeMetadata invents no fallback copy for a blank site config", () => {
  const metadata = homeMetadata(siteConfig({ values: { siteName: null, tagline: null } }), null);

  assert.equal(metadata.title, undefined);
  assert.equal(metadata.description, undefined);
  assert.equal(openGraphOf(metadata).title, undefined);
  assert.equal(openGraphOf(metadata).description, undefined);
});

test("article canonical URLs encode the slug exactly like the sitemap and links", () => {
  const metadata = articleMetadata(
    article({ slug: "spring launch" }),
    "https://huatian.example.test/",
  );

  assert.equal(
    metadata.alternates?.canonical,
    "https://huatian.example.test/articles/spring%20launch",
  );
});
type ArticleSeoOverrides = Partial<
  Pick<SeoArticle["seo"], "keywords" | "shareImageUrl" | "effectiveTitle" | "effectiveDescription">
>;

type ArticleOverrides = Partial<Omit<SeoArticle, "seo">> & {
  seo?: ArticleSeoOverrides;
};

function article(overrides: ArticleOverrides = {}): SeoArticle {
  const { seo, ...rest } = overrides;
  return {
    slug: "hello-world",
    title: "原标题",
    summary: "文章摘要",
    coverMediaUrl: "https://media.test/cover.jpg",
    publishedAt: "2026-11-24T04:00:00Z",
    authorUsername: "editor_zhang",
    ...rest,
    seo: {
      title: null,
      description: null,
      keywords: ["阅读", "设计"],
      shareImageUrl: null,
      effectiveTitle: "有效标题",
      effectiveDescription: "有效描述",
      ...seo,
    },
  };
}

function openGraphOf(metadata: { openGraph?: unknown }): {
  type?: string;
  url?: string;
  images?: unknown;
  title?: string;
  description?: string;
} {
  return (metadata.openGraph ?? {}) as {
    type?: string;
    url?: string;
    images?: unknown;
    title?: string;
    description?: string;
  };
}

test("articleMetadata prefers effective SEO fields and the share image", () => {
  const metadata = articleMetadata(
    article({ seo: { shareImageUrl: "https://media.test/share.jpg" } }),
    "https://huatian.example.test",
  );
  const openGraph = openGraphOf(metadata);

  assert.equal(metadata.title, "有效标题");
  assert.equal(metadata.description, "有效描述");
  assert.deepEqual(metadata.keywords, ["阅读", "设计"]);
  assert.equal(metadata.alternates?.canonical, "https://huatian.example.test/articles/hello-world");
  assert.equal(openGraph.type, "article");
  assert.equal(openGraph.url, "https://huatian.example.test/articles/hello-world");
  assert.deepEqual(openGraph.images, ["https://media.test/share.jpg"]);
});

test("articleMetadata falls back to title, summary and cover image without a base", () => {
  const metadata = articleMetadata(
    article({
      seo: {
        effectiveTitle: "",
        effectiveDescription: null,
        shareImageUrl: null,
        keywords: [],
      },
    }),
    null,
  );
  const openGraph = openGraphOf(metadata);

  assert.equal(metadata.title, "原标题");
  assert.equal(metadata.description, "文章摘要");
  assert.equal(metadata.keywords, undefined);
  assert.equal(metadata.alternates, undefined);
  assert.equal(openGraph.url, undefined);
  assert.deepEqual(openGraph.images, ["https://media.test/cover.jpg"]);
});
test("articleJsonLd outputs API facts and absolute URLs when a base exists", () => {
  const data = articleJsonLd(
    article({ seo: { shareImageUrl: "https://media.test/share.jpg" } }),
    "https://huatian.example.test",
    "华天",
  );

  assert.equal(data["@context"], "https://schema.org");
  assert.equal(data["@type"], "Article");
  assert.equal(data.headline, "有效标题");
  assert.equal(data.description, "有效描述");
  assert.equal(data.datePublished, "2026-11-24T04:00:00Z");
  assert.equal(data.dateModified, "2026-11-24T04:00:00Z");
  assert.deepEqual(data.author, { "@type": "Person", name: "editor_zhang" });
  assert.deepEqual(data.publisher, {
    "@type": "Organization",
    name: "华天",
    url: "https://huatian.example.test",
  });
  assert.deepEqual(data.image, ["https://media.test/share.jpg"]);
  assert.equal(data.url, "https://huatian.example.test/articles/hello-world");
  assert.equal(data.keywords, "阅读, 设计");
});

test("articleJsonLd falls back to the configured site name for missing identity fields", () => {
  const data = articleJsonLd(article({ authorUsername: "   " }), null, " 华天 ");

  assert.deepEqual(data.author, { "@type": "Organization", name: "华天" });
  assert.deepEqual(data.publisher, { "@type": "Organization", name: "华天" });
});

test("articleJsonLd omits url when the base is missing but keeps the image", () => {
  const data = articleJsonLd(article(), null);

  assert.equal("url" in data, false);
  assert.deepEqual(data.image, ["https://media.test/cover.jpg"]);
});

test("breadcrumbJsonLd links home to the article with absolute URLs", () => {
  const data = breadcrumbJsonLd(article(), "https://huatian.example.test/");
  const items = data.itemListElement as Array<Record<string, unknown>>;

  assert.equal(data["@type"], "BreadcrumbList");
  assert.equal(items.length, 2);
  assert.deepEqual(items[0], {
    "@type": "ListItem",
    position: 1,
    name: "首页",
    item: "https://huatian.example.test/",
  });
  assert.deepEqual(items[1], {
    "@type": "ListItem",
    position: 2,
    name: "有效标题",
    item: "https://huatian.example.test/articles/hello-world",
  });
});

test("breadcrumbJsonLd drops item URLs when the base is missing", () => {
  const data = breadcrumbJsonLd(article(), null);
  const items = data.itemListElement as Array<Record<string, unknown>>;

  assert.deepEqual(items[0], { "@type": "ListItem", position: 1, name: "首页" });
  assert.deepEqual(items[1], { "@type": "ListItem", position: 2, name: "有效标题" });
});

test("serializeJsonLd escapes angle brackets so a value cannot close the script tag", () => {
  const json = serializeJsonLd({ text: "</script><script>alert(1)</script>" });

  assert.equal(json.includes("</script>"), false);
  assert.equal(json.includes("\\u003c"), true);
});
