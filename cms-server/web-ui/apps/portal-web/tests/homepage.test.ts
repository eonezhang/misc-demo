import assert from "node:assert/strict";
import test from "node:test";

import {
  buildHomepageView,
  moduleAnchorId,
  moduleHref,
  moduleTitle,
  toCardArticle,
} from "@/lib/homepage";
import type { HomepageModule, NavigationNode, PublicArticleSummary } from "@/lib/types";

const navigation: NavigationNode[] = [
  {
    code: "tech",
    name: "技术前沿",
    children: [{ code: "ai", name: "人工智能", children: [] }],
  },
  { code: "life", name: "生活方式", children: [] },
];

test("moduleTitle prefers the navigation column name, including nested columns", () => {
  assert.equal(moduleTitle({ type: "COLUMN", columnCode: "tech" }, navigation), "技术前沿");
  assert.equal(moduleTitle({ type: "COLUMN", columnCode: "ai" }, navigation), "人工智能");
});

test("moduleTitle falls back to a stable label when the column is unknown", () => {
  assert.equal(moduleTitle({ type: "COLUMN", columnCode: "missing" }, navigation), "栏目内容");
  assert.equal(moduleTitle({ type: "LATEST", columnCode: null }, navigation), "最新发布");
  assert.equal(moduleTitle({ type: "FEATURED", columnCode: null }, navigation), "精选");
  assert.equal(moduleTitle({ type: "UNKNOWN", columnCode: null }, navigation), "内容模块");
});

test("moduleAnchorId uses the column code so navigation anchors resolve", () => {
  assert.equal(moduleAnchorId({ type: "COLUMN", columnCode: "tech" }, 0), "module-tech");
});

test("moduleAnchorId keeps a stable id for modules without a column", () => {
  assert.equal(moduleAnchorId({ type: "FEATURED", columnCode: null }, 2), "module-featured-2");
});

test("moduleHref points at the homepage module anchor", () => {
  assert.equal(moduleHref("tech"), "/#module-tech");
});
test("toCardArticle drops fields the card must not render or serialize", () => {
  const summary: PublicArticleSummary = {
    slug: "small-garden",
    title: "小小花园",
    summary: "在阳台留一方绿意。",
    columnCode: "garden",
    tags: [{ id: 1, name: "花园时光" }],
    publishedAt: "2026-11-24T11:02:21.905646Z",
    views: 42,
    accessPolicy: "FREE",
    coverMediaUrl: "https://localhost:8081/uploads/cover.jpg",
    banner: true,
  };

  const card = toCardArticle(summary);

  assert.deepEqual(Object.keys(card).sort(), [
    "accessPolicy",
    "columnCode",
    "coverMediaUrl",
    "publishedAt",
    "slug",
    "summary",
    "tags",
    "title",
  ]);
  assert.equal("views" in card, false);
  assert.equal("banner" in card, false);
});

test("buildHomepageView prioritizes the banner and serializes only card fields", () => {
  const articles: PublicArticleSummary[] = [
    {
      slug: "regular",
      title: "普通精选",
      summary: "普通",
      columnCode: "tech",
      tags: [],
      publishedAt: "2026-11-20T00:00:00Z",
      views: 9,
      accessPolicy: "FREE",
      coverMediaUrl: null,
    },
    {
      slug: "banner",
      title: "主推文章",
      summary: "主推",
      columnCode: "ai",
      tags: [],
      publishedAt: "2026-11-19T00:00:00Z",
      views: 12,
      accessPolicy: "FREE",
      coverMediaUrl: null,
      banner: true,
    },
  ];
  const modules: HomepageModule[] = [
    { type: "FEATURED", columnCode: null, includeChildren: false, items: articles },
    { type: "LATEST", columnCode: null, includeChildren: false, items: [articles[1]] },
    { type: "COLUMN", columnCode: "tech", includeChildren: true, items: [articles[0]] },
  ];

  const view = buildHomepageView(modules, navigation);

  assert.equal(view.featuredArticle?.slug, "banner");
  assert.equal(view.featuredArticle?.columnLabel, "人工智能");
  assert.equal(view.feedArticles.length, 2);
  assert.equal(view.articleCount, 2);
  assert.equal(view.topics[0]?.name, "技术前沿");
  assert.equal("views" in (view.featuredArticle ?? {}), false);
  assert.equal("banner" in (view.featuredArticle ?? {}), false);
});
