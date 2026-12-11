import { SnapshotError, SnapshotErrorKind } from "@/errors";
import type { AssetFetcher } from "@/save";
import type { PageSnapshot, PageSource } from "@/page-source";

export interface HttpCaptureOptions {
  /** 请求头，用于伪造 UA 等；浏览器抓取时由浏览器自己带。 */
  headers?: Record<string, string>;
  timeoutMs?: number;
  fetch?: typeof fetch;
}

/**
 * 直接 HTTP 抓取。不需要登录、不要 JS 渲染的静态页用它，比开浏览器快一个数量级。
 * 抓不到登录后的内容和前端渲染的内容，那种场景换浏览器来源。
 */
export const httpSource = (options: HttpCaptureOptions = {}): PageSource & AssetFetcher => {
  const doFetch = options.fetch ?? fetch;
  const timeoutMs = options.timeoutMs ?? 20_000;

  const send = async (url: string): Promise<Response> => {
    try {
      return await doFetch(url, {
        headers: options.headers,
        redirect: "follow",
        signal: AbortSignal.timeout(timeoutMs),
      });
    } catch (cause) {
      throw new SnapshotError(SnapshotErrorKind.FETCH, `请求失败：${messageOf(cause)}`, url, { cause });
    }
  };

  return {
    async capture(url) {
      const response = await send(url);
      if (!response.ok) {
        throw new SnapshotError(SnapshotErrorKind.FETCH, `HTTP ${response.status}`, url);
      }
      const html = await response.text();
      return { url: response.url || url, html } satisfies PageSnapshot;
    },

    async fetchBytes(url) {
      const response = await send(url);
      if (!response.ok) {
        throw new SnapshotError(SnapshotErrorKind.FETCH, `图片下载失败：HTTP ${response.status}`, url);
      }
      return new Uint8Array(await response.arrayBuffer());
    },
  };
};

const messageOf = (cause: unknown): string => (cause instanceof Error ? cause.message : String(cause));