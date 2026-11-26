"use client";

import { useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";

import { ArticleCard } from "@/components/ArticleCard";
import { Eyebrow } from "@/components/ui/Eyebrow";
import { cn } from "@/lib/cn";
import type { HomepageFeedArticle } from "@/lib/homepage";

type HomeFeedProps = {
  articles: HomepageFeedArticle[];
};

type ViewMode = "card" | "text";
type SortOrder = "latest" | "title";

export function HomeFeed({ articles }: HomeFeedProps) {
  const [viewMode, setViewMode] = useState<ViewMode>("card");
  const [activeFilter, setActiveFilter] = useState("全部");
  const [sortOrder, setSortOrder] = useState<SortOrder>("latest");
  const [pageSize, setPageSize] = useState(3);
  const [currentPage, setCurrentPage] = useState(1);

  const categories = ["全部", ...new Set(articles.map((article) => article.columnLabel))];
  const filteredArticles = articles.filter(
    (article) => activeFilter === "全部" || article.columnLabel === activeFilter,
  );
  const sortedArticles = [...filteredArticles].sort((left, right) =>
    sortOrder === "title"
      ? left.title.localeCompare(right.title, "zh-CN")
      : Date.parse(right.publishedAt) - Date.parse(left.publishedAt),
  );

  const totalArticles = sortedArticles.length;
  const totalPages = Math.max(1, Math.ceil(totalArticles / pageSize));
  const safePage = Math.min(currentPage, totalPages);
  const startIndex = (safePage - 1) * pageSize;
  const visibleArticles = sortedArticles.slice(startIndex, startIndex + pageSize);
  const displayStart = totalArticles === 0 ? 0 : startIndex + 1;
  const displayEnd = Math.min(safePage * pageSize, totalArticles);

  return (
    <div id="latest-content" className="scroll-mt-[calc(var(--spacing)*96)]">
      <div className="mb-[var(--spacing-20)] flex items-center justify-between gap-[var(--spacing-16)] border-b border-border-subtle pb-[var(--spacing-16)]">
        <div>
          <Eyebrow>Fresh reading</Eyebrow>
          <h2 className="text-section font-bold text-ink">最新内容</h2>
        </div>
        <div
          className="inline-flex rounded-lg border border-border-subtle bg-surface p-[calc(var(--spacing)*3)] select-none"
          role="group"
          aria-label="列表展示方式"
        >
          {([
            ["card", "图文"],
            ["text", "纯文字"],
          ] as const).map(([mode, label]) => (
            <button
              key={mode}
              type="button"
              onClick={() => setViewMode(mode)}
              aria-pressed={viewMode === mode}
              className={cn(
                "min-h-[calc(var(--spacing)*34)] cursor-pointer rounded-sm px-[var(--spacing-14)] text-sm font-semibold transition-colors",
                viewMode === mode
                  ? "bg-ink text-ink-inverse"
                  : "text-ink-secondary hover:text-ink",
              )}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      <div className="mb-[var(--spacing-14)] flex flex-col justify-between gap-[var(--spacing-20)] sm:flex-row sm:items-center">
        <div className="flex flex-wrap gap-[var(--spacing-8)]" role="group" aria-label="内容筛选">
          {categories.map((category) => {
            const isActive = category === activeFilter;
            return (
              <button
                key={category}
                type="button"
                onClick={() => {
                  setActiveFilter(category);
                  setCurrentPage(1);
                }}
                aria-pressed={isActive}
                className={cn(
                  "min-h-[calc(var(--spacing)*34)] cursor-pointer rounded-pill border px-[calc(var(--spacing)*13)] text-sm transition-colors select-none",
                  isActive
                    ? "border-accent bg-aux-pink font-bold text-aux-pink-ink"
                    : "border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink",
                )}
              >
                {category}
              </button>
            );
          })}
        </div>

        <label className="inline-flex items-center gap-[var(--spacing-8)] self-end whitespace-nowrap text-sm text-ink-tertiary sm:self-auto">
          <span>排序</span>
          <select
            value={sortOrder}
            onChange={(event) => {
              setSortOrder(event.target.value as SortOrder);
              setCurrentPage(1);
            }}
            className="min-h-[var(--input-height-sm)] cursor-pointer rounded-sm border border-border-subtle bg-surface px-[var(--spacing-10)] text-sm text-ink"
          >
            <option value="latest">最新发布</option>
            <option value="title">标题排序</option>
          </select>
        </label>
      </div>

      <div className="min-h-[calc(var(--spacing)*200)] border-t border-border-subtle">
        {visibleArticles.length > 0 ? (
          visibleArticles.map((article) => (
            <ArticleCard
              key={article.slug}
              article={article}
              variant={viewMode === "card" ? "feed" : "list"}
            />
          ))
        ) : (
          <div className="px-[var(--spacing-24)] py-[var(--spacing-56)] text-center text-ink-secondary">
            <strong className="mb-[var(--spacing-8)] block text-[calc(var(--spacing)*17)] font-bold text-ink">
              没有找到相关内容
            </strong>
            <p className="text-md">尝试切换分类或重置筛选条件</p>
          </div>
        )}
      </div>

      {totalArticles > 0 ? (
        <div className="flex flex-col items-center justify-between gap-[var(--spacing-14)] pt-[var(--spacing-4)] sm:flex-row">
          <label className="inline-flex items-center gap-[var(--spacing-8)] whitespace-nowrap text-sm text-ink-tertiary">
            <span>每页显示</span>
            <select
              value={pageSize}
              onChange={(event) => {
                setPageSize(Number(event.target.value));
                setCurrentPage(1);
              }}
              className="min-h-[var(--input-height-sm)] cursor-pointer rounded-sm border border-border-subtle bg-surface px-[var(--spacing-10)] text-sm text-ink"
            >
              <option value="2">2 条</option>
              <option value="3">3 条</option>
              <option value="6">6 条</option>
            </select>
          </label>
          <p className="m-0 text-xs text-ink-tertiary tabular-nums">
            第 {displayStart}–{displayEnd} 条，共 {totalArticles} 条
          </p>
          <nav className="flex items-center gap-[var(--spacing-6)]" aria-label="分页导航">
            <button
              type="button"
              onClick={() => setCurrentPage((page) => Math.max(1, page - 1))}
              disabled={safePage === 1}
              aria-label="上一页"
              className="grid size-[calc(var(--spacing)*36)] cursor-pointer place-items-center rounded-sm border border-border-subtle text-ink-secondary transition-colors hover:border-border-strong hover:text-ink disabled:cursor-not-allowed disabled:opacity-50"
            >
              <ChevronLeft className="size-[var(--icon-size-xs)]" aria-hidden="true" />
            </button>
            <span className="min-w-[calc(var(--spacing)*62)] text-center text-sm text-ink-tertiary tabular-nums">
              {safePage} / {totalPages}
            </span>
            <button
              type="button"
              onClick={() => setCurrentPage((page) => Math.min(totalPages, page + 1))}
              disabled={safePage === totalPages}
              aria-label="下一页"
              className="grid size-[calc(var(--spacing)*36)] cursor-pointer place-items-center rounded-sm border border-border-subtle text-ink-secondary transition-colors hover:border-border-strong hover:text-ink disabled:cursor-not-allowed disabled:opacity-50"
            >
              <ChevronRight className="size-[var(--icon-size-xs)]" aria-hidden="true" />
            </button>
          </nav>
        </div>
      ) : null}
    </div>
  );
}
