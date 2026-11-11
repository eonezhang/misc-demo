import {
  SiteInfo,
  PublicSiteConfig,
  NavigationNode,
  PublicHomepage,
  PageResponse,
  PublicArticleSummary,
  PublicArticleDetail,
} from './types';

export function normalizeMediaUrl(url: string | null | undefined): string | null {
  if (!url) return null;
  // 本地开发代理转换：避免前端直接请求未信任证书的 https://localhost:8081
  if (url.startsWith('https://localhost:8081/uploads/')) {
    return url.replace('https://localhost:8081/uploads/', '/uploads/');
  }
  return url;
}

export function normalizeHtmlMediaUrls(html: string | null | undefined): string | null {
  if (!html) return null;
  return html.replaceAll('https://localhost:8081/uploads/', '/uploads/');
}

async function fetchJson<T>(url: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(url, { signal });
  if (!response.ok) {
    throw new Error(`HTTP Error ${response.status}: ${response.statusText}`);
  }
  return response.json();
}

export const publicApi = {
  // 站点信息
  getSite(siteCode: string, signal?: AbortSignal): Promise<SiteInfo> {
    return fetchJson<SiteInfo>(`/api/public/sites/${siteCode}`, signal);
  },

  // 站点公开配置
  getConfig(siteCode: string, signal?: AbortSignal): Promise<PublicSiteConfig> {
    return fetchJson<PublicSiteConfig>(`/api/public/sites/${siteCode}/config`, signal);
  },

  // 导航栏目树
  getNavigation(siteCode: string, signal?: AbortSignal): Promise<NavigationNode[]> {
    return fetchJson<NavigationNode[]>(`/api/public/sites/${siteCode}/navigation`, signal);
  },

  // 首页版式
  async getHomepage(siteCode: string, signal?: AbortSignal): Promise<PublicHomepage> {
    const data = await fetchJson<PublicHomepage>(`/api/public/sites/${siteCode}/homepage`, signal);
    return {
      ...data,
      modules: (data.modules || []).map(mod => {
        const rawArticles = mod.items || mod.articles || [];
        const normalized = rawArticles.map(art => ({
          ...art,
          coverMediaUrl: normalizeMediaUrl(art.coverMediaUrl),
        }));
        return {
          ...mod,
          items: normalized,
          articles: normalized,
        };
      }),
    };
  },

  // 文章列表（支持多维度检索）
  async getArticles(
    siteCode: string,
    params: {
      columnCode?: string;
      tagSlug?: string;
      q?: string;
      sort?: string;
      page?: number;
      size?: number;
    } = {},
    signal?: AbortSignal
  ): Promise<PageResponse<PublicArticleSummary>> {
    const sp = new URLSearchParams();
    if (params.columnCode) sp.set('columnCode', params.columnCode);
    if (params.tagSlug) sp.set('tagSlug', params.tagSlug);
    if (params.q) sp.set('q', params.q);
    if (params.sort) sp.set('sort', params.sort);
    sp.set('page', String(params.page ?? 0));
    sp.set('size', String(params.size ?? 12));

    let path = `/api/public/sites/${siteCode}/articles`;
    if (params.tagSlug) {
      path = `/api/public/sites/${siteCode}/tags/${encodeURIComponent(params.tagSlug)}/articles`;
    }

    const data = await fetchJson<PageResponse<PublicArticleSummary>>(`${path}?${sp.toString()}`, signal);
    return {
      ...data,
      items: data.items.map(item => ({
        ...item,
        coverMediaUrl: normalizeMediaUrl(item.coverMediaUrl),
      })),
    };
  },

  // 文章详情
  async getArticleDetail(siteCode: string, slug: string, signal?: AbortSignal): Promise<PublicArticleDetail> {
    const data = await fetchJson<PublicArticleDetail>(
      `/api/public/sites/${siteCode}/articles/${encodeURIComponent(slug)}`,
      signal
    );
    return {
      ...data,
      coverMediaUrl: normalizeMediaUrl(data.coverMediaUrl),
      bodyHtml: normalizeHtmlMediaUrls(data.bodyHtml),
    };
  },
};
