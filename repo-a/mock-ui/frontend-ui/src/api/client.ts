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

async function fetchJson<T>(url: string): Promise<T> {
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`HTTP Error ${response.status}: ${response.statusText}`);
  }
  return response.json();
}

export const publicApi = {
  // 站点信息
  getSite(siteCode: string): Promise<SiteInfo> {
    return fetchJson<SiteInfo>(`/api/public/sites/${siteCode}`);
  },

  // 站点公开配置
  getConfig(siteCode: string): Promise<PublicSiteConfig> {
    return fetchJson<PublicSiteConfig>(`/api/public/sites/${siteCode}/config`);
  },

  // 导航栏目树
  getNavigation(siteCode: string): Promise<NavigationNode[]> {
    return fetchJson<NavigationNode[]>(`/api/public/sites/${siteCode}/navigation`);
  },

  // 首页版式
  async getHomepage(siteCode: string): Promise<PublicHomepage> {
    const data = await fetchJson<PublicHomepage>(`/api/public/sites/${siteCode}/homepage`);
    // 媒体地址规范化
    data.modules.forEach(mod => {
      mod.articles.forEach(art => {
        art.coverMediaUrl = normalizeMediaUrl(art.coverMediaUrl);
      });
    });
    return data;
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
    } = {}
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

    const data = await fetchJson<PageResponse<PublicArticleSummary>>(`${path}?${sp.toString()}`);
    data.items.forEach(item => {
      item.coverMediaUrl = normalizeMediaUrl(item.coverMediaUrl);
    });
    return data;
  },

  // 文章详情
  async getArticleDetail(siteCode: string, slug: string): Promise<PublicArticleDetail> {
    const data = await fetchJson<PublicArticleDetail>(
      `/api/public/sites/${siteCode}/articles/${encodeURIComponent(slug)}`
    );
    data.coverMediaUrl = normalizeMediaUrl(data.coverMediaUrl);
    data.bodyHtml = normalizeHtmlMediaUrls(data.bodyHtml);
    return data;
  },
};
