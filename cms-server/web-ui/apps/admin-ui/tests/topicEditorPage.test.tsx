import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { Route } from 'react-router-dom';
import { vi } from 'vitest';
import { TopicEditorPage } from '../src/pages/topic-editor';
import type { AdminTopic, TopicBlock, TopicDocument } from '../src/entities/topic';
import { createMockStaffIdentity } from '../src/shared/mocks';
import { renderWithProviders, screen, server, waitFor } from './test-utils';

function topic(overrides: Partial<AdminTopic> = {}): AdminTopic {
  return {
    id: 41,
    title: '春季专题',
    slug: 'spring',
    summary: '原摘要',
    coverMediaId: null,
    presentation: { theme: 'SITE_DEFAULT', width: 'NORMAL' },
    sections: [],
    seo: { title: null, description: null, keywords: [], shareImageMediaId: null },
    publicationState: 'NOT_PUBLISHED',
    reviewState: 'DRAFT',
    version: 2,
    authorId: 7,
    authorUsername: 'demo-editor',
    createdAt: '2026-02-01T00:00:00Z',
    updatedAt: '2026-02-02T00:00:00Z',
    publishedAt: null,
    publishAt: null,
    submittedBy: null,
    submittedAt: null,
    submissionNote: null,
    active: true,
    publishedContent: null,
    warnings: [],
    ...overrides,
  };
}

function editorSession(permissions: string[]) {
  return createMockStaffIdentity({
    sites: [{ siteCode: 'huatian', siteName: '花田', role: 'EDITOR', roles: ['EDITOR'], permissions }],
  });
}

function useEditorHandlers(initial: AdminTopic, permissions = ['topic:create', 'topic:update', 'topic:submit', 'topic:withdrawSubmission']) {
  let current = initial;
  server.use(
    http.get('/api/admin/me', () => HttpResponse.json(editorSession(permissions))),
    http.get('/api/admin/sites/huatian/topics/41', () => HttpResponse.json(current)),
    http.get('/api/admin/sites/huatian/topics/article-candidates', () => HttpResponse.json({ items: [], total: 0, page: 0, size: 20, totalPages: 0 })),
  );
  return (next: AdminTopic) => { current = next; };
}

function renderEditor(extraRoutes?: React.ReactNode) {
  return renderWithProviders(<TopicEditorPage />, {
    route: '/topics/41/edit', routePath: '/topics/:id/edit', extraRoutes, preloadedState: { currentSite: { siteCode: 'huatian' } },
  });
}

describe('topic editor page', () => {
  it('waits for an in-flight save before navigating', async () => {
    const current = topic();
    useEditorHandlers(current);
    let finishSave: (() => void) | undefined;
    let savedTitle = '';
    server.use(http.put('/api/admin/sites/huatian/topics/41', async ({ request }) => {
      savedTitle = (await request.json() as TopicDocument).title;
      return new Promise<Response>(resolve => {
        finishSave = () => resolve(HttpResponse.json({ ...current, title: savedTitle, version: 3 }));
      });
    }));
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(true);
    try {
      const { user } = renderEditor(<>
        <Route path="/topics" element={<h1>已返回专题列表</h1>} />
      </>);
      await user.type(await screen.findByLabelText('摘要'), ' 保存后离开');
      await user.click(screen.getByRole('button', { name: '保存草稿' }));
      await waitFor(() => expect(finishSave).toBeDefined());
      const navigation = document.createElement('a');
      navigation.href = '/topics';
      navigation.textContent = '离开编辑器';
      document.body.appendChild(navigation);
      await user.click(navigation);
      expect(confirmation).toHaveBeenCalled();
      expect(screen.queryByRole('heading', { name: '已返回专题列表' })).not.toBeInTheDocument();
      finishSave?.();
      expect(await screen.findByRole('heading', { name: '已返回专题列表' })).toBeInTheDocument();
      expect(savedTitle).toBe('春季专题');
      navigation.remove();
    } finally {
      confirmation.mockRestore();
    }
  });

  it('keeps the editor open and reports a failed save before navigation', async () => {
    const current = topic();
    useEditorHandlers(current);
    let finishSave: (() => void) | undefined;
    server.use(http.put('/api/admin/sites/huatian/topics/41', () => new Promise<Response>(resolve => {
      finishSave = () => resolve(HttpResponse.json({ status: 500, title: '保存失败' }, { status: 500 }));
    })));
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(true);
    try {
      const { user } = renderEditor(<Route path="/topics" element={<h1>不应进入专题列表</h1>} />);
      await user.type(await screen.findByLabelText('摘要'), ' 保存失败');
      await user.click(screen.getByRole('button', { name: '保存草稿' }));
      await waitFor(() => expect(finishSave).toBeDefined());
      const navigation = document.createElement('a');
      navigation.href = '/topics';
      navigation.textContent = '离开编辑器';
      document.body.appendChild(navigation);
      await user.click(navigation);
      finishSave?.();
      expect(await screen.findByText('保存未完成，已留在当前专题；请处理保存错误后再离开')).toBeInTheDocument();
      expect(screen.queryByRole('heading', { name: '不应进入专题列表' })).not.toBeInTheDocument();
      expect(screen.getByRole('button', { name: '保存草稿' })).toBeEnabled();
      navigation.remove();
    } finally {
      confirmation.mockRestore();
    }
  });

  it('posts the current unsaved document to the protected preview endpoint', async () => {
    const current = topic();
    useEditorHandlers(current);
    let previewRequest: Record<string, unknown> | null = null;
    server.use(http.post('/api/admin/sites/huatian/topics/41/preview', async ({ request }) => {
      previewRequest = await request.json() as Record<string, unknown>;
      return HttpResponse.json({
        ...current,
        ...previewRequest,
        sections: [{ key: 'preview-section', layout: 'SINGLE', primary: { key: 'preview-hero', type: 'HERO', title: String(previewRequest.title) } }],
        seo: { effectiveTitle: String(previewRequest.title), effectiveDescription: '预览摘要', keywords: [], shareImageUrl: null },
      });
    }));
    const { user } = renderEditor();

    await user.type(await screen.findByLabelText('摘要'), ' 尚未保存的预览摘要');
    await user.click(screen.getByRole('button', { name: '预览未保存内容' }));

    await waitFor(() => expect(previewRequest).not.toBeNull());
    expect(previewRequest).toMatchObject({ title: '春季专题', summary: '原摘要 尚未保存的预览摘要', expectedVersion: 2 });
    expect(await screen.findByRole('heading', { name: '春季专题', level: 1 })).toBeInTheDocument();
  });

  it('keeps an in-review topic read-only and submits withdrawal with its current version', async () => {
    const current = topic({ reviewState: 'IN_REVIEW', submittedBy: 7, submittedAt: '2026-02-02T01:00:00Z' });
    const setCurrent = useEditorHandlers(current);
    let withdrawnVersion: string | null = null;
    server.use(http.delete('/api/admin/sites/huatian/topics/41/submission', ({ request }) => {
      withdrawnVersion = new URL(request.url).searchParams.get('expectedVersion');
      setCurrent({ ...current, reviewState: 'DRAFT', version: 3 });
      return HttpResponse.json({ ...current, reviewState: 'DRAFT', version: 3 });
    }));
    const { user } = renderEditor();

    expect(await screen.findByLabelText('摘要')).toBeDisabled();
    expect(screen.getByRole('button', { name: '保存草稿' })).toBeDisabled();
    expect(screen.getByRole('button', { name: '预览未保存内容' })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: '撤回提审' }));

    await waitFor(() => expect(withdrawnVersion).toBe('2'));
    expect(await screen.findByText('已撤回提审，可以继续编辑')).toBeInTheDocument();
    await waitFor(() => expect(screen.getByLabelText('摘要')).toBeEnabled());
    expect(screen.queryByRole('button', { name: '撤回提审' })).not.toBeInTheDocument();
  });

  it('searches paginated article candidates on the server and keeps selected article ids', async () => {
    const current = topic({ sections: [{ key: 'section-articles', layout: 'SINGLE', primary: { key: 'block-articles', type: 'ARTICLE_LIST', articleIds: [1] }, secondary: null }] });
    useEditorHandlers(current, ['topic:create', 'topic:update', 'topic:submit']);
    const requests: string[] = [];
    server.use(http.get('/api/admin/sites/huatian/topics/article-candidates', ({ request }) => {
      const url = new URL(request.url);
      requests.push(url.search);
      const secondPage = url.searchParams.get('page') === '1';
      const searching = url.searchParams.get('q') === '配土';
      const items = searching
        ? [{ id: 22, title: '阳台配土进阶' }]
        : secondPage
          ? [{ id: 2, title: '第二页文章' }]
          : [{ id: 1, title: '阳台选土入门' }];
      return HttpResponse.json({ items, total: searching ? 1 : 2, page: Number(url.searchParams.get('page') ?? 0), size: 1, totalPages: searching ? 1 : 2 });
    }));
    let saved: TopicDocument | undefined;
    server.use(http.put('/api/admin/sites/huatian/topics/41', async ({ request }) => {
      saved = await request.json() as TopicDocument;
      return HttpResponse.json({ ...current, ...saved, version: 3 });
    }));
    const { user } = renderEditor();
    await user.click(await screen.findByRole('button', { name: '1.1 文章列表' }));
    expect(await screen.findByRole('checkbox', { name: '阳台选土入门' })).toBeChecked();

    await user.click(screen.getByRole('button', { name: '下一页文章' }));
    const secondPageArticle = await screen.findByRole('checkbox', { name: '第二页文章' });
    await user.click(secondPageArticle);
    await user.type(screen.getByRole('searchbox', { name: '搜索站内文章' }), '配土');
    const found = await screen.findByRole('checkbox', { name: '阳台配土进阶' });
    await user.click(found);
    await user.click(screen.getByRole('button', { name: '保存草稿' }));

    await waitFor(() => expect(saved).toBeDefined());
    expect(saved).toMatchObject({ sections: [{ primary: { articleIds: [1, 2, 22] } }] });
    expect(screen.getByRole('list', { name: '已选文章顺序' })).toHaveTextContent('阳台选土入门');
    expect(requests.some(query => new URLSearchParams(query).get('q') === '配土')).toBe(true);
    expect(requests.every(query => !query.includes('status=APPROVED'))).toBe(true);
  });

  it('locates an empty required block field before submitting for review', async () => {
    const current = topic({ sections: [{ key: 'section-hero', layout: 'SINGLE', primary: { key: 'block-hero', type: 'HERO', title: '' }, secondary: null }] });
    useEditorHandlers(current);
    let submitted = false;
    server.use(http.post('/api/admin/sites/huatian/topics/41/submission', () => {
      submitted = true;
      return HttpResponse.json(current);
    }));
    const { user } = renderEditor();
    await screen.findByRole('button', { name: '保存草稿' });
    await user.click(screen.getByRole('button', { name: '1.1 主视觉' }));

    await user.click(screen.getByRole('button', { name: '提交审核' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('请填写主标题');
    expect(screen.getByLabelText('主标题')).toHaveAttribute('id', 'topic-block-block-hero-title');
    await waitFor(() => expect(screen.getByLabelText('主标题')).toHaveFocus());
    expect(submitted).toBe(false);
  });

  it.each([
    { block: { key: 'block-rich', type: 'RICH_TEXT', bodyMarkdown: '' }, outline: '1.1 富文本', editor: '编辑富文本', field: 'bodyMarkdown', message: '请填写Markdown 正文' },
    { block: { key: 'block-media', type: 'MEDIA', items: [] }, outline: '1.1 媒体', editor: '编辑媒体', field: 'items', message: '请填写至少一项媒体' },
    { block: { key: 'block-articles', type: 'ARTICLE_LIST', articleIds: [] }, outline: '1.1 文章列表', editor: '编辑文章列表', field: 'articleIds', message: '请填写至少一篇站内文章' },
    { block: { key: 'block-promotion', type: 'PROMOTION', cards: [] }, outline: '1.1 推广卡', editor: '编辑推广卡', field: 'cards', message: '请填写至少一张推广卡' },
    { block: { key: 'block-actions', type: 'ACTION_GROUP', links: [] }, outline: '1.1 行动按钮', editor: '编辑行动按钮', field: 'links', message: '请填写至少一个行动链接' },
  ] satisfies Array<{ block: TopicBlock; outline: string; editor: string; field: string; message: string }>)('locates the required $block.type field before submitting for review', async ({ block, outline, editor, field, message }) => {
    const current = topic({ sections: [{ key: 'section-required', layout: 'SINGLE', primary: block, secondary: null }] });
    useEditorHandlers(current);
    let submitted = false;
    server.use(http.post('/api/admin/sites/huatian/topics/41/submission', () => {
      submitted = true;
      return HttpResponse.json(current);
    }));
    const { user } = renderEditor();
    await user.click(await screen.findByRole('button', { name: outline }));

    await user.click(screen.getByRole('button', { name: '提交审核' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(message);
    expect(screen.getByRole('heading', { name: editor })).toBeInTheDocument();
    await waitFor(() => expect(document.getElementById(`topic-block-${block.key}-${field}`)).toHaveFocus());
    expect(submitted).toBe(false);
  });

  it('keeps focus while editing an action link across controlled updates', async () => {
    const current = topic({ sections: [{ key: 'section-actions', layout: 'SINGLE', primary: { key: 'block-actions', type: 'ACTION_GROUP', links: [{ label: '', target: '' }] }, secondary: null }] });
    useEditorHandlers(current);
    const { user } = renderEditor();
    await user.click(await screen.findByRole('button', { name: '1.1 行动按钮' }));

    const label = screen.getByRole('textbox', { name: '链接 1 文字' });
    await user.type(label, '了解详情');

    expect(label).toHaveValue('了解详情');
    expect(label).toHaveFocus();
  });

  it('shows the latest rejection reason and previews the published snapshot separately', async () => {
    const current = topic({
      publicationState: 'PUBLISHED', reviewState: 'REJECTED',
      publishedContent: { ...topic(), title: '当前公开标题' },
    });
    useEditorHandlers(current);
    server.use(
      http.get('/api/admin/sites/huatian/topics/41/records', () => HttpResponse.json([
        { id: 12, revisionId: 4, revisionVersion: 3, actorId: 9, conclusion: 'REJECT', reason: '请补充事实来源', createdAt: '2026-02-03T01:00:00Z' },
      ])),
      http.post('/api/admin/sites/huatian/topics/41/preview', async ({ request }) => {
        const payload = await request.json() as TopicDocument;
        return HttpResponse.json({ ...current, ...payload, sections: [], seo: { effectiveTitle: payload.title, effectiveDescription: '', keywords: [], shareImageUrl: null } });
      }),
    );
    const { user } = renderEditor();

    expect(await screen.findByText('打回理由：请补充事实来源')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: '预览当前公开版本' }));

    expect(await screen.findByText('当前公开版本预览')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '预览未保存内容' })).toBeInTheDocument();
  });

  it('waits for an in-flight save before submitting the same document', async () => {
    const current = topic({ sections: [{ key: 'section-hero', layout: 'SINGLE', primary: { key: 'block-hero', type: 'HERO', title: '春季专题' }, secondary: null }] });
    useEditorHandlers(current);
    let finishSave: (() => void) | undefined;
    let submitted: Record<string, unknown> | null = null;
    server.use(
      http.put('/api/admin/sites/huatian/topics/41', () => new Promise<Response>(resolve => {
        finishSave = () => resolve(HttpResponse.json({ ...current, version: 3 }));
      })),
      http.post('/api/admin/sites/huatian/topics/41/submission', async ({ request }) => {
        submitted = await request.json() as Record<string, unknown>;
        return HttpResponse.json({ ...current, reviewState: 'IN_REVIEW', submittedBy: 7, version: 3 });
      }),
    );
    const prompt = vi.spyOn(window, 'prompt').mockReturnValue('请审核');
    try {
      const { user } = renderEditor();
      await user.click(await screen.findByRole('button', { name: '保存草稿' }));
      await waitFor(() => expect(finishSave).toBeDefined());
      await user.click(screen.getByRole('button', { name: '提交审核' }));
      expect(submitted).toBeNull();
      finishSave?.();
      await waitFor(() => expect(submitted).toEqual({ expectedVersion: 3, note: '请审核' }));
      expect(await screen.findByText('专题已提交独立审核')).toBeInTheDocument();
    } finally {
      prompt.mockRestore();
    }
  });

  it('records the submission note with the current version', async () => {
    const current = topic({ sections: [{ key: 'section-hero', layout: 'SINGLE', primary: { key: 'block-hero', type: 'HERO', title: '春季专题' }, secondary: null }] });
    useEditorHandlers(current);
    let submitted: Record<string, unknown> | null = null;
    server.use(http.post('/api/admin/sites/huatian/topics/41/submission', async ({ request }) => {
      submitted = await request.json() as Record<string, unknown>;
      return HttpResponse.json({ ...current, reviewState: 'IN_REVIEW', submittedBy: 7, version: 3 });
    }));
    const prompt = vi.spyOn(window, 'prompt').mockReturnValue('  请审核春季内容  ');
    try {
      const { user } = renderEditor();
      await user.click(await screen.findByRole('button', { name: '提交审核' }));
      await waitFor(() => expect(submitted).toEqual({ expectedVersion: 2, note: '请审核春季内容' }));
      expect(await screen.findByText('专题已提交独立审核')).toBeInTheDocument();
    } finally {
      prompt.mockRestore();
    }
  });
});
