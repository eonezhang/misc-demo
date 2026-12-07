import assert from "node:assert/strict";
import test from "node:test";

import {
  buildRobotsTxt,
  buildSitemap,
  collectSitemapArticles,
  escapeXml,
  hasNextPage,
  MAX_PAGES,
  type SitemapArticle,
  type SitemapTopic,
} from "@/lib/sitemap";

const ARTICLE_PUBLISHED_AT = "2026-01-02T03:04:05Z";

test("an empty base URL yields a urlset with no URLs", () => {
  const xml = buildSitemap("", [{ slug: "spring", publishedAt: ARTICLE_PUBLISHED_AT }], [
    { slug: "campaign", publishedAt: "2026-02-03T04:05:06Z" },
  ]);

  assert.match(xml, /^<\?xml version="1.0" encoding="UTF-8"\?>/);
  assert.match(xml, /<urlset xmlns="http:\/\/www\.sitemaps\.org\/schemas\/sitemap\/0\.9">/);
  assert.match(xml, /<\/urlset>$/);
  assert.doesNotMatch(xml, /<url>/);
  assert.doesNotMatch(xml, /<loc>/);
});

test("a configured base URL yields the homepage first, then one encoded URL per article with publishedAt as lastmod", () => {
  const xml = buildSitemap("https://huatian.example.test/", [
    { slug: "spring launch", publishedAt: ARTICLE_PUBLISHED_AT },
    { slug: "a/b&c", publishedAt: "2026-02-03T04:05:06Z" },
  ]);

  assert.match(xml, /<url><loc>https:\/\/huatian\.example\.test<\/loc><\/url>/);
  assert.match(
    xml,
    /<url><loc>https:\/\/huatian\.example\.test\/articles\/spring%20launch<\/loc><lastmod>2026-01-02T03:04:05Z<\/lastmod><\/url>/,
  );
  assert.match(
    xml,
    /<url><loc>https:\/\/huatian\.example\.test\/articles\/a%2Fb%26c<\/loc><lastmod>2026-02-03T04:05:06Z<\/lastmod><\/url>/,
  );

  const homepage = xml.indexOf("<loc>https://huatian.example.test</loc>");
  const firstArticle = xml.indexOf(
    "<loc>https://huatian.example.test/articles/spring%20launch</loc>",
  );
  assert.ok(homepage >= 0 && firstArticle > homepage);
});

test("published topics follow articles with encoded URLs and publishedAt as lastmod", () => {
  const topics: SitemapTopic[] = [
    { slug: "spring launch", publishedAt: "2026-02-03T04:05:06Z" },
    { slug: "a/b&c", publishedAt: "2026-03-04T05:06:07Z" },
  ];
  const xml = buildSitemap("https://huatian.example.test/", [
    { slug: "story", publishedAt: ARTICLE_PUBLISHED_AT },
  ], topics);

  assert.ok(xml.includes("<loc>https://huatian.example.test/topics/spring%20launch</loc><lastmod>2026-02-03T04:05:06Z</lastmod>"));
  assert.ok(xml.includes("<loc>https://huatian.example.test/topics/a%2Fb%26c</loc><lastmod>2026-03-04T05:06:07Z</lastmod>"));
  const lastArticle = xml.indexOf("<loc>https://huatian.example.test/articles/story</loc>");
  const firstTopic = xml.indexOf("<loc>https://huatian.example.test/topics/spring%20launch</loc>");
  assert.ok(lastArticle >= 0 && firstTopic > lastArticle);
});

test("the shared sitemap collector preserves topic page order and concurrency bounds", async () => {
  let active = 0;
  let maxActive = 0;
  const topics = await collectSitemapArticles<SitemapTopic>(
    async (page) => {
      active += 1;
      maxActive = Math.max(maxActive, active);
      await new Promise<void>((resolve) => setTimeout(resolve, page === 0 ? 0 : 5));
      active -= 1;
      return { items: [{ slug: `topic-${page}`, publishedAt: ARTICLE_PUBLISHED_AT }], totalPages: 3 };
    },
    10,
    2,
  );

  assert.equal(maxActive, 2);
  assert.deepEqual(topics.map((topic) => topic.slug), ["topic-0", "topic-1", "topic-2"]);
});

test("a failed topic page is not converted into an empty sitemap", async () => {
  const failure = new Error("topic list unavailable");
  await assert.rejects(
    collectSitemapArticles<SitemapTopic>(async (page) => {
      if (page === 1) throw failure;
      return { items: [{ slug: `topic-${page}`, publishedAt: ARTICLE_PUBLISHED_AT }], totalPages: 2 };
    }),
    failure,
  );
});

test("the homepage carries no lastmod so build time never claims freshness", () => {
  const xml = buildSitemap("https://huatian.example.test", [
    { slug: "spring", publishedAt: ARTICLE_PUBLISHED_AT },
  ]);

  assert.match(xml, /<url><loc>https:\/\/huatian\.example\.test<\/loc><\/url>/);
  assert.doesNotMatch(xml, /<loc>https:\/\/huatian\.example\.test<\/loc><lastmod>/);
  assert.match(xml, /<lastmod>2026-01-02T03:04:05Z<\/lastmod>/);
});

test("sitemap article URLs use the same encoded path as canonical links", () => {
  const xml = buildSitemap("https://huatian.example.test", [
    { slug: "spring launch", publishedAt: ARTICLE_PUBLISHED_AT },
  ]);

  assert.match(xml, /<loc>https:\/\/huatian\.example\.test<\/loc>/);
  assert.ok(xml.includes("<loc>https://huatian.example.test/articles/spring%20launch</loc>"));
});

test("escapeXml maps the five XML special characters to their entities", () => {
  assert.equal(escapeXml(`& < > " '`), "&amp; &lt; &gt; &quot; &apos;");
});

test("generated URLs are XML-escaped so an apostrophe slug stays valid XML", () => {
  const xml = buildSitemap("https://huatian.example.test", [
    { slug: "o'brien", publishedAt: ARTICLE_PUBLISHED_AT },
  ]);

  assert.match(xml, /<loc>https:\/\/huatian\.example\.test\/articles\/o&apos;brien<\/loc>/);
  assert.doesNotMatch(xml, /articles\/o'brien/);
});

test("hasNextPage stops on the last page, on an empty result, and on the page cap", () => {
  assert.equal(hasNextPage(0, 0), false);
  assert.equal(hasNextPage(0, 1), false);
  assert.equal(hasNextPage(0, 2), true);
  assert.equal(hasNextPage(1, 2), false);
  assert.equal(hasNextPage(2, 5), true);
  assert.equal(hasNextPage(MAX_PAGES - 2, 1_000), true);
  assert.equal(hasNextPage(MAX_PAGES - 1, 1_000), false);
});

test("hasNextPage honors a lower page cap passed in by the caller", () => {
  assert.equal(hasNextPage(1, 10, 3), true);
  assert.equal(hasNextPage(2, 10, 3), false);
  assert.equal(hasNextPage(0, 10, 0), false);
});

test("collectSitemapArticles walks every page once and stops at the last totalPages", async () => {
  const pages: SitemapArticle[][] = [
    [
      { slug: "a", publishedAt: ARTICLE_PUBLISHED_AT },
      { slug: "b", publishedAt: ARTICLE_PUBLISHED_AT },
    ],
    [
      { slug: "c", publishedAt: ARTICLE_PUBLISHED_AT },
      { slug: "d", publishedAt: ARTICLE_PUBLISHED_AT },
    ],
  ];
  const fetched: number[] = [];
  const sizes: number[] = [];

  const articles = await collectSitemapArticles(async (page, size) => {
    fetched.push(page);
    sizes.push(size);
    return { items: pages[page] ?? [], totalPages: pages.length };
  });

  assert.deepEqual(fetched, [0, 1]);
  assert.deepEqual(sizes, [50, 50]);
  assert.deepEqual(
    articles.map((article) => article.slug),
    ["a", "b", "c", "d"],
  );
});

test("collectSitemapArticles returns no articles when the site has none", async () => {
  const fetched: number[] = [];

  const articles = await collectSitemapArticles(async (page) => {
    fetched.push(page);
    return { items: [], totalPages: 0 };
  });

  assert.deepEqual(fetched, [0]);
  assert.deepEqual(articles, []);
});

test("collectSitemapArticles stops at MAX_PAGES even when totalPages never ends", async () => {
  const fetched: number[] = [];

  const articles = await collectSitemapArticles(async (page) => {
    fetched.push(page);
    return {
      items: [{ slug: "post-" + page, publishedAt: ARTICLE_PUBLISHED_AT }],
      totalPages: 1_000_000,
    };
  });

  assert.equal(fetched.length, MAX_PAGES);
  assert.deepEqual(
    fetched,
    Array.from({ length: MAX_PAGES }, (_, index) => index),
  );
  assert.equal(articles.length, MAX_PAGES);
});

test("collectSitemapArticles bounds parallel page fetches and preserves page order", async () => {
  let active = 0;
  let maxActive = 0;

  const articles = await collectSitemapArticles(
    async (page) => {
      active += 1;
      maxActive = Math.max(maxActive, active);
      await new Promise<void>((resolve) => setTimeout(resolve, page === 0 ? 0 : 10));
      active -= 1;
      return {
        items: [{ slug: "post-" + page, publishedAt: ARTICLE_PUBLISHED_AT }],
        totalPages: 4,
      };
    },
    10,
    2,
  );

  assert.equal(maxActive, 2);
  assert.deepEqual(
    articles.map((article) => article.slug),
    ["post-0", "post-1", "post-2", "post-3"],
  );
});

test("collectSitemapArticles follows a page count that grows after the first response", async () => {
  const fetched: number[] = [];

  const articles = await collectSitemapArticles(
    async (page) => {
      fetched.push(page);
      return {
        items: [{ slug: "post-" + page, publishedAt: ARTICLE_PUBLISHED_AT }],
        totalPages: page === 0 ? 2 : 6,
      };
    },
    10,
    2,
  );

  assert.deepEqual(fetched, [0, 1, 2, 3, 4, 5]);
  assert.deepEqual(
    articles.map((article) => article.slug),
    ["post-0", "post-1", "post-2", "post-3", "post-4", "post-5"],
  );
});

test("buildRobotsTxt allows every crawler and advertises the sitemap only when a base exists", () => {
  const withBase = buildRobotsTxt("https://huatian.example.test/");

  assert.match(withBase, /^User-agent: \*$/m);
  assert.match(withBase, /^Allow: \/$/m);
  assert.match(withBase, /^Sitemap: https:\/\/huatian\.example\.test\/sitemap\.xml$/m);

  const withoutBase = buildRobotsTxt("   ");

  assert.match(withoutBase, /^User-agent: \*$/m);
  assert.match(withoutBase, /^Allow: \/$/m);
  assert.doesNotMatch(withoutBase, /^Sitemap:/m);
});
