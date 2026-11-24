import React, { useEffect, useState, useCallback } from 'react';
import { ArticleCard, type PublicArticleSummary } from '../../../entities/article';
import type { ColumnOption } from '../../../entities/site';
import type { PageResponse } from '../../../shared/api';
import { Eyebrow, LoadingState, StatePanel, buttonClass, Pagination } from '../../../shared/ui';
import type { ArticleListParamKey, ArticleListParams } from '../model/useArticleListParams';
import { Search, LayoutGrid, List, X } from 'lucide-react';

interface SearchBarProps {
  initialValue: string;
  onSearch: (value: string | null) => void;
}

const SearchBar: React.FC<SearchBarProps> = React.memo(({ initialValue, onSearch }) => {
  const [value, setValue] = useState(initialValue);

  useEffect(() => {
    setValue(initialValue);
  }, [initialValue]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSearch(value.trim() || null);
  };

  const handleClear = () => {
    setValue('');
    onSearch(null);
  };

  return (
    <form
      onSubmit={handleSubmit}
      role="search"
      className="flex-1 flex items-center gap-[calc(var(--spacing)*8)] h-[calc(var(--spacing)*40)] px-[calc(var(--spacing)*12)] rounded-lg bg-input border border-border-input focus-within:border-accent transition-colors duration-150"
    >
      <Search className="size-[calc(var(--spacing)*16)] text-ink-tertiary shrink-0" strokeWidth={1.5} />
      <input
        type="search"
        aria-label="按标题搜索"
        placeholder="按标题搜索"
        value={value}
        onChange={e => setValue(e.target.value)}
        className="bg-transparent text-sm w-full text-ink placeholder:text-ink-placeholder"
      />
      {value ? (
        <button type="button" onClick={handleClear} className="text-xs text-ink-tertiary hover:text-ink transition-colors duration-150">
          清空
        </button>
      ) : null}
    </form>
  );
});

const chipClass = (active: boolean) =>
  `inline-flex items-center h-[calc(var(--spacing)*32)] px-[calc(var(--spacing)*12)] rounded-lg text-sm shrink-0 transition-colors duration-150 cursor-pointer ${
    active ? 'bg-aux-pink text-aux-pink-ink font-semibold' : 'text-ink-secondary hover:text-ink hover:bg-raised'
  }`;

const viewButtonClass = (active: boolean) =>
  `inline-flex items-center justify-center size-[calc(var(--spacing)*32)] rounded-md transition-colors duration-150 cursor-pointer ${
    active ? 'bg-surface text-ink shadow-sm' : 'text-ink-tertiary hover:text-ink'
  }`;

const FilterTag: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <span className="inline-flex items-center gap-[calc(var(--spacing)*4)] h-[calc(var(--spacing)*28)] px-[calc(var(--spacing)*10)] rounded-md bg-sunken text-xs">
    <span className="text-ink-tertiary">{label}</span>
    <span className="text-ink font-medium">{value}</span>
  </span>
);

interface ArticlesViewProps {
  filters: ArticleListParams;
  columns: ColumnOption[];
  activeColumnName: string;
  articlesData: PageResponse<PublicArticleSummary> | undefined;
  loading: boolean;
  error: string | null;
  onRetry: () => void;
  onParamChange: (key: ArticleListParamKey, value: string | null) => void;
  onResetFilters: () => void;
}

export const ArticlesView: React.FC<ArticlesViewProps> = ({
  filters,
  columns: allColumns,
  activeColumnName,
  articlesData,
  loading,
  error,
  onRetry,
  onParamChange: updateParam,
  onResetFilters: handleResetFilters,
}) => {
  const { columnCode, tagSlug, q: qParam, sort: sortParam } = filters;
  const [viewMode, setViewMode] = useState<'card' | 'list'>('card');

  const handleSearch = useCallback((val: string | null) => {
    updateParam('q', val);
  }, [updateParam]);

  const hasActiveFilter = Boolean(columnCode || tagSlug || qParam);

  return (
    <div className="shell page-shell flex flex-col gap-[calc(var(--spacing)*32)]">
      <header className="flex flex-col gap-[calc(var(--spacing)*8)]">
        <Eyebrow>All stories</Eyebrow>
        <h1 className="text-fluid-1 font-bold text-ink tracking-tight">全部文章</h1>
        <p className="text-sm text-ink-secondary">
          本站已发布的全部长文与深度观察
          {articlesData ? <span className="tabular-nums">，共 {articlesData.total} 篇</span> : null}
        </p>
      </header>

      <div className="flex flex-col gap-[calc(var(--spacing)*16)] pb-[calc(var(--spacing)*24)] border-b border-border-subtle">
        <div className="flex flex-col sm:flex-row gap-[calc(var(--spacing)*12)] sm:items-center">
          <SearchBar initialValue={qParam} onSearch={handleSearch} />

          <div className="flex items-center gap-[calc(var(--spacing)*12)] shrink-0">
            <select
              aria-label="排序"
              value={sortParam}
              onChange={e => updateParam('sort', e.target.value)}
              className="h-[calc(var(--spacing)*40)] px-[calc(var(--spacing)*12)] rounded-lg bg-surface border border-border-subtle text-sm text-ink cursor-pointer focus:border-border-strong"
            >
              <option value="-publishedAt">最新发布</option>
              <option value="publishedAt">最早发布</option>
              <option value="-views">阅读最多</option>
              <option value="views">阅读最少</option>
            </select>

            <div className="flex items-center gap-[calc(var(--spacing)*4)] h-[calc(var(--spacing)*40)] p-[calc(var(--spacing)*4)] rounded-lg bg-raised border border-border-subtle" role="group" aria-label="视图">
              <button
                type="button"
                onClick={() => setViewMode('card')}
                className={viewButtonClass(viewMode === 'card')}
                aria-label="卡片视图"
                aria-pressed={viewMode === 'card'}
              >
                <LayoutGrid className="size-[calc(var(--spacing)*16)]" strokeWidth={1.5} />
              </button>
              <button
                type="button"
                onClick={() => setViewMode('list')}
                className={viewButtonClass(viewMode === 'list')}
                aria-label="列表视图"
                aria-pressed={viewMode === 'list'}
              >
                <List className="size-[calc(var(--spacing)*16)]" strokeWidth={1.5} />
              </button>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-[calc(var(--spacing)*4)] overflow-x-auto -mx-[calc(var(--spacing)*4)] px-[calc(var(--spacing)*4)]" role="group" aria-label="栏目">
          <button type="button" onClick={() => updateParam('column', null)} className={chipClass(!columnCode)}>
            全部栏目
          </button>
          {allColumns.map(col => (
            <button
              key={col.code}
              type="button"
              onClick={() => updateParam('column', col.code)}
              className={`${chipClass(columnCode === col.code)} ${col.depth > 0 ? 'text-xs' : ''}`}
            >
              {col.name}
            </button>
          ))}
        </div>

        {hasActiveFilter ? (
          <div className="flex items-center gap-[calc(var(--spacing)*8)] flex-wrap">
            {columnCode ? <FilterTag label="栏目" value={activeColumnName} /> : null}
            {tagSlug ? <FilterTag label="标签" value={`#${tagSlug}`} /> : null}
            {qParam ? <FilterTag label="标题包含" value={qParam} /> : null}
            <button
              type="button"
              onClick={handleResetFilters}
              className="inline-flex items-center gap-[calc(var(--spacing)*4)] h-[calc(var(--spacing)*28)] px-[calc(var(--spacing)*10)] rounded-md text-xs text-ink-secondary hover:text-ink hover:bg-raised transition-colors duration-150 cursor-pointer"
            >
              <X className="size-[calc(var(--spacing)*14)]" strokeWidth={1.5} />
              清除筛选
            </button>
          </div>
        ) : null}
      </div>

      {loading && !articlesData ? (
        <LoadingState message="正在加载文章..." />
      ) : error && !articlesData ? (
        <StatePanel
          tone="danger"
          title="文章列表加载失败"
          description={error}
          action={<button type="button" onClick={onRetry} className={buttonClass('primary')}>重新加载</button>}
        />
      ) : !articlesData || articlesData.items.length === 0 ? (
        <StatePanel
          title="没有符合条件的文章"
          description="换一个搜索词，或清除筛选后再看看"
          action={
            hasActiveFilter ? (
              <button type="button" onClick={handleResetFilters} className={buttonClass('secondary')}>清除筛选</button>
            ) : undefined
          }
        />
      ) : (
        <div className={`flex flex-col gap-[calc(var(--spacing)*48)] transition-opacity duration-200 ${loading ? 'opacity-60 pointer-events-none' : ''}`}>
          {viewMode === 'card' ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-[calc(var(--spacing)*32)] gap-y-[calc(var(--spacing)*48)]">
              {articlesData.items.map(art => (
                <ArticleCard key={art.slug} article={art} variant="card" />
              ))}
            </div>
          ) : (
            <div className="max-w-3xl -mt-[calc(var(--spacing)*24)] divide-y divide-border-subtle">
              {articlesData.items.map(art => (
                <ArticleCard key={art.slug} article={art} variant="list" />
              ))}
            </div>
          )}

          {articlesData.totalPages > 1 && (
            <div className="flex flex-col sm:flex-row items-center justify-between gap-[calc(var(--spacing)*16)] pt-[calc(var(--spacing)*16)] border-t border-border-subtle">
              <span className="text-xs text-ink-tertiary tabular-nums">
                第 {articlesData.page + 1} / {articlesData.totalPages} 页
              </span>
              <Pagination
                currentPage={articlesData.page + 1}
                totalPages={articlesData.totalPages}
                onPageChange={p => updateParam('page', String(p - 1))}
              />
            </div>
          )}
        </div>
      )}
    </div>
  );
};

