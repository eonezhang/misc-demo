import assert from "node:assert/strict";
import test from "node:test";

import { articlePath, formatPublishedAt } from "@/lib/format";
import { articleFallbackImage, resolveArticleCoverSource } from "@/lib/imageFallback";

test("formatPublishedAt formats an ISO publication timestamp for readers", () => {
  assert.equal(formatPublishedAt("2026-11-24T04:00:00Z", "short"), "2026年11月24日");
  assert.equal(formatPublishedAt("2026-11-24T04:00:00Z", "long"), "2026年11月24日");
});

test("formatPublishedAt renders nothing when publication time is absent", () => {
  assert.equal(formatPublishedAt(null, "short"), "");
  assert.equal(formatPublishedAt(undefined, "long"), "");
  assert.equal(formatPublishedAt("", "short"), "");
});

test("articlePath builds a site-root article URL", () => {
  assert.equal(articlePath("hello-world"), "/articles/hello-world");
});

test("articlePath encodes the slug so links, canonical URLs and the sitemap agree", () => {
  assert.equal(articlePath("spring launch"), "/articles/spring%20launch");
  assert.equal(articlePath("a/b&c"), "/articles/a%2Fb%26c");
});

test("articleFallbackImage defaults to the culture placeholder", () => {
  assert.equal(articleFallbackImage(), "/assets/images/thumb-culture-1794800697.svg");
  assert.equal(articleFallbackImage(null), "/assets/images/thumb-culture-1794800697.svg");
  assert.equal(articleFallbackImage("未知栏目"), "/assets/images/thumb-culture-1794800697.svg");
});

test("articleFallbackImage matches column names to placeholders", () => {
  assert.equal(articleFallbackImage("科技"), "/assets/images/thumb-tech-1794800697.svg");
  assert.equal(articleFallbackImage("科技观察"), "/assets/images/thumb-tech-1794800697.svg");
  assert.equal(articleFallbackImage("Culture"), "/assets/images/thumb-culture-1794800697.svg");
  assert.equal(articleFallbackImage("生活方式"), "/assets/images/thumb-life-1794800697.svg");
  assert.equal(articleFallbackImage("城市漫游"), "/assets/images/thumb-travel-1794800697.svg");
  assert.equal(articleFallbackImage("Travel"), "/assets/images/thumb-travel-1794800697.svg");
});

test("resolveArticleCoverSource always yields a renderable image for cards", () => {
  assert.equal(resolveArticleCoverSource(null, "tech"), "/assets/images/thumb-tech-1794800697.svg");
  assert.equal(
    resolveArticleCoverSource("   ", "生活"),
    "/assets/images/thumb-life-1794800697.svg",
  );
  assert.equal(
    resolveArticleCoverSource(" https://media.test/cover.jpg ", "tech"),
    "https://media.test/cover.jpg",
  );
});
