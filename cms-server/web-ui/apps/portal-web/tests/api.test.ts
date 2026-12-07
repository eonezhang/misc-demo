import assert from "node:assert/strict";
import test from "node:test";

import {
  createPublicApi,
  isNotFound,
  PublicApiError,
  type PublicFetch,
  type PublicFetchInit,
} from "@/lib/api";

const BASE_URL = "http://api.test";

type RecordedCall = { url: string; init: PublicFetchInit };

function recordingFetch(body: unknown, status = 200) {
  const calls: RecordedCall[] = [];
  const fetchImpl: PublicFetch = async (url, init) => {
    calls.push({ url, init });
    return new Response(JSON.stringify(body), {
      status,
      headers: { "content-type": "application/json" },
    });
  };
  return { calls, fetchImpl };
}

const siteConfigBody = {
  siteCode: "huatian",
  values: {},
  configured: {},
};

test("getSiteConfig reads the config endpoint with site-scoped page caching", async () => {
  const { calls, fetchImpl } = recordingFetch(siteConfigBody);

  const config = await createPublicApi({ baseUrl: BASE_URL, fetchImpl }).getSiteConfig("huatian");

  assert.deepEqual(config, siteConfigBody);
  assert.equal(calls.length, 1);
  assert.equal(calls[0]?.url, "http://api.test/api/public/sites/huatian/config");
  assert.equal(calls[0]?.init.next?.revalidate, 300);
  assert.deepEqual(calls[0]?.init.next?.tags, ["site:huatian"]);
});

test("a trailing slash on the base URL does not double up the path", async () => {
  const { calls, fetchImpl } = recordingFetch([]);

  await createPublicApi({ baseUrl: "http://api.test///", fetchImpl }).getNavigation("demo-news");

  assert.equal(calls[0]?.url, "http://api.test/api/public/sites/demo-news/navigation");
});

test("getArticle tags the request by site and article", async () => {
  const { calls, fetchImpl } = recordingFetch({ slug: "spring" });

  await createPublicApi({ baseUrl: BASE_URL, fetchImpl }).getArticle("huatian", "spring");

  assert.equal(calls[0]?.url, "http://api.test/api/public/sites/huatian/articles/spring");
  assert.equal(calls[0]?.init.next?.revalidate, 300);
  assert.deepEqual(calls[0]?.init.next?.tags, ["site:huatian", "article:huatian:spring"]);
});

test("listArticles pages with the sitemap cache window", async () => {
  const page = { items: [], total: 120, page: 2, size: 50, totalPages: 3 };
  const { calls, fetchImpl } = recordingFetch(page);

  const result = await createPublicApi({ baseUrl: BASE_URL, fetchImpl }).listArticles("huatian", {
    page: 2,
    size: 50,
  });

  assert.deepEqual(result, page);
  assert.equal(
    calls[0]?.url,
    "http://api.test/api/public/sites/huatian/articles?page=2&size=50&sort=-publishedAt",
  );
  assert.equal(calls[0]?.init.next?.revalidate, 600);
  assert.deepEqual(calls[0]?.init.next?.tags, ["site:huatian"]);
});

test("getTopic encodes the slug and tags the request by site and topic", async () => {
  const { calls, fetchImpl } = recordingFetch({ slug: "spring launch" });

  await createPublicApi({ baseUrl: BASE_URL, fetchImpl }).getTopic("huatian", "spring launch");

  assert.equal(calls[0]?.url, "http://api.test/api/public/sites/huatian/topics/spring%20launch");
  assert.equal(calls[0]?.init.next?.revalidate, 300);
  assert.deepEqual(calls[0]?.init.next?.tags, ["site:huatian", "topic:huatian:spring launch"]);
});

test("listTopics pages with the sitemap cache window", async () => {
  const page = { items: [], total: 120, page: 2, size: 50, totalPages: 3 };
  const { calls, fetchImpl } = recordingFetch(page);

  const result = await createPublicApi({ baseUrl: BASE_URL, fetchImpl }).listTopics("huatian", {
    page: 2,
    size: 50,
  });

  assert.deepEqual(result, page);
  assert.equal(calls[0]?.url, "http://api.test/api/public/sites/huatian/topics?page=2&size=50");
  assert.equal(calls[0]?.init.next?.revalidate, 600);
  assert.deepEqual(calls[0]?.init.next?.tags, ["site:huatian"]);
});

test("a 404 response becomes a PublicApiError reported as not found", async () => {
  const { calls, fetchImpl } = recordingFetch({ message: "missing" }, 404);

  const error = await createPublicApi({ baseUrl: BASE_URL, fetchImpl })
    .getArticle("huatian", "gone")
    .then(
      () => null,
      (reason: unknown) => reason,
    );

  assert.ok(error instanceof PublicApiError);
  assert.equal(error.status, 404);
  assert.equal(error.url, calls[0]?.url);
  assert.match(error.message, /404/);
  assert.equal(isNotFound(error), true);
});

test("other non-2xx responses fail but are not reported as not found", async () => {
  const { fetchImpl } = recordingFetch({ message: "boom" }, 503);

  const error = await createPublicApi({ baseUrl: BASE_URL, fetchImpl })
    .getHomepage("huatian")
    .then(
      () => null,
      (reason: unknown) => reason,
    );

  assert.ok(error instanceof PublicApiError);
  assert.equal(error.status, 503);
  assert.equal(isNotFound(error), false);
});

test("network failures are wrapped with the request URL and the original cause", async () => {
  const failure = new TypeError("fetch failed");
  const fetchImpl: PublicFetch = async () => {
    throw failure;
  };

  const error = await createPublicApi({ baseUrl: BASE_URL, fetchImpl })
    .getNavigation("huatian")
    .then(
      () => null,
      (reason: unknown) => reason,
    );

  assert.ok(error instanceof PublicApiError);
  assert.equal(error.status, 0);
  assert.equal(error.url, "http://api.test/api/public/sites/huatian/navigation");
  assert.equal(error.cause, failure);
  assert.equal(isNotFound(error), false);
});

test("the abort signal times out a hanging request", async () => {
  const fetchImpl: PublicFetch = (_url, init) =>
    new Promise((_resolve, reject) => {
      init.signal?.addEventListener("abort", () => reject(init.signal?.reason));
    });

  const error = await createPublicApi({ baseUrl: BASE_URL, fetchImpl, timeoutMs: 20 })
    .getSiteConfig("huatian")
    .then(
      () => null,
      (reason: unknown) => reason,
    );

  assert.ok(error instanceof PublicApiError);
  assert.equal(error.status, 0);
  assert.equal(error.url, "http://api.test/api/public/sites/huatian/config");
});

test("isNotFound ignores values that are not PublicApiError instances", () => {
  assert.equal(isNotFound(new Error("404")), false);
  assert.equal(isNotFound(undefined), false);
  assert.equal(isNotFound({ status: 404 }), false);
});
