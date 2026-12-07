/**
 * 公开 API 的服务端客户端。
 *
 * 基址只来自服务端环境变量 PORTAL_API_BASE_URL，不注入浏览器 bundle；
 * 本模块只允许被 Server Component / Route Handler / proxy 引用。
 * 每次请求都带上 next.revalidate 与缓存标签，页面本身因此不需要读请求头。
 */

import type {
  NavigationNode,
  PageResponse,
  PublicArticleDetail,
  PublicArticleSummary,
  PublicHomepageResponse,
  PublicSiteConfigResponse,
  PublicTopicSummary,
  PublicTopicView,
} from "@/lib/types";
import { withoutTrailingSlashes } from "@/lib/url";

const DEFAULT_TIMEOUT_MS = 5_000;
/** 没有拿到 HTTP 响应（网络失败或超时）时使用的状态码。 */
const NO_HTTP_RESPONSE = 0;
const PAGE_REVALIDATE_SECONDS = 300;
const SITEMAP_REVALIDATE_SECONDS = 600;

export type PublicFetchInit = RequestInit & {
  next?: {
    revalidate?: number;
    tags?: string[];
  };
};

export type PublicFetch = (url: string, init: PublicFetchInit) => Promise<Response>;

/**
 * 非 2xx、网络失败与超时都收敛成这个错误；status 为 0 表示请求没有拿到 HTTP 响应。
 * 页面层用 isNotFound 把 404 映射成 notFound()，其余错误继续抛。
 */
export class PublicApiError extends Error {
  readonly status: number;
  readonly url: string;

  constructor(status: number, url: string, options?: ErrorOptions) {
    const reason = status === NO_HTTP_RESPONSE ? "网络错误或超时" : String(status);
    super("公开 API 请求失败（" + reason + "）：" + url, options);
    this.name = "PublicApiError";
    this.status = status;
    this.url = url;
  }
}

export function isNotFound(error: unknown): boolean {
  return error instanceof PublicApiError && error.status === 404;
}

type PublicApiOptions = {
  baseUrl: string;
  fetchImpl?: PublicFetch;
  timeoutMs?: number;
};

function sitePath(siteCode: string): string {
  return "/api/public/sites/" + encodeURIComponent(siteCode);
}

export function createPublicApi(options: PublicApiOptions) {
  const root = withoutTrailingSlashes(options.baseUrl);
  const fetchImpl = options.fetchImpl ?? fetch;
  const timeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;

  async function readJson<T>(path: string, revalidate: number, tags: string[]): Promise<T> {
    const url = root + path;
    let response: Response;
    try {
      response = await fetchImpl(url, {
        headers: { accept: "application/json" },
        signal: AbortSignal.timeout(timeoutMs),
        next: { revalidate, tags },
      });
    } catch (cause) {
      throw new PublicApiError(NO_HTTP_RESPONSE, url, { cause });
    }

    if (!response.ok) {
      throw new PublicApiError(response.status, url);
    }

    try {
      return (await response.json()) as T;
    } catch (cause) {
      throw new PublicApiError(502, url, { cause });
    }
  }

  return {
    getSiteConfig(siteCode: string): Promise<PublicSiteConfigResponse> {
      return readJson<PublicSiteConfigResponse>(
        sitePath(siteCode) + "/config",
        PAGE_REVALIDATE_SECONDS,
        ["site:" + siteCode],
      );
    },

    getNavigation(siteCode: string): Promise<NavigationNode[]> {
      return readJson<NavigationNode[]>(
        sitePath(siteCode) + "/navigation",
        PAGE_REVALIDATE_SECONDS,
        ["site:" + siteCode],
      );
    },

    getHomepage(siteCode: string): Promise<PublicHomepageResponse> {
      return readJson<PublicHomepageResponse>(
        sitePath(siteCode) + "/homepage",
        PAGE_REVALIDATE_SECONDS,
        ["site:" + siteCode],
      );
    },

    getArticle(siteCode: string, slug: string): Promise<PublicArticleDetail> {
      return readJson<PublicArticleDetail>(
        sitePath(siteCode) + "/articles/" + encodeURIComponent(slug),
        PAGE_REVALIDATE_SECONDS,
        ["site:" + siteCode, "article:" + siteCode + ":" + slug],
      );
    },

    listArticles(
      siteCode: string,
      { page = 0, size = 20 }: { page?: number; size?: number } = {},
    ): Promise<PageResponse<PublicArticleSummary>> {
      const query = new URLSearchParams({
        page: String(page),
        size: String(size),
        sort: "-publishedAt",
      });
      return readJson<PageResponse<PublicArticleSummary>>(
        sitePath(siteCode) + "/articles?" + query.toString(),
        SITEMAP_REVALIDATE_SECONDS,
        ["site:" + siteCode],
      );
    },
    getTopic(siteCode: string, slug: string): Promise<PublicTopicView> {
      return readJson<PublicTopicView>(
        sitePath(siteCode) + "/topics/" + encodeURIComponent(slug),
        PAGE_REVALIDATE_SECONDS,
        ["site:" + siteCode, "topic:" + siteCode + ":" + slug],
      );
    },

    listTopics(
      siteCode: string,
      { page = 0, size = 20 }: { page?: number; size?: number } = {},
    ): Promise<PageResponse<PublicTopicSummary>> {
      const query = new URLSearchParams({ page: String(page), size: String(size) });
      return readJson<PageResponse<PublicTopicSummary>>(
        sitePath(siteCode) + "/topics?" + query.toString(),
        SITEMAP_REVALIDATE_SECONDS,
        ["site:" + siteCode],
      );
    },
  };
}

export type PublicApi = ReturnType<typeof createPublicApi>;

function requireBaseUrl(): string {
  const baseUrl = process.env.PORTAL_API_BASE_URL;
  if (!baseUrl) {
    throw new Error("PORTAL_API_BASE_URL 未配置，静态 SEO 前台无法读取公开 API");
  }
  return baseUrl;
}

let applicationApi: PublicApi | undefined;

function applicationClient(): PublicApi {
  applicationApi ??= createPublicApi({ baseUrl: requireBaseUrl() });
  return applicationApi;
}

export function getSiteConfig(siteCode: string): Promise<PublicSiteConfigResponse> {
  return applicationClient().getSiteConfig(siteCode);
}

export function getNavigation(siteCode: string): Promise<NavigationNode[]> {
  return applicationClient().getNavigation(siteCode);
}

export function getHomepage(siteCode: string): Promise<PublicHomepageResponse> {
  return applicationClient().getHomepage(siteCode);
}

export function getArticle(siteCode: string, slug: string): Promise<PublicArticleDetail> {
  return applicationClient().getArticle(siteCode, slug);
}

export function listArticles(
  siteCode: string,
  options?: { page?: number; size?: number },
): Promise<PageResponse<PublicArticleSummary>> {
  return applicationClient().listArticles(siteCode, options);
}

export function getTopic(siteCode: string, slug: string): Promise<PublicTopicView> {
  return applicationClient().getTopic(siteCode, slug);
}

export function listTopics(
  siteCode: string,
  options?: { page?: number; size?: number },
): Promise<PageResponse<PublicTopicSummary>> {
  return applicationClient().listTopics(siteCode, options);
}
