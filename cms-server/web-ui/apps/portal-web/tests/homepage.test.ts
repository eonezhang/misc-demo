import assert from "node:assert/strict";
import test from "node:test";

import { moduleAnchorId, moduleHref, moduleTitle } from "../lib/homepage";
import type { NavigationNode } from "../lib/types";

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
