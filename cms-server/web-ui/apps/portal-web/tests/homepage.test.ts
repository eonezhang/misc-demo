import assert from "node:assert/strict";
import test from "node:test";

import { moduleAnchorId, moduleHref, moduleTitle, toCardArticle } from "../lib/homepage";
import type { NavigationNode, PublicArticleSummary } from "../lib/types";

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
