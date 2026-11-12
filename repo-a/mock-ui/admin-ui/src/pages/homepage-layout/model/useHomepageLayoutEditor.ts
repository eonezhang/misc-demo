import { useCallback, useState } from 'react';
import type { HomepageLayoutData, HomepageModuleType, ModuleItemCommand } from './types';

interface EditorState {
  seed: HomepageLayoutData | undefined;
  version: number;
  modules: ModuleItemCommand[];
}

function seedFrom(layout: HomepageLayoutData | undefined): EditorState {
  return { seed: layout, version: layout?.version ?? 0, modules: layout?.modules ?? [] };
}

// 本地可编辑的模块列表；服务端版式（含切换站点）变化时重新播种
export function useHomepageLayoutEditor(layout: HomepageLayoutData | undefined) {
  const [state, setState] = useState(() => seedFrom(layout));
  if (state.seed !== layout) {
    setState(seedFrom(layout));
  }

  const setModules = useCallback((update: (modules: ModuleItemCommand[]) => ModuleItemCommand[]) => {
    setState(prev => ({ ...prev, modules: update(prev.modules) }));
  }, []);

  const replace = useCallback((saved: HomepageLayoutData) => {
    setState(prev => ({ ...prev, version: saved.version, modules: saved.modules }));
  }, []);

  const moveModule = useCallback(
    (index: number, delta: number) =>
      setModules(modules => {
        const target = index + delta;
        if (target < 0 || target >= modules.length) return modules;
        const next = [...modules];
        [next[index], next[target]] = [next[target], next[index]];
        return next;
      }),
    [setModules]
  );

  const addModule = useCallback(
    (type: HomepageModuleType, defaultColumnCode: string) =>
      setModules(modules => {
        if (type === 'LATEST') return [...modules, { type: 'LATEST', size: 6 }];
        if (type === 'COLUMN') {
          return [...modules, { type: 'COLUMN', size: 4, columnCode: defaultColumnCode, includeChildren: true }];
        }
        return [...modules, { type: 'FEATURED', size: 3, articles: [] }];
      }),
    [setModules]
  );

  const removeModule = useCallback(
    (index: number) => setModules(modules => modules.filter((_, i) => i !== index)),
    [setModules]
  );

  // 服务端缓存数据是冻结对象，必须不可变更新
  const updateModule = useCallback(
    (index: number, patch: Partial<ModuleItemCommand>) =>
      setModules(modules => modules.map((m, i) => (i === index ? { ...m, ...patch } : m))),
    [setModules]
  );

  const toggleFeaturedArticle = useCallback(
    (index: number, articleId: number, checked: boolean) =>
      setModules(modules =>
        modules.map((m, i) => {
          if (i !== index) return m;
          const currentArts = m.articles || [];
          return {
            ...m,
            articles: checked
              ? [...currentArts, { articleId, banner: false }]
              : currentArts.filter(a => a.articleId !== articleId),
          };
        })
      ),
    [setModules]
  );

  const toggleBanner = useCallback(
    (index: number, articleId: number) =>
      setModules(modules =>
        modules.map((m, i) =>
          i !== index
            ? m
            : {
                ...m,
                articles: (m.articles || []).map(a => ({
                  ...a,
                  banner: a.articleId === articleId ? !a.banner : false,
                })),
              }
        )
      ),
    [setModules]
  );

  return {
    version: state.version,
    modules: state.modules,
    replace,
    moveModule,
    addModule,
    removeModule,
    updateModule,
    toggleFeaturedArticle,
    toggleBanner,
  };
}
