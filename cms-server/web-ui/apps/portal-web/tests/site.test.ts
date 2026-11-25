import assert from "node:assert/strict";
import test from "node:test";

import {
  isDirectDevPath,
  isLocalDevHost,
  isPublicAssetPath,
  normalizeHost,
  parseSiteMap,
  requireSiteCodes,
  resolveSiteCode,
  siteCodes,
} from "@/lib/site";

const map = parseSiteMap(
  JSON.stringify({
    "huatian.example.test": "huatian",
    "demo-news.example.test": "demo-news",
    "demo-travel.example.test": "demo-travel",
    "shared-one.example.test": "huatian",
  }),
);

test("normalizeHost strips port, lowercases, trims and drops the trailing dot", () => {
  assert.equal(normalizeHost("Huatian.Example.Test:3000"), "huatian.example.test");
  assert.equal(normalizeHost("  HUATIAN.EXAMPLE.TEST  "), "huatian.example.test");
  assert.equal(normalizeHost("huatian.example.test."), "huatian.example.test");
  assert.equal(normalizeHost("huatian.example.test.:443"), "huatian.example.test");
});

test("normalizeHost returns an empty string for missing values", () => {
  assert.equal(normalizeHost(""), "");
  assert.equal(normalizeHost("   "), "");
  assert.equal(normalizeHost(undefined), "");
  assert.equal(normalizeHost(null), "");
});

test("normalizeHost keeps an already-clean host untouched", () => {
  assert.equal(normalizeHost("localhost:3000"), "localhost");
});

test("parseSiteMap normalizes keys and keeps the host to site mapping", () => {
  assert.equal(map["huatian.example.test"], "huatian");
  assert.equal(map["demo-news.example.test"], "demo-news");
  assert.equal(resolveSiteCode("Demo-News.Example.Test:8082", map), "demo-news");
});

test("parseSiteMap normalizes uppercase keys and trailing dots from the environment value", () => {
  const parsed = parseSiteMap('{"Huatian.Example.Test.":"huatian"}');
  assert.equal(parsed["huatian.example.test"], "huatian");
});

test("parseSiteMap drops non-string values instead of breaking the map", () => {
  const parsed = parseSiteMap('{"huatian.example.test":"huatian","bad":42,"blank":""}');
  assert.deepEqual(parsed, { "huatian.example.test": "huatian" });
});

test("parseSiteMap degrades malformed JSON to an empty map with exactly one error log", () => {
  const logs: string[] = [];
  const parsed = parseSiteMap("{not json", (message) => logs.push(message));
  assert.deepEqual(parsed, {});
  assert.equal(logs.length, 1);
});

test("parseSiteMap rejects non-object JSON payloads", () => {
  const logs: string[] = [];
  assert.deepEqual(
    parseSiteMap("[]", (message) => logs.push(message)),
    {},
  );
  assert.deepEqual(
    parseSiteMap("null", (message) => logs.push(message)),
    {},
  );
  assert.equal(logs.length, 2);
});

test("parseSiteMap treats an absent value as an empty map without logging", () => {
  const logs: string[] = [];
  assert.deepEqual(
    parseSiteMap(undefined, (message) => logs.push(message)),
    {},
  );
  assert.deepEqual(
    parseSiteMap("", (message) => logs.push(message)),
    {},
  );
  assert.deepEqual(
    parseSiteMap("   ", (message) => logs.push(message)),
    {},
  );
  assert.equal(logs.length, 0);
});

test("resolveSiteCode returns undefined for unknown and empty hosts", () => {
  assert.equal(resolveSiteCode("unknown.example.test", map), undefined);
  assert.equal(resolveSiteCode("", map), undefined);
});

test("siteCodes lists each site once for static params", () => {
  assert.deepEqual(siteCodes(map), ["demo-news", "demo-travel", "huatian"]);
  assert.deepEqual(siteCodes({}), []);
});

test("requireSiteCodes rejects an empty build-time map", () => {
  assert.throws(() => requireSiteCodes({}), /PORTAL_SITE_MAP/);
  assert.deepEqual(requireSiteCodes(map), ["demo-news", "demo-travel", "huatian"]);
});

test("isLocalDevHost only accepts localhost and 127.0.0.1 with an optional port", () => {
  assert.equal(isLocalDevHost("localhost"), true);
  assert.equal(isLocalDevHost("localhost:3000"), true);
  assert.equal(isLocalDevHost("127.0.0.1:3000"), true);
  assert.equal(isLocalDevHost("localhost.example.test"), false);
  assert.equal(isLocalDevHost("127.0.0.1.example.test"), false);
});

test("isPublicAssetPath lets shared public assets bypass Host rewriting", () => {
  assert.equal(isPublicAssetPath("/assets/images/thumb-tech-1794800697.svg"), true);
  assert.equal(isPublicAssetPath("/assets/images/thumb-culture-1794800697.svg"), true);
  assert.equal(isPublicAssetPath("/favicon.ico"), true);
});

test("isPublicAssetPath leaves site pages and lookalike prefixes to the rewrite", () => {
  assert.equal(isPublicAssetPath("/"), false);
  assert.equal(isPublicAssetPath("/assets"), false);
  assert.equal(isPublicAssetPath("/assetsx/images/thumb.svg"), false);
  assert.equal(isPublicAssetPath("/huatian/assets/images/thumb.svg"), false);
  assert.equal(isPublicAssetPath("/articles/spring"), false);
  assert.equal(isPublicAssetPath("/sitemap.xml"), false);
});

test("isDirectDevPath accepts a known site code as the first path segment", () => {
  assert.equal(isDirectDevPath("/huatian", map), true);
  assert.equal(isDirectDevPath("/huatian/", map), true);
  assert.equal(isDirectDevPath("/huatian/articles/spring", map), true);
  assert.equal(isDirectDevPath("/huatianish", map), false);
  assert.equal(isDirectDevPath("/unknown", map), false);
  assert.equal(isDirectDevPath("/", map), false);
});
