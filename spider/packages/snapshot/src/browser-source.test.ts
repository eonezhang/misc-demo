import { describe, expect, it } from "vitest";

import { type BrowserContextLike, browserSource } from "@/browser-source";

/** 假的 Playwright 页面：记录调用顺序；evaluate 不真执行（node 里没有 document）。 */
const pageOf = (html: string, pageTitle = "") => {
  const calls: string[] = [];
  return {
    calls,
    async goto() {
      calls.push("goto");
    },
    async content() {
      calls.push("content");
      return html;
    },
    url: () => "https://example.com/final",
    async close() {
      calls.push("close");
    },
    async evaluate<T, A = void>(_script: (arg: A) => T, _arg?: A): Promise<T> {
      // 不真执行：pruneDocument / titleOfDocument 跑在浏览器里，node 没有 document
      calls.push("evaluate");
      return pageTitle as T;
    },
    async waitForLoadState() {
      calls.push("waitForLoadState");
    },
  };
};

const contextOf = (page: ReturnType<typeof pageOf>): BrowserContextLike => ({
  async newPage() {
    return page;
  },
  async close() {},
});

describe("browserSource", () => {
  it("scrolls and prunes before reading the html", async () => {
    const page = pageOf("<html><body><p>body</p></body></html>", "Doc Title");
    const source = browserSource(contextOf(page));

    const result = await source.capture("https://example.com/a");

    // 滚动（懒加载）-> 清理 -> 读标题 -> 读 HTML；顺序错了拿到的是占位图或没清过的 DOM
    expect(page.calls).toEqual([
      "goto",
      "evaluate", // scrollThrough
      "waitForLoadState",
      "evaluate", // pruneDocument
      "evaluate", // titleOfDocument
      "content",
      "close",
    ]);
    expect(result.url).toBe("https://example.com/final");
    expect(result.title).toBe("Doc Title");
  });

  it("can be told to keep the raw DOM and skip scrolling", async () => {
    const page = pageOf("<html><body></body></html>");
    const source = browserSource(contextOf(page), { prune: false, scroll: false });

    await source.capture("https://example.com/a");

    expect(page.calls).toEqual(["goto", "evaluate", "content", "close"]);
  });

  it("uses the extract result instead of the whole page", async () => {
    const page = pageOf("<html><body><p>whole page</p></body></html>", "T");
    const source = browserSource(contextOf(page), {
      extract: async () => "<p>just the article</p>",
    });

    const result = await source.capture("https://example.com/a");

    expect(result.html).toBe("<p>just the article</p>");
    expect(page.calls).not.toContain("content");
  });

  it("fails loudly when extract returns nothing", async () => {
    const page = pageOf("<html><body></body></html>");
    const source = browserSource(contextOf(page), { extract: async () => "   " });

    // 不能静默写一个空文件
    await expect(source.capture("https://example.com/a")).rejects.toMatchObject({ kind: "CONVERT" });
  });

  it("always closes the page, even when navigation fails", async () => {
    const page = pageOf("");
    page.goto = async () => {
      throw new Error("net::ERR_NAME_NOT_RESOLVED");
    };
    const source = browserSource(contextOf(page));

    await expect(source.capture("https://example.com/a")).rejects.toMatchObject({ kind: "FETCH" });
    expect(page.calls).toContain("close");
  });
});

