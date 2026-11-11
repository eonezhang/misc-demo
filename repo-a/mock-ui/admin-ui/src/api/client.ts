import {
  StaffIdentity,
  AdminArticle,
  ReviewRecord,
  MediaItem,
  ColumnItem,
  TagItem,
  SiteConfigItem,
  SiteConfigChange,
  HomepageLayoutData,
  PlatformSite,
  SiteMemberItem,
  StaffAccountItem,
  RolePermissions,
  AuditLogItem,
  PageResponse,
  ApiProblem,
} from './types';

export class AdminApiError extends Error {
  status: number;
  code?: string;
  detail?: string;
  problem?: ApiProblem;

  constructor(status: number, message: string, problem?: ApiProblem) {
    super(message);
    this.name = 'AdminApiError';
    this.status = status;
    this.code = problem?.code;
    this.detail = problem?.detail;
    this.problem = problem;
  }
}

function getCsrfToken(): string | null {
  const match = document.cookie.match(/(^|;)\s*XSRF-TOKEN\s*=\s*([^;]+)/);
  return match ? decodeURIComponent(match[2]) : null;
}

export function normalizeMediaUrl(url: string | null | undefined): string | null {
  if (!url) return null;
  if (url.startsWith('https://localhost:8081/uploads/')) {
    return url.replace('https://localhost:8081/uploads/', '/uploads/');
  }
  return url;
}

export function normalizeHtmlMediaUrls(html: string | null | undefined): string | null {
  if (!html) return null;
  return html.replaceAll('https://localhost:8081/uploads/', '/uploads/');
}

function normalizeArticleMedia(article: AdminArticle): AdminArticle {
  article.coverMediaUrl = normalizeMediaUrl(article.coverMediaUrl);
  article.bodyHtml = normalizeHtmlMediaUrls(article.bodyHtml) || '';
  return article;
}

async function request<T>(
  url: string,
  options: RequestInit = {}
): Promise<T> {
  const headers: Record<string, string> = {
    ...(options.headers as Record<string, string>),
  };

  const method = options.method?.toUpperCase() || 'GET';
  if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)) {
    const csrfToken = getCsrfToken();
    if (csrfToken) {
      headers['X-XSRF-TOKEN'] = csrfToken;
    }
    if (!(options.body instanceof FormData) && !headers['Content-Type']) {
      headers['Content-Type'] = 'application/json';
    }
  }

  const response = await fetch(url, {
    ...options,
    headers,
    credentials: 'include',
  });

  if (response.status === 204) {
    return undefined as unknown as T;
  }

  const contentType = response.headers.get('content-type') || '';
  if (!response.ok) {
    let problem: ApiProblem | undefined;
    if (contentType.includes('problem+json') || contentType.includes('json')) {
      try {
        problem = await response.json();
      } catch {
        // ignore parse error
      }
    }
    const message = problem?.detail || problem?.title || `请求失败 (${response.status})`;
    throw new AdminApiError(response.status, message, problem);
  }

  if (contentType.includes('json')) {
    return response.json();
  }

  return response.text() as unknown as T;
}

interface ColumnTreeNode {
  id: number;
  code: string;
  name: string;
  sortOrder: number;
  enabled: boolean;
  version: number;
  children: ColumnTreeNode[];
}

// Backend returns a nested tree; the UI consumes a flat list with parent fields.
function flattenColumnTree(nodes: ColumnTreeNode[], parent: ColumnTreeNode | null = null): ColumnItem[] {
  return nodes.flatMap(node => [
    {
      id: node.id,
      code: node.code,
      name: node.name,
      parentId: parent?.id ?? null,
      parentCode: parent?.code ?? null,
      sortOrder: node.sortOrder,
      enabled: node.enabled,
      version: node.version,
    },
    ...flattenColumnTree(node.children, node),
  ]);
}

interface TagResponse {
  id: number;
  name: string;
  enabled: boolean;
  version: number;
  referenceCount: number;
}

interface TagVocabularyResponse {
  items: TagResponse[];
  maxTagsPerArticle: number;
}

export const adminApi = {
  // 认证
  login(credentials: { username: string; password: string }): Promise<void> {
    return request<void>('/api/admin/login', {
      method: 'POST',
      body: JSON.stringify(credentials),
    });
  },

  logout(): Promise<void> {
    return request<void>('/api/admin/logout', {
      method: 'POST',
      body: JSON.stringify({}),
    });
  },

  async getMe(): Promise<StaffIdentity> {
    const data = await request<StaffIdentity>('/api/admin/me');
    const sites = data.sites ?? data.siteMemberships ?? [];
    return {
      ...data,
      sites,
      siteMemberships: sites,
    };
  },

  // 审核队列 / 文章列表查询 (复用 AdminArticleReviewController#queue)
  async getArticleQueue(
    siteCode: string,
    params: {
      status?: 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
      sort?: string;
      page?: number;
      size?: number;
    } = {}
  ): Promise<PageResponse<AdminArticle>> {
    const sp = new URLSearchParams();
    if (params.status) sp.set('status', params.status);
    if (params.sort) sp.set('sort', params.sort);
    sp.set('page', String(params.page ?? 0));
    sp.set('size', String(params.size ?? 20));

    const data = await request<PageResponse<AdminArticle>>(
      `/api/admin/sites/${siteCode}/review-queue?${sp.toString()}`
    );
    data.items.forEach(item => {
      item.coverMediaUrl = normalizeMediaUrl(item.coverMediaUrl);
      item.bodyHtml = normalizeHtmlMediaUrls(item.bodyHtml) || '';
    });
    return data;
  },

  // 文章草稿管理
  async getArticle(siteCode: string, articleId: number): Promise<AdminArticle> {
    const data = await request<AdminArticle>(
      `/api/admin/sites/${siteCode}/articles/${articleId}`
    );
    return normalizeArticleMedia(data);
  },

  createArticle(siteCode: string, payload: {
    title: string;
    slug?: string;
    summary?: string;
    bodyMarkdown?: string;
    columnId?: number;
    tagNames?: string[];
    coverMediaId?: number;
    accessPolicy?: 'FREE' | 'SUBSCRIBED';
    seo?: {
      title?: string;
      description?: string;
      keywords?: string[];
      ogImageMediaId?: number;
    };
  }): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleMedia);
  },

  updateArticle(
    siteCode: string,
    articleId: number,
    payload: {
      expectedVersion: number;
      title: string;
      slug?: string;
      summary?: string;
      bodyMarkdown?: string;
      columnId?: number;
      tagNames?: string[];
      coverMediaId?: number;
      accessPolicy?: 'FREE' | 'SUBSCRIBED';
      seo?: {
        title?: string;
        description?: string;
        keywords?: string[];
        ogImageMediaId?: number;
      };
    }
  ): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles/${articleId}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
  },

  // 提审与撤回提审
  submitArticle(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number; note?: string }
  ): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles/${articleId}/submission`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  withdrawSubmission(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number }
  ): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles/${articleId}/submission/withdrawal`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  // 审核决定 (APPROVE / REJECT)
  reviewArticle(
    siteCode: string,
    articleId: number,
    payload: {
      expectedVersion: number;
      decision: 'APPROVE' | 'REJECT';
      reason?: string;
      publishAt?: string; // ISO-8601 UTC
    }
  ): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles/${articleId}/reviews`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  // 审核记录历史查询
  getReviewRecords(siteCode: string, articleId: number): Promise<ReviewRecord[]> {
    return request<ReviewRecord[]>(`/api/admin/sites/${siteCode}/articles/${articleId}/reviews`);
  },

  // 发布生命周期管理：撤回文章、作废预约、软删除
  withdrawArticle(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number; reason: string }
  ): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles/${articleId}/withdrawal`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  voidScheduledPublication(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number }
  ): Promise<AdminArticle> {
    return request<AdminArticle>(`/api/admin/sites/${siteCode}/articles/${articleId}/scheduled-publication/void`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  deleteArticle(siteCode: string, articleId: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/articles/${articleId}`, {
      method: 'DELETE',
    });
  },

  // 媒体管理
  async getMedia(
    siteCode: string,
    params: {
      type?: 'IMAGE' | 'VIDEO' | 'AUDIO';
      q?: string;
      uploaderId?: number;
      from?: string;
      to?: string;
      sort?: string;
      page?: number;
      size?: number;
    } = {}
  ): Promise<PageResponse<MediaItem>> {
    const sp = new URLSearchParams();
    if (params.type) sp.set('type', params.type);
    if (params.q) sp.set('q', params.q);
    if (params.uploaderId) sp.set('uploaderId', String(params.uploaderId));
    if (params.from) sp.set('from', params.from);
    if (params.to) sp.set('to', params.to);
    if (params.sort) sp.set('sort', params.sort);
    sp.set('page', String(params.page ?? 0));
    sp.set('size', String(params.size ?? 24));

    const data = await request<PageResponse<MediaItem>>(
      `/api/admin/sites/${siteCode}/media?${sp.toString()}`
    );
    data.items.forEach(item => {
      item.url = normalizeMediaUrl(item.url) || item.url;
      item.thumbnailUrl = normalizeMediaUrl(item.thumbnailUrl);
    });
    return data;
  },

  async uploadMedia(siteCode: string, file: File): Promise<MediaItem> {
    const formData = new FormData();
    formData.append('file', file);

    const item = await request<MediaItem>(`/api/admin/sites/${siteCode}/media`, {
      method: 'POST',
      body: formData,
    });
    item.url = normalizeMediaUrl(item.url) || item.url;
    item.thumbnailUrl = normalizeMediaUrl(item.thumbnailUrl);
    return item;
  },

  deleteMedia(siteCode: string, mediaId: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/media/${mediaId}`, {
      method: 'DELETE',
    });
  },

  // 栏目管理
  async getColumns(siteCode: string): Promise<ColumnItem[]> {
    const data = await request<{ items: ColumnTreeNode[] }>(`/api/admin/sites/${siteCode}/columns`);
    return flattenColumnTree(data.items);
  },

  createColumn(siteCode: string, payload: {
    code: string;
    name: string;
    parentCode?: string;
    sortOrder?: number;
    seo?: { title?: string; description?: string; keywords?: string[] };
  }): Promise<ColumnItem> {
    return request<ColumnItem>(`/api/admin/sites/${siteCode}/columns`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  updateColumn(siteCode: string, columnId: number, payload: {
    expectedVersion: number;
    code: string;
    name: string;
    parentCode?: string;
    sortOrder?: number;
    enabled?: boolean;
    seo?: { title?: string; description?: string; keywords?: string[] };
  }): Promise<ColumnItem> {
    return request<ColumnItem>(`/api/admin/sites/${siteCode}/columns/${columnId}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
  },

  deleteColumn(siteCode: string, columnId: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/columns/${columnId}`, {
      method: 'DELETE',
    });
  },

  // 标签管理
  async getTags(siteCode: string): Promise<TagItem[]> {
    const data = await request<TagVocabularyResponse>(`/api/admin/sites/${siteCode}/tags`);
    return data.items.map(tag => ({
      id: tag.id,
      name: tag.name,
      // Mirrors Tag.normalized() on the backend; the API does not return it.
      normalizedName: tag.name.trim().toLowerCase(),
      active: tag.enabled,
      referencedCount: tag.referenceCount,
      version: tag.version,
    }));
  },

  createTag(siteCode: string, name: string): Promise<TagItem> {
    return request<TagItem>(`/api/admin/sites/${siteCode}/tags`, {
      method: 'POST',
      body: JSON.stringify({ name }),
    });
  },

  renameTag(siteCode: string, tagId: number, name: string, expectedVersion: number): Promise<TagItem> {
    return request<TagItem>(`/api/admin/sites/${siteCode}/tags/${tagId}`, {
      method: 'PUT',
      body: JSON.stringify({ name, expectedVersion }),
    });
  },

  mergeTag(siteCode: string, tagId: number, targetTagId: number, expectedVersion: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/tags/${tagId}/merge`, {
      method: 'POST',
      body: JSON.stringify({ targetTagId, expectedVersion }),
    });
  },

  deactivateTag(siteCode: string, tagId: number, expectedVersion: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/tags/${tagId}/deactivate`, {
      method: 'POST',
      body: JSON.stringify({ expectedVersion }),
    });
  },

  deleteTag(siteCode: string, tagId: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/tags/${tagId}`, {
      method: 'DELETE',
    });
  },

  // 首页版式管理
  getHomepageLayout(siteCode: string): Promise<HomepageLayoutData> {
    return request<HomepageLayoutData>(`/api/admin/sites/${siteCode}/homepage`);
  },

  updateHomepageLayout(siteCode: string, payload: HomepageLayoutData): Promise<HomepageLayoutData> {
    return request<HomepageLayoutData>(`/api/admin/sites/${siteCode}/homepage`, {
      method: 'PUT',
      body: JSON.stringify({
        expectedVersion: payload.version,
        modules: payload.modules,
      }),
    });
  },

  // 站点配置管理
  getSiteConfig(siteCode: string): Promise<Record<string, SiteConfigItem>> {
    return request<Record<string, SiteConfigItem>>(`/api/admin/sites/${siteCode}/config`);
  },

  updateSiteConfig(siteCode: string, key: string, value: unknown): Promise<SiteConfigItem> {
    return request<SiteConfigItem>(`/api/admin/sites/${siteCode}/config/${key}`, {
      method: 'PUT',
      body: JSON.stringify({ value }),
    });
  },

  getSiteConfigChanges(siteCode: string): Promise<SiteConfigChange[]> {
    return request<SiteConfigChange[]>(`/api/admin/sites/${siteCode}/config-changes`);
  },

  // 平台级站点治理 (SUPER_ADMIN)
  getSites(): Promise<PlatformSite[]> {
    return request<PlatformSite[]>('/api/admin/sites');
  },

  createSite(payload: { code: string; name: string }): Promise<PlatformSite> {
    return request<PlatformSite>('/api/admin/sites', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  toggleSite(siteCode: string, enabled: boolean): Promise<PlatformSite> {
    return request<PlatformSite>(`/api/admin/sites/${siteCode}`, {
      method: 'PATCH',
      body: JSON.stringify({ enabled }),
    });
  },

  // 站点成员管理
  getSiteMembers(siteCode: string): Promise<SiteMemberItem[]> {
    return request<SiteMemberItem[]>(`/api/admin/sites/${siteCode}/members`);
  },

  addSiteMember(siteCode: string, payload: { staffAccountId: number; role: 'EDITOR' | 'AUDITOR' | 'ADMIN' }): Promise<SiteMemberItem> {
    return request<SiteMemberItem>(`/api/admin/sites/${siteCode}/members`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  removeSiteMember(siteCode: string, staffAccountId: number): Promise<void> {
    return request<void>(`/api/admin/sites/${siteCode}/members/${staffAccountId}`, {
      method: 'DELETE',
    });
  },

  // 平台员工账号治理 (SUPER_ADMIN)
  getStaffAccounts(): Promise<StaffAccountItem[]> {
    return request<StaffAccountItem[]>('/api/admin/staff-accounts');
  },

  createStaffAccount(payload: { username: string; password: string }): Promise<StaffAccountItem> {
    return request<StaffAccountItem>('/api/admin/staff-accounts', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  updateStaffAccount(
    id: number,
    payload: { enabled?: boolean; password?: string }
  ): Promise<StaffAccountItem> {
    return request<StaffAccountItem>(`/api/admin/staff-accounts/${id}`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    });
  },

  // 全局角色权限矩阵 (SUPER_ADMIN)
  getRoles(): Promise<RolePermissions[]> {
    return request<RolePermissions[]>('/api/admin/roles');
  },

  updateRolePermissions(role: string, permissions: string[]): Promise<RolePermissions> {
    return request<RolePermissions>(`/api/admin/roles/${role}/permissions`, {
      method: 'PUT',
      body: JSON.stringify({ permissions }),
    });
  },

  // 跨站点安全审计日志 (SUPER_ADMIN)
  getAuditLogs(params: {
    siteCode?: string;
    eventType?: string;
    operatorUsername?: string;
    from?: string;
    to?: string;
    page?: number;
    size?: number;
  } = {}): Promise<PageResponse<AuditLogItem>> {
    const sp = new URLSearchParams();
    if (params.siteCode) sp.set('siteCode', params.siteCode);
    if (params.eventType) sp.set('eventType', params.eventType);
    if (params.operatorUsername) sp.set('operatorUsername', params.operatorUsername);
    if (params.from) sp.set('from', params.from);
    if (params.to) sp.set('to', params.to);
    sp.set('page', String(params.page ?? 0));
    sp.set('size', String(params.size ?? 25));

    return request<PageResponse<AuditLogItem>>(`/api/admin/audit-logs?${sp.toString()}`);
  },
};
