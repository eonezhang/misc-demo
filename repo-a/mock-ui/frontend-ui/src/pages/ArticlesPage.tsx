import React, { useEffect, useState, useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';
import { publicApi } from '../api/client';
import { PageResponse, PublicArticleSummary } from '../api/types';
import { useSite } from '../components/SiteLayout';
import { ArticleCard } from '../components/ArticleCard';
import { Search, LayoutGrid, ListFilter, ArrowLeft, ArrowRight, RotateCcw } from 'lucide-react';

export const ArticlesPage: React.FC = () => {
  const { siteCode, navigation } = useSite();
  const [searchParams, setSearchParams] = useSearchParams();

  const columnCode = searchParams.get('column') || '';
  const tagSlug = searchParams.get('tag') || '';
  const qParam = searchParams.get('q') || '';
  const sortParam = searchParams.get('sort') || '-publishedAt';
  const pageParam = parseInt(searchParams.get('page') || '0', 10);

  const [articlesData, setArticlesData] = useState<PageResponse<PublicArticleSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [viewMode, setViewMode] = useState<'card' | 'list'>('card');
  const [searchInput, setSearchInput] = useState(qParam);

  const fetchArticles = useCallback(() => {
    setLoading(true);
    publicApi
      .getArticles(siteCode, {
        columnCode: columnCode || undefined,
        tagSlug: tagSlug || undefined,
        q: qParam || undefined,
        sort: sortParam,
        page: pageParam,
        size: 9,
      })
      .then(res => {
        setArticlesData(res);
        setLoading(false);
      })
      .catch(() => {
        setLoading(false);
      });
  }, [siteCode, columnCode, tagSlug, qParam, sortParam, pageParam]);

  useEffect(() => {
    fetchArticles();
  }, [fetchArticles]);

  const updateParam = (key: string, value: string | null) => {
    const sp = new URLSearchParams(searchParams);
    if (value) {
      sp.set(key, value);
    } else {
      sp.delete(key);
    }
    // 当重置筛选维度时，回到第 0 页
    if (key !== 'page') {
      sp.set('page', '0');
    }
    setSearchParams(sp);
  };

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    updateParam('q', searchInput.trim() || null);
  };

  const handleResetFilters = () => {
    setSearchInput('');
    const sp = new URLSearchParams();
    if (searchParams.get('site')) sp.set('site', searchParams.get('site')!);
    setSearchParams(sp);
  };

  // 扁平化栏目列表
  const allColumns: Array<{ code: string; name: string }> = [];
  navigation.forEach(parent => {
    allColumns.push({ code: parent.code, name: parent.name });
    if (parent.children) {
      parent.children.forEach(child => {
        allColumns.push({ code: child.code, name: `↳ ${child.name}` });
      });
    }
  });

  return (
    <div className="space-y-8">
      {/* 头部标题区 */}
      <div className="border-b border-[#e1e9db] pb-6">
        <p className="text-[11px] font-bold text-terracotta tracking-widest uppercase mb-1">
          Articles & Archives
        </p>
        <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink">
          内容文章库
        </h1>
        <p className="text-xs text-[#718672] mt-2 font-sans">
          浏览全站已上线的深度图文、专栏特写与生活故事。
        </p>
      </div>

      {/* 筛选与检索栏 */}
      <div className="bg-white p-5 rounded-2xl border border-[#e3ebdd] shadow-sm space-y-4">
        {/* 顶部搜索与排序 */}
        <div className="flex flex-col sm:flex-row gap-4 items-stretch sm:items-center justify-between">
          <form onSubmit={handleSearchSubmit} className="flex-1 flex items-center gap-2 bg-[#f4f7f0] rounded-xl px-4 py-2.5 border border-[#dee6da] focus-within:border-forest">
            <Search className="w-4 h-4 text-[#738875]" />
            <input
              type="search"
              placeholder="按标题搜索文章..."
              value={searchInput}
              onChange={e => setSearchInput(e.target.value)}
              className="bg-transparent text-xs sm:text-sm w-full outline-none text-ink placeholder:text-[#8ea090]"
            />
            {searchInput && (
              <button
                type="button"
                onClick={() => {
                  setSearchInput('');
                  updateParam('q', null);
                }}
                className="text-xs text-[#8da08e] hover:text-ink"
              >
                清空
              </button>
            )}
          </form>

          <div className="flex items-center gap-3 shrink-0">
            {/* 排序选择器 */}
            <select
              value={sortParam}
              onChange={e => updateParam('sort', e.target.value)}
              className="text-xs bg-[#f4f7f0] border border-[#dee6da] rounded-xl px-3 py-2.5 text-ink outline-none cursor-pointer focus:border-forest"
            >
              <option value="-publishedAt">最新上线 (降序)</option>
              <option value="publishedAt">最早发布 (升序)</option>
              <option value="-views">阅读量最多</option>
              <option value="views">阅读量最少</option>
            </select>

            {/* 视图切换 */}
            <div className="flex items-center bg-[#f4f7f0] border border-[#dee6da] rounded-xl p-1 gap-1">
              <button
                type="button"
                onClick={() => setViewMode('card')}
                className={`p-1.5 rounded-lg text-xs transition-colors ${
                  viewMode === 'card' ? 'bg-white shadow text-forest-dark' : 'text-[#8da08e] hover:text-ink'
                }`}
                title="网格卡片视图"
              >
                <LayoutGrid className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={() => setViewMode('list')}
                className={`p-1.5 rounded-lg text-xs transition-colors ${
                  viewMode === 'list' ? 'bg-white shadow text-forest-dark' : 'text-[#8da08e] hover:text-ink'
                }`}
                title="紧凑列表视图"
              >
                <ListFilter className="w-4 h-4" />
              </button>
            </div>
          </div>
        </div>

        {/* 栏目快捷过滤胶囊 */}
        <div className="pt-2 border-t border-[#f0f4ee] flex items-center gap-2 overflow-x-auto pb-1 text-xs">
          <span className="text-[#889d8a] font-semibold shrink-0 mr-1 text-[11px]">栏目:</span>
          <button
            type="button"
            onClick={() => updateParam('column', null)}
            className={`px-3 py-1.5 rounded-full font-medium shrink-0 transition-colors ${
              !columnCode ? 'bg-forest text-white' : 'bg-[#f0f4eb] text-[#5b735e] hover:bg-[#e4ecde]'
            }`}
          >
            全部栏目
          </button>
          {allColumns.map(col => (
            <button
              key={col.code}
              type="button"
              onClick={() => updateParam('column', col.code)}
              className={`px-3 py-1.5 rounded-full font-medium shrink-0 transition-colors ${
                columnCode === col.code ? 'bg-forest text-white' : 'bg-[#f0f4eb] text-[#5b735e] hover:bg-[#e4ecde]'
              }`}
            >
              {col.name}
            </button>
          ))}
        </div>

        {/* 活跃筛选指示 */}
        {(columnCode || tagSlug || qParam) && (
          <div className="pt-2 flex items-center justify-between text-xs text-[#6e8571] bg-forest-soft/60 px-3 py-1.5 rounded-lg">
            <div className="flex items-center gap-2 flex-wrap">
              <span>当前筛选条件:</span>
              {columnCode && <span className="bg-white px-2 py-0.5 rounded border border-[#dce6d8]">栏目: {columnCode}</span>}
              {tagSlug && <span className="bg-white px-2 py-0.5 rounded border border-[#dce6d8]">标签: #{tagSlug}</span>}
              {qParam && <span className="bg-white px-2 py-0.5 rounded border border-[#dce6d8]">标题包含: "{qParam}"</span>}
            </div>
            <button
              type="button"
              onClick={handleResetFilters}
              className="text-terracotta hover:underline inline-flex items-center gap-1 font-semibold"
            >
              <RotateCcw className="w-3 h-3" /> 重置所有
            </button>
          </div>
        )}
      </div>

      {/* 文章列表展示区 */}
      {loading ? (
        <div className="py-20 text-center">
          <div className="inline-block w-8 h-8 border-3 border-forest border-t-transparent rounded-full animate-spin mb-3" />
          <p className="text-xs text-[#7e9281]">正在加载文章内容...</p>
        </div>
      ) : !articlesData || articlesData.items.length === 0 ? (
        <div className="py-20 text-center bg-white rounded-2xl border border-[#e1e9db] p-8">
          <span className="text-4xl text-[#92a895] font-serif block mb-3">⌕</span>
          <h3 className="font-serif text-xl font-bold text-ink mb-1">未找到匹配的内容</h3>
          <p className="text-xs text-[#718774] mb-4">您可以尝试更换搜索词或重置筛选条件。</p>
          <button
            type="button"
            onClick={handleResetFilters}
            className="text-xs font-semibold bg-forest text-white px-4 py-2 rounded-full hover:bg-forest-dark"
          >
            清空所有筛选
          </button>
        </div>
      ) : (
        <div className="space-y-8">
          {viewMode === 'card' ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {articlesData.items.map(art => (
                <ArticleCard key={art.slug} article={art} variant="card" />
              ))}
            </div>
          ) : (
            <div className="bg-white rounded-2xl border border-[#e3ecde] p-2 sm:p-4 divide-y divide-[#edf3eb]">
              {articlesData.items.map(art => (
                <ArticleCard key={art.slug} article={art} variant="list" />
              ))}
            </div>
          )}

          {/* 分页控制条 */}
          {articlesData.totalPages > 1 && (
            <div className="flex items-center justify-between pt-6 border-t border-[#e2e9dc] text-xs">
              <span className="text-[#728775]">
                共 {articlesData.total} 篇文章 · 当前第 {articlesData.page + 1} / {articlesData.totalPages} 页
              </span>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={articlesData.page <= 0}
                  onClick={() => updateParam('page', String(articlesData.page - 1))}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-[#dbe4d7] bg-white disabled:opacity-40 disabled:cursor-not-allowed hover:bg-forest-soft text-ink font-medium"
                >
                  <ArrowLeft className="w-3.5 h-3.5" /> 上一页
                </button>
                <button
                  type="button"
                  disabled={articlesData.page >= articlesData.totalPages - 1}
                  onClick={() => updateParam('page', String(articlesData.page + 1))}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-[#dbe4d7] bg-white disabled:opacity-40 disabled:cursor-not-allowed hover:bg-forest-soft text-ink font-medium"
                >
                  下一页 <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
};
