import { mkdtemp, readFile, readdir, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import { afterEach, beforeEach, describe, expect, it } from "vitest";

import { saveSnapshot } from "@/save";
import { SnapshotError, SnapshotErrorKind } from "@/errors";
import { type PageSource, snapshotPage } from "@/index";

let dir: string;
beforeEach(async () => {
  dir = await mkdtemp(path.join(tmpdir(), "snapshot-"));
});
afterEach(async () => {
  await rm(dir, { recursive: true, force: true });
});

/** 假的图片来源：按地址返回固定字节，指定地址抛错。 */
const fetcherOf = (files: Record<string, string>, broken: string[] = []) => ({
  calls: [] as string[],
  async fetchBytes(url: string) {
    this.calls.push(url);
    if (broken.includes(url)) throw new Error("boom");
    return new TextEncoder().encode(files[url] ?? "");
  },
});

const pageOf = (html: string, url = "https://example.com/post"): PageSource => ({
  async capture() {
    return { url, html };
  },
});

describe("saveSnapshot", () => {
  it("writes the markdown and the images", async () => {
    const fetcher = fetcherOf({ "https://e.com/a.png": "PNG" });
    const result = await saveSnapshot({
      target: { dir, fileName: "post.md" },
      markdown: "# Hi",
      assets: [{ url: "https://e.com/a.png", localPath: "assets/a.png" }],
      fetcher,
    });

    expect(await readFile(path.join(dir, "post.md"), "utf8")).toBe("# Hi");
    expect(await readFile(path.join(dir, "assets/a.png"), "utf8")).toBe("PNG");
    expect(result.savedAssets).toHaveLength(1);
    expect(result.failedAssets).toHaveLength(0);
  });

  it("records a failed image without failing the whole snapshot", async () => {
    const fetcher = fetcherOf({}, ["https://e.com/broken.png"]);
    const result = await saveSnapshot({
      target: { dir, fileName: "post.md" },
      markdown: "body",
      assets: [{ url: "https://e.com/broken.png", localPath: "assets/broken.png" }],
      fetcher,
    });

    expect(result.savedAssets).toHaveLength(0);
    expect(result.failedAssets).toEqual([{ url: "https://e.com/broken.png", reason: "boom" }]);
    // markdown 仍然写出来了
    expect(await readFile(path.join(dir, "post.md"), "utf8")).toBe("body");
  });

  it("wraps a write failure as an IO error", async () => {
    const result = saveSnapshot({
      target: { dir: path.join(dir, "missing", "\0bad"), fileName: "x.md" },
      markdown: "x",
      assets: [],
      fetcher: fetcherOf({}),
    });
    await expect(result).rejects.toBeInstanceOf(SnapshotError);
    await expect(result).rejects.toMatchObject({ kind: SnapshotErrorKind.IO });
  });

  it("honours a custom asset dir", async () => {
    await saveSnapshot({
      target: { dir, fileName: "p.md", assetDir: "img" },
      markdown: "x",
      assets: [],
      fetcher: fetcherOf({}),
    });
    const entries = await readdir(dir);
    expect(entries).toContain("img");
  });

  it("keeps the raw html next to the markdown when given", async () => {
    const result = await saveSnapshot({
      target: { dir, fileName: "p.md" },
      html: "<p>raw</p>",
      markdown: "raw",
      assets: [],
      fetcher: fetcherOf({}),
    });

    expect(result.htmlPath).toBe(path.join(dir, "p.html"));
    expect(await readFile(path.join(dir, "p.html"), "utf8")).toBe("<p>raw</p>");
  });

  it("writes no html file unless asked", async () => {
    const result = await saveSnapshot({
      target: { dir, fileName: "q.md" },
      markdown: "x",
      assets: [],
      fetcher: fetcherOf({}),
    });
    expect(result.htmlPath).toBeUndefined();
    expect(await readdir(dir)).not.toContain("q.html");
  });
});

describe("snapshotPage", () => {
  it("runs capture, rewrite, convert and save end to end", async () => {
    const html = `<html><head><title>My Post</title></head>
      <body><h1>My Post</h1><p>hi</p><img src="/pic.png"></body></html>`;
    const fetcher = fetcherOf({ "https://example.com/pic.png": "PNG" });

    const result = await snapshotPage({
      url: "https://example.com/post",
      source: pageOf(html),
      assets: fetcher,
      target: { dir },
    });

    expect(result.title).toBe("My Post");
    expect(result.markdownPath).toBe(path.join(dir, "My Post.md"));
    const md = await readFile(result.markdownPath, "utf8");
    expect(md).toContain("# My Post");
    expect(md).toContain("![");
    expect(md).not.toContain("https://example.com/pic.png");
    expect(result.savedAssets).toHaveLength(1);
  });

  it("uses the title the source reports, so a fragment still names the file right", async () => {
    // extract 截出来的片段里没有 <title>，标题只能靠来源传
    const fragment = `<div><p>article only</p></div>`;
    const result = await snapshotPage({
      url: "https://mp.weixin.qq.com/s/abc",
      source: { capture: async () => ({ url: "https://mp.weixin.qq.com/s/abc", html: fragment, title: "真标题" }) },
      assets: fetcherOf({}),
      target: { dir },
    });

    expect(result.title).toBe("真标题");
    expect(path.basename(result.markdownPath)).toBe("真标题.md");
  });

  it("saves the rewritten html by default so images resolve on their own", async () => {
    const html = `<html><head><title>P</title></head><body><img src="/pic.png"></body></html>`;
    const result = await snapshotPage({
      url: "https://example.com/post",
      source: pageOf(html),
      assets: fetcherOf({ "https://example.com/pic.png": "PNG" }),
      target: { dir },
    });

    expect(result.htmlPath).toBe(path.join(dir, "P.html"));
    const saved = await readFile(result.htmlPath!, "utf8");
    // 存的是改写后的 HTML：src 已指向本地 assets，没保留远程地址
    expect(saved).toContain("src=\"assets/");
    expect(saved).not.toContain("https://example.com/pic.png");
  });

  it("can skip the html file", async () => {
    const result = await snapshotPage({
      url: "https://example.com/x",
      source: pageOf("<title>T</title>"),
      assets: fetcherOf({}),
      target: { dir },
      saveHtml: false,
    });
    expect(result.htmlPath).toBeUndefined();
  });

  it("falls back to the host when the page has no title", async () => {
    const result = await snapshotPage({
      url: "https://example.com/x",
      source: pageOf("<p>no title</p>"),
      assets: fetcherOf({}),
      target: { dir },
    });
    expect(result.title).toBe("example.com");
    expect(path.basename(result.markdownPath)).toBe("example.com.md");
  });

  it("strips characters the filesystem rejects", async () => {
    const result = await snapshotPage({
      url: "https://example.com/x",
      source: pageOf("<title>a/b:c*d?e</title>"),
      assets: fetcherOf({}),
      target: { dir },
    });
    expect(path.basename(result.markdownPath)).toBe("a b c d e.md");
  });

  it("lets the caller pin the file name", async () => {
    const result = await snapshotPage({
      url: "https://example.com/x",
      source: pageOf("<title>ignored</title>"),
      assets: fetcherOf({}),
      target: { dir, fileName: "fixed.md" },
    });
    expect(path.basename(result.markdownPath)).toBe("fixed.md");
  });

  it("can skip the generated heading", async () => {
    const result = await snapshotPage({
      url: "https://example.com/x",
      source: pageOf("<html><head><title>T</title></head><body><p>body</p></body></html>"),
      assets: fetcherOf({}),
      target: { dir },
      heading: false,
    });
    expect(await readFile(result.markdownPath, "utf8")).toBe("body");
  });

  it("does not let the head leak into the body", async () => {
    const result = await snapshotPage({
      url: "https://example.com/x",
      source: pageOf(
        "<html><head><title>Real Title</title><style>p{color:red}</style></head><body><p>body</p></body></html>",
      ),
      assets: fetcherOf({}),
      target: { dir },
    });
    const md = await readFile(result.markdownPath, "utf8");
    // 标题只出现在生成的那一行，head 里的 style 不进正文
    expect(md).toBe("# Real Title\n\nbody");
  });
});