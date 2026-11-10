import React, { useEffect, useState, useCallback } from 'react';
import { useAuth } from '../context/AuthContext';
import { adminApi, AdminApiError } from '../api/client';
import { ModuleItemCommand, ColumnItem, AdminArticle } from '../api/types';
import { ToastContainer, ToastMessage } from '../components/Toast';
import {
  ArrowUp,
  ArrowDown,
  Trash2,
  Save,
} from 'lucide-react';

export const HomepageLayoutPage: React.FC = () => {
  const { currentSite, hasPermission } = useAuth();

  const [version, setVersion] = useState(0);
  const [modules, setModules] = useState<ModuleItemCommand[]>([]);
  const [columns, setColumns] = useState<ColumnItem[]>([]);
  const [publishedArticles, setPublishedArticles] = useState<AdminArticle[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 4000);
  };

  const fetchLayoutAndData = useCallback(() => {
    setLoading(true);
    Promise.allSettled([
      adminApi.getHomepageLayout(currentSite),
      adminApi.getColumns(currentSite),
      adminApi.getArticleQueue(currentSite, { status: 'APPROVED', size: 50 }),
    ]).then(([layoutRes, colRes, artRes]) => {
      if (layoutRes.status === 'fulfilled') {
        setVersion(layoutRes.value.version);
        setModules(layoutRes.value.modules || []);
      }
      if (colRes.status === 'fulfilled') setColumns(colRes.value);
      if (artRes.status === 'fulfilled') setPublishedArticles(artRes.value.items);
      setLoading(false);
    });
  }, [currentSite]);

  useEffect(() => {
    fetchLayoutAndData();
  }, [fetchLayoutAndData]);

  // 模块重排
  const handleMove = (index: number, delta: number) => {
    const target = index + delta;
    if (target < 0 || target >= modules.length) return;
    const next = [...modules];
    const temp = next[index];
    next[index] = next[target];
    next[target] = temp;
    setModules(next);
  };

  // 添加模块
  const handleAddModule = (type: 'LATEST' | 'COLUMN' | 'FEATURED') => {
    if (type === 'LATEST') {
      setModules([...modules, { type: 'LATEST', size: 6 }]);
    } else if (type === 'COLUMN') {
      const defaultCol = columns[0]?.code || 'garden';
      setModules([...modules, { type: 'COLUMN', size: 4, columnCode: defaultCol, includeChildren: true }]);
    } else {
      setModules([...modules, { type: 'FEATURED', size: 3, articles: [] }]);
    }
  };

  // 删除模块
  const handleRemoveModule = (index: number) => {
    setModules(modules.filter((_, i) => i !== index));
  };

  // 保存版式
  const handleSave = async () => {
    setSaving(true);
    try {
      const updated = await adminApi.updateHomepageLayout(currentSite, {
        version,
        updatedAt: new Date().toISOString(),
        modules,
      });
      setVersion(updated.version);
      setModules(updated.modules);
      addToast('success', `首页版式已成功保存 (版本已更新至 v${updated.version})！前台即刻生效。`);
    } catch (err: unknown) {
      if (err instanceof AdminApiError && err.status === 409) {
        addToast('error', '版本冲突 (409)：首页版式已被他人更新，请刷新重试！');
      } else {
        addToast('error', (err as Error).message || '保存版式失败');
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={id => setToasts(t => t.filter(x => x.id !== id))} />

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Homepage Arrangement / 首页编排中心
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            首页版式编排器
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            按模块顺序动态拼装前台首页。当前版式版本号: <span className="font-mono font-bold text-forest">v{version}</span>
          </p>
        </div>

        {hasPermission('siteConfig:manage') && (
          <button
            type="button"
            disabled={saving}
            onClick={handleSave}
            className="inline-flex items-center gap-2 bg-forest hover:bg-forest-dark text-white px-5 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors disabled:opacity-50"
          >
            <Save className="w-4 h-4" />
            <span>{saving ? '保存中...' : '保存版式并发布'}</span>
          </button>
        )}
      </div>

      {/* 模块列表 */}
      <div className="space-y-4">
        {loading ? (
          <div className="py-20 text-center text-xs text-[#738875]">正在加载首页版式...</div>
        ) : modules.length === 0 ? (
          <div className="py-16 text-center bg-white rounded-2xl border border-[#e1e9db] p-8 text-xs text-[#778d79]">
            暂无编排模块，请从下方选择添加模块。
          </div>
        ) : (
          modules.map((mod, idx) => (
            <div
              key={idx}
              className="bg-white rounded-2xl border border-[#e2ebd9] p-5 shadow-sm space-y-4"
            >
              <div className="flex items-center justify-between border-b border-[#edf3ea] pb-3">
                <div className="flex items-center gap-3">
                  <span className="w-6 h-6 rounded-full bg-[#edf4eb] text-forest font-bold text-xs grid place-items-center">
                    {idx + 1}
                  </span>
                  <div>
                    <span className="font-serif font-bold text-sm text-ink">
                      {mod.type === 'FEATURED'
                        ? '★ 特刊精选模块 (FEATURED - 带大幅封面 Banner)'
                        : mod.type === 'LATEST'
                        ? '◷ 最新文章流动流 (LATEST)'
                        : '▧ 栏目专题精选 (COLUMN)'}
                    </span>
                    <span className="text-[10px] font-mono text-[#869988] ml-2">[{mod.type}]</span>
                  </div>
                </div>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    disabled={idx === 0}
                    onClick={() => handleMove(idx, -1)}
                    className="p-1 rounded-lg hover:bg-forest-soft text-[#617765] disabled:opacity-30"
                    title="上移"
                  >
                    <ArrowUp className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    disabled={idx === modules.length - 1}
                    onClick={() => handleMove(idx, 1)}
                    className="p-1 rounded-lg hover:bg-forest-soft text-[#617765] disabled:opacity-30"
                    title="下移"
                  >
                    <ArrowDown className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => handleRemoveModule(idx)}
                    className="p-1 rounded-lg hover:bg-red-50 text-red-600 ml-2"
                    title="移除"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>

              {/* 模块具体配置项 */}
              <div className="text-xs space-y-3">
                {mod.type === 'LATEST' && (
                  <div className="flex items-center gap-4">
                    <label className="font-semibold text-[#48614c]">展示条数 (1-20):</label>
                    <input
                      type="number"
                      min={1}
                      max={20}
                      value={mod.size || 6}
                      onChange={e => {
                        const val = parseInt(e.target.value, 10) || 6;
                        const next = [...modules];
                        next[idx].size = val;
                        setModules(next);
                      }}
                      className="w-20 px-3 py-1.5 rounded-lg border border-[#d6e0d3] outline-none"
                    />
                  </div>
                )}

                {mod.type === 'COLUMN' && (
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                    <div>
                      <label className="block font-semibold text-[#48614c] mb-1">选择专题栏目:</label>
                      <select
                        value={mod.columnCode || ''}
                        onChange={e => {
                          const next = [...modules];
                          next[idx].columnCode = e.target.value;
                          setModules(next);
                        }}
                        className="w-full px-3 py-1.5 rounded-lg border border-[#d6e0d3] outline-none"
                      >
                        {columns.map(c => (
                          <option key={c.id} value={c.code}>
                            {c.name} ({c.code})
                          </option>
                        ))}
                      </select>
                    </div>

                    <div>
                      <label className="block font-semibold text-[#48614c] mb-1">展示条数 (1-20):</label>
                      <input
                        type="number"
                        min={1}
                        max={20}
                        value={mod.size || 4}
                        onChange={e => {
                          const next = [...modules];
                          next[idx].size = parseInt(e.target.value, 10) || 4;
                          setModules(next);
                        }}
                        className="w-full px-3 py-1.5 rounded-lg border border-[#d6e0d3] outline-none"
                      />
                    </div>

                    <div className="flex items-center pt-5">
                      <label className="flex items-center gap-2 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={mod.includeChildren ?? true}
                          onChange={e => {
                            const next = [...modules];
                            next[idx].includeChildren = e.target.checked;
                            setModules(next);
                          }}
                          className="accent-forest"
                        />
                        <span className="text-ink">包含子栏目文章</span>
                      </label>
                    </div>
                  </div>
                )}

                {mod.type === 'FEATURED' && (
                  <div className="space-y-3">
                    <p className="text-[11px] text-[#718573]">
                      勾选想要展示在精选区已上线的文章，并可点选“横幅主图位（Banner）”：
                    </p>
                    <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2 max-h-48 overflow-y-auto p-2 bg-[#f8faf6] rounded-xl border border-[#e1e9db]">
                      {publishedArticles.map(art => {
                        const selected = mod.articles?.find(a => a.articleId === art.id);
                        return (
                          <div
                            key={art.id}
                            className={`p-2 rounded-lg border text-xs flex items-center justify-between ${
                              selected ? 'bg-forest-soft border-forest' : 'bg-white border-[#e2ebd9]'
                            }`}
                          >
                            <label className="flex items-center gap-2 truncate cursor-pointer flex-1">
                              <input
                                type="checkbox"
                                checked={Boolean(selected)}
                                onChange={e => {
                                  const next = [...modules];
                                  const currentArts = next[idx].articles || [];
                                  if (e.target.checked) {
                                    next[idx].articles = [...currentArts, { articleId: art.id, banner: false }];
                                  } else {
                                    next[idx].articles = currentArts.filter(a => a.articleId !== art.id);
                                  }
                                  setModules(next);
                                }}
                                className="accent-forest"
                              />
                              <span className="truncate">{art.title}</span>
                            </label>

                            {selected && (
                              <button
                                type="button"
                                onClick={() => {
                                  const next = [...modules];
                                  next[idx].articles = (next[idx].articles || []).map(a => ({
                                    ...a,
                                    banner: a.articleId === art.id ? !a.banner : false,
                                  }));
                                  setModules(next);
                                }}
                                className={`text-[10px] px-2 py-0.5 rounded ml-2 font-bold ${
                                  selected.banner ? 'bg-forest text-white' : 'bg-[#e5ece1] text-[#4f6b53]'
                                }`}
                              >
                                {selected.banner ? '★ 横幅主位' : '设为横幅'}
                              </button>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            </div>
          ))
        )}
      </div>

      {/* 底部新增模块按钮 */}
      {hasPermission('siteConfig:manage') && (
        <div className="p-4 bg-white rounded-2xl border border-[#e2ebd9] flex items-center justify-between gap-3 text-xs">
          <span className="font-semibold text-ink">添加新首页板块:</span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => handleAddModule('FEATURED')}
              className="px-3.5 py-2 rounded-xl bg-forest-soft hover:bg-forest-light text-forest font-semibold"
            >
              + 精选模块 (FEATURED)
            </button>
            <button
              type="button"
              onClick={() => handleAddModule('LATEST')}
              className="px-3.5 py-2 rounded-xl bg-forest-soft hover:bg-forest-light text-forest font-semibold"
            >
              + 最新文章模块 (LATEST)
            </button>
            <button
              type="button"
              onClick={() => handleAddModule('COLUMN')}
              className="px-3.5 py-2 rounded-xl bg-forest-soft hover:bg-forest-light text-forest font-semibold"
            >
              + 栏目模块 (COLUMN)
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
