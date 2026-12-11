import { SnapshotError, SnapshotErrorKind } from "@/errors";
import type { AssetFetcher } from "@/save";
import type { PageSnapshot, PageSource } from "@/page-source";

/**
 * 只要满足这几个成员就能当浏览器上下文传进来（Playwright / cloakbrowser 的
 * BrowserContext 都满足）。不 import playwright，是为了让本包不绑定具体浏览器库。
 */
export interface BrowserContextLike {
  newPage(): Promise<BrowserPageLike>;
  close(): Promise<void>;
}

/** Playwright 的 APIRequestContext：会自动带上 context 的 cookie。 */
export interface BrowserRequestLike {
  get(url: string): Promise<{ ok(): boolean; status(): number; body(): Promise<Uint8Array> }>;
}

export interface BrowserPageLike {
  goto(url: string, options?: { waitUntil?: "load" | "domcontentloaded" | "networkidle" }): Promise<unknown>;
  content(): Promise<string>;
  url(): string;
  close(): Promise<void>;
  /**
   * Playwright 的 page.evaluate：在页面里跑一段自包含的函数。
   * 第二个参数会一并序列化进去，用于把选择器之类的值传给页面。
   */
  evaluate<T, A = void>(script: (arg: A) => T, arg?: A): Promise<T>;
  /** Playwright 的 page.waitForLoadState：等网络静下来。 */
  waitForLoadState?(state?: "load" | "domcontentloaded" | "networkidle"): Promise<void>;
}

export interface BrowserCaptureOptions {
  /** 等待策略。懒加载页面用 networkidle 更稳，但慢；默认 domcontentloaded。 */
  waitUntil?: "load" | "domcontentloaded" | "networkidle";
  /** 抓取前注入的脚本，例如点掉弹窗、展开正文。 */
  prepare?: (page: BrowserPageLike) => Promise<void>;
  /**
   * 抓取前清掉脚本、样式和不可见元素，默认开。
   * 关掉只在需要原始 DOM 存档时有用，转换出来的 markdown 会混进 JS 源码。
   */
  prune?: boolean;
  /**
   * 先滚到底再抓，默认开。
   * 懒加载的图只有在进入视口后 JS 才把真地址写进 src，不滚就只会抓到 1x1 占位图。
   */
  scroll?: boolean;
  /**
   * 只取页面的一部分作为结果，不传就是整页。在 prune 之后调用，
   * 所以拿到的 DOM 已经没有脚本和不可见元素。
   *
   * 例子：`(page) => page.evaluate(() => document.querySelector("#js_content")?.innerHTML ?? "")`
   */
  extract?: (page: BrowserPageLike) => Promise<string>;
}

/**
 * 用浏览器抓页面。能拿到登录态和 JS 渲染后的内容，代价是慢。
 * 上下文由调用方创建和关闭：登录态、代理、profile 都属于调用方的关注点。
 */
export const browserSource = (
  context: BrowserContextLike,
  options: BrowserCaptureOptions = {},
): PageSource => ({
  async capture(url) {
    const page = await context.newPage();
    try {
      await page.goto(url, { waitUntil: options.waitUntil ?? "domcontentloaded" });
      // 先让懒加载把真图填进来，否则拿到的是一堆 1x1 占位符
      if (options.scroll !== false) {
        await page.evaluate(scrollThrough);
        await page.waitForLoadState?.("networkidle").catch(() => {});
      }
      if (options.prepare) await options.prepare(page);
      // 只在浏览器里清得干净：什么是脚本、什么是用户看不见的，只有浏览器知道
      if (options.prune !== false) await page.evaluate(pruneDocument);

      const title = await page.evaluate(titleOfDocument);
      // 截取在 prune 之后：拿到的是清过场的 DOM，不会带脚本
      const html = options.extract ? await options.extract(page) : await page.content();
      if (options.extract && !html.trim()) {
        throw new SnapshotError(SnapshotErrorKind.CONVERT, "extract 没取到内容，选择器可能不匹配", url);
      }
      return { url: page.url() || url, html, title } satisfies PageSnapshot;
    } catch (cause) {
      if (cause instanceof SnapshotError) throw cause;
      throw new SnapshotError(SnapshotErrorKind.FETCH, `浏览器抓取失败：${messageOf(cause)}`, url, { cause });
    } finally {
      await page.close().catch(() => {}); // 关页失败不该盖住真正的错误
    }
  },
});

/**
 * 在页面里执行：读文档标题。整页转换时也能靠它，
 * 但截取片段后 html 里没 <title> 了，只能从这里拿。
 *
 * 这里是自包含函数，不能引用外部变量。
 */
const titleOfDocument = (): string => document.title.replace(/\s+/g, " ").trim();

/**
 * 在页面里执行：逐屏滚到底，把图片的懒加载触发完。
 *
 * 公众号这类站点把真图地址放在 data-src，只有 img 进入视口时 JS 才写进 src；
 * 不滚的话 src 永远是 1x1 透明占位 SVG，转成 markdown 就是一堆没用的 data URI。
 *
 * 这里是自包含函数，不能引用外部变量。
 */
const scrollThrough = async (): Promise<void> => {
  const step = window.innerHeight;
  const total = document.body.scrollHeight;
  for (let y = 0; y < total; y += step) {
    window.scrollTo(0, y);
    await new Promise((done) => setTimeout(done, 200));
  }
  window.scrollTo(0, document.body.scrollHeight);
  // 最后一屏的请求也要给点时间回来
  await new Promise((done) => setTimeout(done, 1000));
};

/**
 * 在页面里执行：摘掉脚本类节点和用户看不见的元素。
 *
 * 必须在浏览器里做，不能等拿到 HTML 后再用正则过滤 —— 公众号这类页面
 * 光内联脚本就有 5MB，`display:none` 的推广位肉眼不可见却照样导出。
 *
 * 这里是自包含函数：Playwright 会把它序列化后发送进页面，引用不到外部变量。
 */
const pruneDocument = (): void => {
  document.querySelectorAll("script,style,noscript,template,canvas,svg,iframe").forEach((el) => el.remove());
  // 从后往前遍历：父节点被删后，子节点还在列表里但已脱离文档，跳过即可
  const all = Array.from(document.body.querySelectorAll("*"));
  for (let i = all.length - 1; i >= 0; i--) {
    const el = all[i]!;
    if (!el.isConnected) continue;
    const style = getComputedStyle(el);
    const rect = el.getBoundingClientRect();
    if (style.display === "none" || style.visibility === "hidden" || (rect.width === 0 && rect.height === 0)) {
      el.remove();
    }
  }
};

const messageOf = (cause: unknown): string => (cause instanceof Error ? cause.message : String(cause));

/**
 * 用浏览器上下文的 cookie 下载图片。需要登录的站点，图片往往也要凭证，
 * 拿没有 cookie 的 fetch 去拿只会得到 401/403。
 *
 * shortcut: 带凭据或 socks 的代理下，context.request 不走代理可能暴露真实 IP；图片场景先接受
 */
export const browserAssets = (context: BrowserRequestLike): AssetFetcher => ({
  async fetchBytes(url) {
    const response = await context.get(url);
    if (!response.ok()) {
      throw new SnapshotError(SnapshotErrorKind.FETCH, `图片下载失败：HTTP ${response.status()}`, url);
    }
    return response.body();
  },
});