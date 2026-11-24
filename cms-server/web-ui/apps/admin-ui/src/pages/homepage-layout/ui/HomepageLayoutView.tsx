import React from 'react';
import type { AdminArticle } from '../../../entities/article';
import type { ColumnItem } from '../../../entities/column';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '../../../shared/ui';
import type { HomepageModuleType, ModuleItemCommand } from '../model/types';
import { ChevronDown, ChevronUp, Plus, Save, Trash2 } from 'lucide-react';

interface HomepageLayoutViewProps {
  version: number;
  modules: ModuleItemCommand[];
  columns: ColumnItem[];
  publishedArticles: AdminArticle[];
  loading: boolean;
  saving: boolean;
  canManage: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onSave: () => void;
  onMoveModule: (index: number, delta: number) => void;
  onAddModule: (type: HomepageModuleType) => void;
  onRemoveModule: (index: number) => void;
  onUpdateModule: (index: number, patch: Partial<ModuleItemCommand>) => void;
  onToggleFeaturedArticle: (index: number, articleId: number, checked: boolean) => void;
  onToggleBanner: (index: number, articleId: number) => void;
}

const MODULE_META: Record<HomepageModuleType, { label: string; hint: string }> = {
  FEATURED: { label: '精选模块', hint: '带大幅封面横幅' },
  LATEST: { label: '最新文章', hint: '按发布时间滚动展示' },
  COLUMN: { label: '栏目专题', hint: '展示指定栏目的文章' },
};

const ADDABLE_MODULES: HomepageModuleType[] = ['FEATURED', 'LATEST', 'COLUMN'];

export const HomepageLayoutView: React.FC<HomepageLayoutViewProps> = ({
  version,
  modules,
  columns,
  publishedArticles,
  loading,
  saving,
  canManage,
  toasts,
  onDismissToast,
  onSave,
  onMoveModule,
  onAddModule,
  onRemoveModule,
  onUpdateModule,
  onToggleFeaturedArticle,
  onToggleBanner,
}) => {
  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="首页编排"
        description={
          <>
            按模块顺序拼装前台首页，当前版本 <span className="font-mono text-fg tabular-nums">v{version}</span>
          </>
        }
        actions={
          canManage && (
            <button type="button" disabled={saving} onClick={onSave} className={ui.btnPrimary}>
              <Save className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>{saving ? '保存中' : '保存并发布'}</span>
            </button>
          )
        }
      />

      {/* 模块列表 */}
      <div className="space-y-[var(--spacing-16)]">
        {loading ? (
          <div className={ui.empty}>正在加载首页版式</div>
        ) : modules.length === 0 ? (
          <div className={`${ui.card} ${ui.empty}`}>暂无模块，从下方添加</div>
        ) : (
          modules.map((mod, idx) => (
            <section key={idx} className={ui.card}>
              <div className={ui.cardHeader}>
                <div className="flex items-center gap-[var(--spacing-12)] min-w-0">
                  <span className={`${ui.tag} tabular-nums`}>{idx + 1}</span>
                  <h2 className={ui.cardTitle}>{MODULE_META[mod.type].label}</h2>
                  <span className={`${ui.hint} hidden sm:inline`}>{MODULE_META[mod.type].hint}</span>
                  <span className="font-mono text-meta text-fg-3">{mod.type}</span>
                </div>

                <div className="flex items-center gap-[var(--spacing-4)] shrink-0">
                  <button
                    type="button"
                    disabled={idx === 0}
                    onClick={() => onMoveModule(idx, -1)}
                    className={`${ui.btnGhost} ${ui.iconSm}`}
                    title="上移"
                    aria-label="上移"
                  >
                    <ChevronUp className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                  </button>
                  <button
                    type="button"
                    disabled={idx === modules.length - 1}
                    onClick={() => onMoveModule(idx, 1)}
                    className={`${ui.btnGhost} ${ui.iconSm}`}
                    title="下移"
                    aria-label="下移"
                  >
                    <ChevronDown className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                  </button>
                  <button
                    type="button"
                    onClick={() => onRemoveModule(idx)}
                    className={`${ui.btnDangerGhost} ${ui.iconSm} ml-[var(--spacing-8)]`}
                    title="移除"
                    aria-label="移除"
                  >
                    <Trash2 className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                  </button>
                </div>
              </div>

              {/* 模块配置 */}
              <div className="px-[var(--spacing-20)] py-[var(--spacing-16)]">
                {mod.type === 'LATEST' && (
                  <div className="max-w-[calc(var(--spacing)*160)]">
                    <label htmlFor={`mod-${idx}-size`} className={ui.label}>展示条数</label>
                    <input
                      id={`mod-${idx}-size`}
                      type="number"
                      min={1}
                      max={20}
                      value={mod.size || 6}
                      onChange={e => {
                        const val = parseInt(e.target.value, 10) || 6;
                        onUpdateModule(idx, { size: val });
                      }}
                      className={`${ui.input} tabular-nums`}
                    />
                    <p className={`${ui.hint} mt-[var(--spacing-6)]`}>1–20 条</p>
                  </div>
                )}

                {mod.type === 'COLUMN' && (
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-[var(--spacing-16)] items-start">
                    <div>
                      <label htmlFor={`mod-${idx}-column`} className={ui.label}>栏目</label>
                      <select
                        id={`mod-${idx}-column`}
                        value={mod.columnCode || ''}
                        onChange={e => onUpdateModule(idx, { columnCode: e.target.value })}
                        className={ui.input}
                      >
                        {columns.map(c => (
                          <option key={c.id} value={c.code}>
                            {c.name}（{c.code}）
                          </option>
                        ))}
                      </select>
                    </div>

                    <div>
                      <label htmlFor={`mod-${idx}-size`} className={ui.label}>展示条数</label>
                      <input
                        id={`mod-${idx}-size`}
                        type="number"
                        min={1}
                        max={20}
                        value={mod.size || 4}
                        onChange={e => onUpdateModule(idx, { size: parseInt(e.target.value, 10) || 4 })}
                        className={`${ui.input} tabular-nums`}
                      />
                      <p className={`${ui.hint} mt-[var(--spacing-6)]`}>1–20 条</p>
                    </div>

                    <div>
                      <span className={ui.label}>范围</span>
                      <label className="flex items-center gap-[var(--spacing-8)] h-[calc(var(--spacing)*36)] cursor-pointer text-sm text-fg">
                        <input
                          type="checkbox"
                          checked={mod.includeChildren ?? true}
                          onChange={e => onUpdateModule(idx, { includeChildren: e.target.checked })}
                          className="accent-forest"
                        />
                        <span>包含子栏目文章</span>
                      </label>
                    </div>
                  </div>
                )}

                {mod.type === 'FEATURED' && (
                  <div className="space-y-[var(--spacing-12)]">
                    <p className={ui.hint}>勾选要在精选区展示的已上线文章，可将其中一篇设为横幅主图</p>
                    <ul className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-[var(--spacing-8)] max-h-[calc(var(--spacing)*208)] overflow-y-auto">
                      {publishedArticles.map(art => {
                        const selected = mod.articles?.find(a => a.articleId === art.id);
                        return (
                          <li
                            key={art.id}
                            className={`h-[var(--spacing-40)] pl-[var(--spacing-12)] pr-[var(--spacing-4)] rounded-lg border flex items-center justify-between gap-[var(--spacing-8)] transition-colors duration-150 ${
                              selected ? 'bg-forest-soft border-forest' : 'bg-surface border-line'
                            }`}
                          >
                            <label className="flex items-center gap-[var(--spacing-8)] min-w-0 flex-1 cursor-pointer text-sm text-fg">
                              <input
                                type="checkbox"
                                checked={Boolean(selected)}
                                onChange={e => onToggleFeaturedArticle(idx, art.id, e.target.checked)}
                                className="accent-forest"
                              />
                              <span className="truncate">{art.title}</span>
                            </label>

                            {selected && (
                              <button
                                type="button"
                                onClick={() => onToggleBanner(idx, art.id)}
                                aria-pressed={Boolean(selected.banner)}
                                className={`inline-flex items-center h-[var(--spacing-28)] px-[var(--spacing-8)] rounded-md text-xs shrink-0 transition-colors duration-150 ${
                                  selected.banner
                                    ? 'bg-accent text-on-accent hover:bg-accent-hover'
                                    : 'bg-surface text-fg-2 border border-line-strong hover:bg-raised'
                                }`}
                              >
                                {selected.banner ? '横幅主图' : '设为横幅'}
                              </button>
                            )}
                          </li>
                        );
                      })}
                    </ul>
                  </div>
                )}
              </div>
            </section>
          ))
        )}
      </div>

      {/* 新增模块 */}
      {canManage && (
        <div className={`${ui.card} px-[var(--spacing-20)] py-[var(--spacing-16)] flex flex-col sm:flex-row sm:items-center justify-between gap-[var(--spacing-12)]`}>
          <span className="text-sm font-medium text-fg">添加模块</span>
          <div className="flex flex-wrap items-center gap-[var(--spacing-8)]">
            {ADDABLE_MODULES.map(type => (
              <button key={type} type="button" onClick={() => onAddModule(type)} className={ui.btnSecondary}>
                <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                <span>{MODULE_META[type].label}</span>
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
