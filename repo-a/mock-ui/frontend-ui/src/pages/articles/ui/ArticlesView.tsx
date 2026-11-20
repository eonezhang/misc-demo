import React, { useEffect, useState, useCallback } from 'react';
import { ArticleCard, type PublicArticleSummary } from '../../../entities/article';
import type { ColumnOption } from '../../../entities/site';
import type { PageResponse } from '../../../shared/api';
import { LoadingState, StatePanel, buttonClass } from '../../../shared/ui';
import type { ArticleListParamKey, ArticleListParams } from '../model/useArticleListParams';
import { Search, LayoutGrid, List, ArrowLeft, ArrowRight, X } from 'lucide-react';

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
      className="flex-1 flex items-center gap-2 h-10 px-3 rounded-lg bg-surface border border-line focus-within:border-line-strong transition-colors duration-150"
    >
      <Search className="size-4 text-fg-3 shrink-0" strokeWidth={1.5} />
      <input
        type="search"
        aria-label="按标题搜索"
        placeholder="按标题搜索"
        value={value}
        onChange={e => setValue(e.target.value)}
        className="bg-transparent text-sm w-full outline-none text-fg placeholder:text-fg-3"
      />
      {value ? (
        <button type="button" onClick={handleClear} className="text-meta text-fg-3 hover:text-fg transition-colors duration-150">
          清空
        </button>
      ) : null}
    </form>
  );
});

const chipClass = (active: boolean) =>
  `inline-flex items-center h-8 px-3 rounded-lg text-sm shrink-0 transition-colors duration-150 ${
    active ? 'bg-accent-soft text-accent-ink font-medium' : 'text-fg-2 hover:text-fg hover:bg-raised'
  }`;

const viewButtonClass = (active: boolean) =>
  `inline-flex items-center justify-center size-8 rounded-md transition-colors duration-150 ${
    active ? 'bg-surface text-fg shadow-sm shadow-black/5' : 'text-fg-3 hover:text-fg'
  }`;

const FilterTag: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <span className="inline-flex items-center gap-1 h-7 px-2 rounded-md bg-raised text-meta">
    <span className="text-fg-3">{label}</span>
    <span className="text-fg">{value}</span>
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
    <div className="flex flex-col gap-8">
      <header className="flex flex-col gap-2">
        <h1 className="font-serif text-3xl sm:text-4xl font-semibold text-fg">全部文章</h1>
        <p className="text-sm text-fg-2">
          本站已发布的文章
          {articlesData ? <span className="tabular-nums">，共 {articlesData.total} 篇</span> : null}
        </p>
      </header>

      <div className="flex flex-col gap-4 pb-6 border-b border-line">
        <div className="flex flex-col sm:flex-row gap-3 sm:items-center">
          <SearchBar initialValue={qParam} onSearch={handleSearch} />

          <div className="flex items-center gap-3 shrink-0">
            <select
              aria-label="排序"
              value={sortParam}
              onChange={e => updateParam('sort', e.target.value)}
              className="h-10 px-3 rounded-lg bg-surface border border-line text-sm text-fg outline-none cursor-pointer focus:border-line-strong"
            >
              <option value="-publishedAt">最新发布</option>
              <option value="publishedAt">最早发布</option>
              <option value="-views">阅读最多</option>
              <option value="views">阅读最少</option>
            </select>

            <div className="flex items-center gap-1 h-10 p-1 rounded-lg bg-raised border border-line" role="group" aria-label="视图">
              <button
                type="button"
                onClick={() => setViewMode('card')}
                className={viewButtonClass(viewMode === 'card')}
                aria-label="卡片视图"
                aria-pressed={viewMode === 'card'}
              >
                <LayoutGrid className="size-4" strokeWidth={1.5} />
              </button>
              <button
                type="button"
                onClick={() => setViewMode('list')}
                className={viewButtonClass(viewMode === 'list')}
                aria-label="列表视图"
                aria-pressed={viewMode === 'list'}
              >
                <List className="size-4" strokeWidth={1.5} />
              </button>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1 overflow-x-auto -mx-1 px-1" role="group" aria-label="栏目">
          <button type="button" onClick={() => updateParam('column', null)} className={chipClass(!columnCode)}>
            全部栏目
          </button>
          {allColumns.map(col => (
            <button
              key={col.code}
              type="button"
              onClick={() => updateParam('column', col.code)}
              className={`${chipClass(columnCode === col.code)} ${col.depth > 0 ? 'text-meta' : ''}`}
            >
              {col.name}
            </button>
          ))}
        </div>

        {hasActiveFilter ? (
          <div className="flex items-center gap-2 flex-wrap">
            {columnCode ? <FilterTag label="栏目" value={activeColumnName} /> : null}
            {tagSlug ? <FilterTag label="标签" value={`#${tagSlug}`} /> : null}
            {qParam ? <FilterTag label="标题包含" value={qParam} /> : null}
            <button
              type="button"
              onClick={handleResetFilters}
              className="inline-flex items-center gap-1 h-7 px-2 rounded-md text-meta text-fg-2 hover:text-fg hover:bg-raised transition-colors duration-150"
            >
              <X className="size-3.5" strokeWidth={1.5} />
              清除筛选
            </button>
          </div>
        ) : null}
      </div>

      {loading && !articlesData ? (
        <LoadingState message="正在加载文章" />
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
        <div className={`flex flex-col gap-12 transition-opacity duration-200 ${loading ? 'opacity-60 pointer-events-none' : ''}`}>
          {viewMode === 'card' ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-8 gap-y-12">
              {articlesData.items.map(art => (
                <ArticleCard key={art.slug} article={art} variant="card" />
              ))}
            </div>
          ) : (
            <div className="max-w-3xl -mt-6">
              {articlesData.items.map(art => (
                <ArticleCard key={art.slug} article={art} variant="list" />
              ))}
            </div>
          )}

          {articlesData.totalPages > 1 && (
            <nav className="flex items-center justify-between gap-4" aria-label="分页">
              <span className="text-meta text-fg-3 tabular-nums">
                第 {articlesData.page + 1} / {articlesData.totalPages} 页
              </span>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={articlesData.page <= 0}
                  onClick={() => updateParam('page', String(articlesData.page - 1))}
                  className={buttonClass('secondary')}
                >
                  <ArrowLeft className="size-4" strokeWidth={1.5} />
                  上一页
                </button>
                <button
                  type="button"
                  disabled={articlesData.page >= articlesData.totalPages - 1}
                  onClick={() => updateParam('page', String(articlesData.page + 1))}
                  className={buttonClass('secondary')}
                >
                  下一页
                  <ArrowRight className="size-4" strokeWidth={1.5} />
                </button>
              </div>
            </nav>
          )}
        </div>
      )}
    </div>
  );
};
