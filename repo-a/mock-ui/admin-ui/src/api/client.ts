import {
  StaffIdentity,
  ArticleDiff,
  ArticleContentVersion,
  ActiveRevision,
  AdminArticle,
  ArticleSeo,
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
  if (article.publishedVersion) {
    article.publishedVersion.coverMediaUrl = normalizeMediaUrl(article.publishedVersion.coverMediaUrl);
    article.publishedVersion.bodyHtml = normalizeHtmlMediaUrls(article.publishedVersion.bodyHtml) || '';
  }
  if (article.activeRevision) {
    article.activeRevision.coverMediaUrl = normalizeMediaUrl(article.activeRevision.coverMediaUrl);
    article.activeRevision.bodyHtml = normalizeHtmlMediaUrls(article.activeRevision.bodyHtml) || '';
  }
  return article;
}

type RawContentVersion = Partial<ArticleContentVersion> & {
  content?: Partial<ArticleContentVersion> | null;
  revisionId?: number;
  reviewState?: ActiveRevision['reviewState'];
  publishAt?: string | null;
  pendingPublishAt?: string | null;
  publicationType?: ActiveRevision['publicationType'];
  lastModifiedByUsername?: string | null;
  publishedAt?: string | null;
};

type RawArticleResponse = Partial<AdminArticle> & {
  publishedVersion?: RawContentVersion | null;
  currentPublishedVersion?: RawContentVersion | null;
  activeRevision?: RawContentVersion | null;
  revision?: RawContentVersion | null;
};

const asTags = (value: unknown): AdminArticle['tags'] => {
  if (!Array.isArray(value)) return [];
  return value
    .filter((tag): tag is { id?: number; name?: string } => typeof tag === 'object' && tag !== null)
    .map(tag => ({ id: tag.id ?? 0, name: tag.name ?? '' }));
};

const asSeo = (value: unknown): ArticleSeo | undefined => {
  if (!value || typeof value !== 'object') return undefined;
  const seo = value as Record<string, unknown>;
  const keywords = Array.isArray(seo.keywords)
    ? seo.keywords.filter((keyword): keyword is string => typeof keyword === 'string')
    : undefined;
  return {
    title: typeof seo.title === 'string' ? seo.title : undefined,
    description: typeof seo.description === 'string' ? seo.description : undefined,
    keywords,
    ogImageMediaId: typeof seo.ogImageMediaId === 'number' ? seo.ogImageMediaId : undefined,
    shareImageMediaId: typeof seo.shareImageMediaId === 'number' ? seo.shareImageMediaId : undefined,
    effectiveTitle: typeof seo.effectiveTitle === 'string' ? seo.effectiveTitle : undefined,
    effectiveDescription: typeof seo.effectiveDescription === 'string' ? seo.effectiveDescription : undefined,
  };
};

function unwrapContentVersion(value: RawContentVersion | null | undefined): RawContentVersion | null {
  if (!value) return null;
  if (value.content) {
    return { ...value.content, ...value };
  }
  return value;
}

function normalizeContentVersion(
  value: RawContentVersion | null | undefined,
  fallback: Partial<ArticleContentVersion> & Partial<AdminArticle>,
): ArticleContentVersion | null {
  const source = unwrapContentVersion(value);
  if (!source) return null;
  return {
    id: source.id,
    version: source.version ?? fallback.version ?? 0,
    title: source.title ?? fallback.title ?? '',
    slug: source.slug ?? fallback.slug ?? '',
    summary: source.summary ?? fallback.summary ?? '',
    bodyMarkdown: source.bodyMarkdown ?? fallback.bodyMarkdown ?? '',
    bodyHtml: normalizeHtmlMediaUrls(source.bodyHtml ?? fallback.bodyHtml) || '',
    columnId: source.columnId ?? fallback.columnId ?? null,
    columnName: source.columnName ?? fallback.columnName ?? null,
    tags: asTags(source.tags ?? fallback.tags),
    coverMediaId: source.coverMediaId ?? fallback.coverMediaId ?? null,
    coverMediaUrl: normalizeMediaUrl(source.coverMediaUrl ?? fallback.coverMediaUrl),
    accessPolicy: source.accessPolicy ?? fallback.accessPolicy ?? 'FREE',
    seo: asSeo(source.seo ?? fallback.seo),
    authorId: source.authorId ?? fallback.authorId,
    authorUsername: source.authorUsername ?? fallback.authorUsername,
    lastModifiedBy: source.lastModifiedBy ?? fallback.lastModifiedBy,
    lastModifiedAt: source.lastModifiedAt ?? source.updatedAt ?? fallback.updatedAt,
    createdAt: source.createdAt ?? fallback.createdAt,
    updatedAt: source.updatedAt ?? fallback.updatedAt,
  };
}

/** Normalize both the current flat contract and the published/revision contract. */
function normalizeArticleResponse(raw: RawArticleResponse): AdminArticle {
  const fallback: AdminArticle = {
    id: raw.id ?? 0,
    siteCode: raw.siteCode ?? '',
    title: raw.title ?? '',
    slug: raw.slug ?? '',
    summary: raw.summary ?? '',
    bodyMarkdown: raw.bodyMarkdown ?? '',
    bodyHtml: normalizeHtmlMediaUrls(raw.bodyHtml) || '',
    columnId: raw.columnId ?? null,
    columnName: raw.columnName ?? null,
    tags: asTags(raw.tags),
    coverMediaId: raw.coverMediaId ?? null,
    coverMediaUrl: normalizeMediaUrl(raw.coverMediaUrl),
    accessPolicy: raw.accessPolicy ?? 'FREE',
    publicationState: raw.publicationState ?? 'NOT_PUBLISHED',
    reviewState: raw.reviewState ?? 'DRAFT',
    publishAt: raw.publishAt ?? null,
    authorId: raw.authorId ?? 0,
    authorUsername: raw.authorUsername ?? '',
    version: raw.version ?? 0,
    submissionWarnings: raw.submissionWarnings ?? [],
    seo: asSeo(raw.seo),
    createdAt: raw.createdAt ?? '',
    updatedAt: raw.updatedAt ?? '',
    lastModifiedBy: raw.lastModifiedBy ?? null,
    publishedVersion: null,
    activeRevision: null,
    hasUnpublishedChanges: raw.hasUnpublishedChanges,
    pendingPublishAt: raw.pendingPublishAt ?? raw.publishAt ?? null,
    pendingRevisionReviewState: raw.pendingRevisionReviewState ?? raw.reviewState ?? null,
    publicationType: raw.publicationType ?? null,
    slugImmutable: raw.slugImmutable,
  };

  const publishedSource = raw.publishedVersion ?? raw.currentPublishedVersion;
  const revisionSource = raw.activeRevision ?? raw.revision;
  const publishedVersion = normalizeContentVersion(publishedSource, fallback);
  const normalizedRevision = normalizeContentVersion(revisionSource, fallback);
  const activeRevision = normalizedRevision
    ? {
        ...normalizedRevision,
        revisionId: revisionSource?.revisionId,
        reviewState: revisionSource?.reviewState ?? raw.pendingRevisionReviewState ?? raw.reviewState ?? 'DRAFT',
        publishAt: revisionSource?.publishAt ?? revisionSource?.pendingPublishAt ?? raw.pendingPublishAt ?? raw.publishAt ?? null,
        pendingPublishAt: revisionSource?.pendingPublishAt ?? revisionSource?.publishAt ?? raw.pendingPublishAt ?? raw.publishAt ?? null,
        publicationType: revisionSource?.publicationType ?? raw.publicationType ?? null,
        lastModifiedByUsername: revisionSource?.lastModifiedByUsername ?? revisionSource?.lastModifiedBy ?? raw.lastModifiedBy ?? null,
      }
    : null;

  const article: AdminArticle = {
    ...fallback,
    reviewState: activeRevision?.reviewState ?? fallback.reviewState,
    publishAt: activeRevision?.publishAt ?? fallback.publishAt,
    publishedVersion,
    activeRevision,
    hasUnpublishedChanges: raw.hasUnpublishedChanges ?? Boolean(activeRevision),
    pendingPublishAt: raw.pendingPublishAt ?? activeRevision?.pendingPublishAt ?? raw.publishAt ?? null,
    pendingRevisionReviewState: raw.pendingRevisionReviewState ?? activeRevision?.reviewState ?? raw.reviewState ?? null,
    publicationType: raw.publicationType ?? activeRevision?.publicationType ?? null,
    slugImmutable: raw.slugImmutable ?? Boolean(raw.publicationState === 'PUBLISHED' || publishedVersion),
  };

  // New responses may make the active Revision the canonical flat payload for editing.
  // Keep the flat fields aligned with it so existing forms and list cells remain usable.
  const editorVersion = activeRevision ?? publishedVersion;
  if (editorVersion) {
    article.title = editorVersion.title;
    article.slug = editorVersion.slug;
    article.summary = editorVersion.summary;
    article.bodyMarkdown = editorVersion.bodyMarkdown;
    article.bodyHtml = editorVersion.bodyHtml;
    article.columnId = editorVersion.columnId;
    article.columnName = editorVersion.columnName;
    article.tags = editorVersion.tags;
    article.coverMediaId = editorVersion.coverMediaId;
    article.coverMediaUrl = editorVersion.coverMediaUrl;
    article.accessPolicy = editorVersion.accessPolicy;
    article.seo = editorVersion.seo;
    article.lastModifiedBy = editorVersion.lastModifiedBy ?? article.lastModifiedBy;
    if (raw.version === undefined) {
      article.version = editorVersion.version;
    }
  }

  return normalizeArticleMedia(article);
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

function normalizeArticleDiff(raw: ArticleDiff & {
  currentPublishedVersion?: RawContentVersion | null;
  activeRevision?: RawContentVersion | null;
  fieldDiffs?: ArticleDiff['fields'];
  tagDiff?: ArticleDiff['tags'];
  bodyDiff?: ArticleDiff['body'];
}): ArticleDiff {
  const baseline = normalizeContentVersion(raw.baseline ?? raw.currentPublishedVersion, {});
  const revision = normalizeContentVersion(raw.revision ?? raw.activeRevision, {});
  const normalizedRevision = revision
    ? {
        ...revision,
        revisionId: raw.revision?.revisionId ?? raw.activeRevision?.revisionId,
        reviewState: raw.revision?.reviewState ?? raw.activeRevision?.reviewState ?? 'DRAFT',
        publishAt: raw.revision?.publishAt ?? raw.activeRevision?.publishAt ?? null,
        pendingPublishAt: raw.revision?.pendingPublishAt ?? raw.activeRevision?.pendingPublishAt ?? null,
        publicationType: raw.revision?.publicationType ?? raw.activeRevision?.publicationType ?? raw.publicationType ?? null,
        lastModifiedByUsername: raw.revision?.lastModifiedByUsername ?? raw.activeRevision?.lastModifiedByUsername ?? null,
      }
    : null;

  return {
    ...raw,
    baseline: baseline as ArticleDiff['baseline'],
    revision: normalizedRevision as ArticleDiff['revision'],
    fields: raw.fields ?? raw.fieldDiffs ?? [],
    tags: raw.tags ?? raw.tagDiff ?? { added: [], removed: [], current: [] },
    body: raw.body ?? raw.bodyDiff ?? {
      baselineMarkdown: baseline?.bodyMarkdown ?? '',
      revisionMarkdown: revision?.bodyMarkdown ?? '',
      lineDiffs: [],
    },
    publishedVersion: raw.publishedVersion ?? baseline?.version ?? null,
    revisionVersion: raw.revisionVersion ?? revision?.version ?? null,
  };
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

    const data = await request<PageResponse<RawArticleResponse>>(
      `/api/admin/sites/${siteCode}/review-queue?${sp.toString()}`
    );
    return {
      ...data,
      items: data.items.map(normalizeArticleResponse),
    };
  },

  // 文章草稿管理
  async getArticle(siteCode: string, articleId: number): Promise<AdminArticle> {
    const data = await request<RawArticleResponse>(
      `/api/admin/sites/${siteCode}/articles/${articleId}`
    );
    return normalizeArticleResponse(data);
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
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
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
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles/${articleId}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
  },

  // 提审与撤回提审
  submitArticle(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number; note?: string }
  ): Promise<AdminArticle> {
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles/${articleId}/submission`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
  },

  withdrawSubmission(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number }
  ): Promise<AdminArticle> {
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles/${articleId}/submission/withdrawal`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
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
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles/${articleId}/reviews`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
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
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles/${articleId}/withdrawal`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
  },

  cancelScheduledPublication(
    siteCode: string,
    articleId: number,
    payload: { expectedVersion: number }
  ): Promise<AdminArticle> {
    return request<RawArticleResponse>(`/api/admin/sites/${siteCode}/articles/${articleId}/scheduled-publication/cancellation`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }).then(normalizeArticleResponse);
  },

  async getArticleDiff(siteCode: string, articleId: number): Promise<ArticleDiff> {
    const diff = await request<ArticleDiff>(`/api/admin/sites/${siteCode}/articles/${articleId}/diff`);
    return normalizeArticleDiff(diff);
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
