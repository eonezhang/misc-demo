import assert from "node:assert/strict";
import test from "node:test";

import { resolveArticleBody } from "../lib/articleView";

test("a readable article renders bodyHtml as the full body", () => {
  const body = resolveArticleBody({
    accessPolicy: "FREE",
    bodyHtml: "<p>正文段落</p>",
    preview: "摘要",
    summary: "摘要",
  });

  assert.deepEqual(body, { kind: "full", html: "<p>正文段落</p>" });
});

test("a masked subscribed article carries the preview and a neutral notice, never a body", () => {
  const body = resolveArticleBody({
    accessPolicy: "SUBSCRIBED",
    preview: "摘要预览",
    summary: "摘要预览",
  });

  assert.equal(body.kind, "restricted");
  assert.equal("html" in body, false);
  if (body.kind === "restricted") {
    assert.equal(body.preview, "摘要预览");
    assert.equal(body.notice, "本文正文仅对订阅读者开放。");
  }
});

test("bodyMarkdown alone never becomes the rendered body", () => {
  const body = resolveArticleBody({
    accessPolicy: "FREE",
    bodyMarkdown: "# 标题",
    preview: "摘要预览",
    summary: "摘要预览",
  });

  assert.equal(body.kind, "restricted");
  assert.equal("html" in body, false);
});

test("blank and whitespace-only bodyHtml are treated as absent", () => {
  for (const bodyHtml of ["", "   ", "\n\t"]) {
    const body = resolveArticleBody({
      accessPolicy: "FREE",
      bodyHtml,
      preview: "摘要",
      summary: "摘要",
    });
    assert.equal(body.kind, "restricted");
    assert.equal("html" in body, false);
  }
});

test("a free article without bodyHtml shows a neutral unavailable notice", () => {
  const body = resolveArticleBody({ accessPolicy: "FREE", preview: "摘要", summary: "摘要" });

  assert.equal(body.kind, "restricted");
  if (body.kind === "restricted") {
    assert.equal(body.notice, "本文暂无可展示的正文。");
  }
});

test("the restricted preview falls back to the summary", () => {
  const body = resolveArticleBody({ accessPolicy: "SUBSCRIBED", preview: null, summary: "仅摘要" });

  assert.equal(body.kind, "restricted");
  if (body.kind === "restricted") {
    assert.equal(body.preview, "仅摘要");
  }
});
