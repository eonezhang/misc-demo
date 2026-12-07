import { act, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { describe, expect, it, vi } from 'vitest';
import type { AdminTopic } from '../src/entities/topic';
import { useTopicWorkspace } from '../src/pages/topic-editor/model/useTopicWorkspace';
import { renderHookWithProviders, server } from './test-utils';

function topic(overrides: Partial<AdminTopic> = {}): AdminTopic {
  return {
    id: 12,
    title: '已保存专题',
    slug: 'spring',
    summary: '摘要',
    coverMediaId: null,
    presentation: { theme: 'SITE_DEFAULT', width: 'NORMAL' },
    sections: [],
    seo: { title: '', description: '', keywords: [], shareImageMediaId: null },
    publicationState: 'NOT_PUBLISHED',
    reviewState: 'DRAFT',
    version: 1,
    authorId: 7,
    authorUsername: 'demo-editor',
    createdAt: '2026-12-01T08:00:00Z',
    updatedAt: '2026-12-01T08:00:00Z',
    active: true,
    warnings: [],
    ...overrides,
  };
}

describe('topic workspace permissions', () => {
  it('does not mutate or save a draft without ownership and update permission', async () => {
    let updates = 0;
    server.use(
      http.get('/api/admin/sites/huatian/topics/12', () => HttpResponse.json(topic())),
      http.put('/api/admin/sites/huatian/topics/12', () => {
        updates += 1;
        return HttpResponse.json(topic({ version: 2 }));
      }),
    );
    const { result } = renderHookWithProviders(() => useTopicWorkspace({
      siteCode: 'huatian', topicId: 12, canCreate: false, canUpdate: false, actorId: 8,
    }), { withRouter: false });
    await waitFor(() => expect(result.current.topic?.id).toBe(12));
    expect(result.current.editable).toBe(false);
    act(() => result.current.changeDocument(previous => ({ ...previous, title: '越权修改' })));
    expect(result.current.document.title).toBe('已保存专题');
    await act(async () => expect(await result.current.save()).toBeNull());
    expect(updates).toBe(0);
  });
});

describe('topic workspace lifecycle', () => {
  it('preserves local content and blocks overwrites after a version conflict', async () => {
    server.use(
      http.get('/api/admin/sites/huatian/topics/12', () => HttpResponse.json(topic())),
      http.put('/api/admin/sites/huatian/topics/12', () => HttpResponse.json({
        status: 409, title: 'Conflict', detail: '他人已更新', code: 'TOPIC_VERSION_CONFLICT', currentVersion: 2,
      }, { status: 409 })),
    );
    const { result } = renderHookWithProviders(() => useTopicWorkspace({
      siteCode: 'huatian', topicId: 12, canCreate: false, canUpdate: true, actorId: 7,
    }), { withRouter: false });
    await waitFor(() => expect(result.current.topic?.id).toBe(12));
    act(() => result.current.changeDocument(previous => ({ ...previous, title: '保留这份本地修改' })));
    await act(async () => expect(await result.current.save()).toBeNull());
    expect(result.current.saveState).toBe('conflict');
    expect(result.current.document.title).toBe('保留这份本地修改');
    expect(result.current.version).toBe(1);
    expect(result.current.message).toContain('不会自动覆盖');
    act(() => result.current.changeDocument(previous => ({ ...previous, title: '不应覆盖冲突状态' })));
    expect(result.current.document.title).toBe('保留这份本地修改');
  });

  it('saves the latest edit after an in-flight request outlasts the autosave debounce', async () => {
    try {
      let finishFirstSave: (() => void) | undefined;
      const titles: string[] = [];
      server.use(
        http.get('/api/admin/sites/huatian/topics/12', () => HttpResponse.json(topic())),
        http.put('/api/admin/sites/huatian/topics/12', async ({ request }) => {
          const payload = await request.json() as { title: string; expectedVersion: number };
          titles.push(payload.title);
          if (titles.length === 1) {
            return new Promise<Response>(resolve => {
              finishFirstSave = () => resolve(HttpResponse.json(topic({ title: payload.title, version: 2 })));
            });
          }
          return HttpResponse.json(topic({ title: payload.title, version: 3 }));
        }),
      );
      const { result } = renderHookWithProviders(() => useTopicWorkspace({
        siteCode: 'huatian', topicId: 12, canCreate: false, canUpdate: true, actorId: 7,
      }), { withRouter: false });
      await waitFor(() => expect(result.current.topic?.id).toBe(12));
      vi.useFakeTimers();
      expect(result.current.editable).toBe(true);
      act(() => result.current.changeDocument(previous => ({ ...previous, title: '第一次输入' })));
      let firstSave: Promise<AdminTopic | null> | undefined;
      act(() => { firstSave = result.current.save(); });
      await act(() => vi.advanceTimersByTimeAsync(0));
      act(() => result.current.changeDocument(previous => ({ ...previous, title: '保存中继续输入' })));
      await act(() => vi.advanceTimersByTimeAsync(2100));
      expect(titles).toEqual(['第一次输入']);
      act(() => finishFirstSave?.());
      await act(async () => { await firstSave; });
      await act(() => vi.advanceTimersByTimeAsync(2100));
      await act(async () => {
        for (let attempt = 0; attempt < 10 && titles.length < 2; attempt += 1) {
          await vi.advanceTimersByTimeAsync(50);
        }
      });
      expect(titles).toEqual(['第一次输入', '保存中继续输入']);
      await act(() => vi.advanceTimersByTimeAsync(0));
      expect(result.current.saveState).toBe('clean');
      expect(result.current.document.title).toBe('保存中继续输入');
      expect(result.current.version).toBe(3);
      await act(async () => expect(await result.current.saveAndWait()).toMatchObject({ version: 3 }));
      expect(titles).toEqual(['第一次输入', '保存中继续输入']);
    } finally {
      vi.useRealTimers();
    }
  });

  it('warns before unloading while a save is still in flight', async () => {
    let finishSave: (() => void) | undefined;
    server.use(
      http.get('/api/admin/sites/huatian/topics/12', () => HttpResponse.json(topic())),
      http.put('/api/admin/sites/huatian/topics/12', () => new Promise<Response>(resolve => {
        finishSave = () => resolve(HttpResponse.json(topic({ version: 2 })));
      })),
    );
    const { result } = renderHookWithProviders(() => useTopicWorkspace({
      siteCode: 'huatian', topicId: 12, canCreate: false, canUpdate: true, actorId: 7,
    }), { withRouter: false });
    await waitFor(() => expect(result.current.topic?.id).toBe(12));
    act(() => result.current.changeDocument(previous => ({ ...previous, title: '等待保存' })));
    let saving: Promise<AdminTopic | null> | undefined;
    act(() => { saving = result.current.save(); });
    await waitFor(() => expect(finishSave).toBeDefined());

    const duringSave = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(duringSave);
    expect(duringSave.defaultPrevented).toBe(true);

    act(() => finishSave?.());
    await act(async () => { await saving; });
    const afterSave = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(afterSave);
    expect(afterSave.defaultPrevented).toBe(false);
  });

  it('clears the previous site immediately and ignores its late save response', async () => {
    let finishSave: (() => void) | undefined;
    server.use(
      http.get('/api/admin/sites/:siteCode/topics/12', ({ params }) => HttpResponse.json(topic({ title: `${String(params.siteCode)} 的专题` }))),
      http.put('/api/admin/sites/huatian/topics/12', () => new Promise<Response>(resolve => {
        finishSave = () => resolve(HttpResponse.json(topic({ title: '旧站点迟到响应', version: 2 })));
      })),
    );
    const initialProps = { siteCode: 'huatian', topicId: 12, canCreate: false, canUpdate: true, actorId: 7 };
    const { result, rerender } = renderHookWithProviders((props: typeof initialProps) => useTopicWorkspace(props), { withRouter: false, initialProps });
    await waitFor(() => expect(result.current.document.title).toBe('huatian 的专题'));
    act(() => result.current.changeDocument(previous => ({ ...previous, title: '旧站点未保存' })));
    let saving: Promise<AdminTopic | null> | undefined;
    act(() => { saving = result.current.save(); });
    await waitFor(() => expect(finishSave).toBeDefined());
    rerender({ ...initialProps, siteCode: 'other' });
    expect(result.current.document.title).toBe('');
    expect(result.current.topic).toBeNull();
    act(() => finishSave?.());
    await act(async () => { await saving; });
    expect(result.current.topic).toBeNull();
    expect(result.current.document.title).not.toBe('旧站点迟到响应');
    await waitFor(() => expect(result.current.document.title).toBe('other 的专题'));
  });
});
