import { expect, it } from "vitest";
import { renderToStaticMarkup } from "react-dom/server";

import { TopicContent } from "@/components/TopicContent";
import type { PublicTopicView } from "@/lib/types";
import { topicBreadcrumbJsonLd, topicJsonLd, topicMetadata } from "@/lib/topicSeo";

function topic(overrides: Partial<PublicTopicView> = {}): PublicTopicView {
  return {
    id: 1,
    slug: "spring launch",
    title: "原专题标题",
    summary: "专题摘要",
    coverMediaUrl: "https://media.test/cover.jpg",
    publishedAt: "2026-02-03T04:05:06Z",
    presentation: { theme: "SITE_DEFAULT", width: "NORMAL" },
    sections: [
      { key: "hero", layout: "SINGLE", primary: { key: "hero", type: "HERO", title: "静态主视觉" } },
      { key: "empty", layout: "SINGLE", primary: { key: "empty", type: "ARTICLE_LIST", articles: [] } },
      { key: "text", layout: "SINGLE", primary: { key: "text", type: "RICH_TEXT", bodyHtml: "<p>服务端正文</p>" } },
    ],
    seo: { effectiveTitle: "专题 SEO 标题", effectiveDescription: "专题 SEO 描述", keywords: ["春季", "专题"], shareImageUrl: "https://media.test/share.jpg" },
    ...overrides,
  };
}

it("topic metadata emits effective SEO, encoded canonical and Open Graph", () => {
  const metadata = topicMetadata(topic(), "https://huatian.example.test/");
  expect(metadata.title).toBe("专题 SEO 标题");
  expect(metadata.description).toBe("专题 SEO 描述");
  expect(metadata.keywords).toEqual(["春季", "专题"]);
  expect(metadata.alternates?.canonical).toBe("https://huatian.example.test/topics/spring%20launch");
  const graph = metadata.openGraph as { type?: string; url?: string; images?: string[] };
  expect(graph.type).toBe("website");
  expect(graph.url).toBe("https://huatian.example.test/topics/spring%20launch");
  expect(graph.images).toEqual(["https://media.test/share.jpg"]);
});

it("topic metadata omits absolute URLs without a configured public base", () => {
  const metadata = topicMetadata(topic(), null);
  expect(metadata.alternates).toBeUndefined();
  expect((metadata.openGraph as { url?: string }).url).toBeUndefined();
});

it("topic WebPage and BreadcrumbList JSON-LD contain public facts only", () => {
  const webPage = topicJsonLd(topic(), "https://huatian.example.test", "华天");
  expect(webPage["@type"]).toBe("WebPage");
  expect(webPage.name).toBe("专题 SEO 标题");
  expect(webPage.url).toBe("https://huatian.example.test/topics/spring%20launch");
  expect(webPage.datePublished).toBe("2026-02-03T04:05:06Z");
  expect(webPage.publisher).toEqual({ "@type": "Organization", name: "华天", url: "https://huatian.example.test" });
  const breadcrumb = topicBreadcrumbJsonLd(topic(), null);
  const items = breadcrumb.itemListElement as Array<Record<string, unknown>>;
  expect(breadcrumb["@type"]).toBe("BreadcrumbList");
  expect(items).toHaveLength(2);
  expect("item" in items[0]!).toBe(false);
  expect("item" in items[1]!).toBe(false);
});

it("Next topic content renders the body on the server and omits empty cards", () => {
  const html = renderToStaticMarkup(<TopicContent topic={topic()} />);
  expect(html).toMatch(/静态主视觉/);
  expect(html).toMatch(/服务端正文/);
  expect(html).toContain('data-width="normal"');
  expect(html.includes("use client")).toBe(false);
});

it("Next topic content applies the selected wide presentation", () => {
  const html = renderToStaticMarkup(<TopicContent topic={topic({ presentation: { theme: "SITE_DEFAULT", width: "WIDE" } })} />);
  expect(html).toContain('class="topic-renderer topic-width-wide"');
  expect(html).toContain('data-width="wide"');
});
