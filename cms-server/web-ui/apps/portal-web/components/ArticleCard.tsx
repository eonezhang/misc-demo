"use client";

import React from "react";
import { Lock } from "lucide-react";
import Link from "next/link";

import { ArticleImage } from "@/components/ArticleImage";
import { Tag, categoryToTagTone } from "@/components/ui/Tag";
import { articlePath, formatPublishedAt } from "@/lib/format";
import type { CardArticle } from "@/lib/homepage";

interface ArticleCardProps {
  article: CardArticle & { columnLabel?: string };
  variant?: "card" | "feed" | "list" | "hero";
  priority?: boolean;
}

const SubscribedMark = () => (
  <span className="inline-flex items-center gap-[var(--spacing-4)] font-semibold text-accent">
    <Lock className="size-[var(--spacing-14)]" strokeWidth={1.5} aria-hidden="true" />
    订阅内容
  </span>
);

export const ArticleCard = React.memo<ArticleCardProps>(function ArticleCard({
  article,
  variant = "card",
  priority = false,
}) {
  const isSubscribed = article.accessPolicy === "SUBSCRIBED";
  const formattedDate = formatPublishedAt(article.publishedAt, "short");
  const href = articlePath(article.slug);
  const categoryLabel = article.columnLabel?.trim() || article.columnCode;

  const meta = (
    <div className="flex flex-wrap items-center gap-[var(--spacing-12)] text-xs text-ink-tertiary tabular-nums">
      <span>{formattedDate}</span>
      {isSubscribed ? <SubscribedMark /> : null}
    </div>
  );

  if (variant === "hero") {
    return (
      <article className="group overflow-hidden rounded-[calc(var(--spacing)*24)] border border-border-subtle bg-surface shadow-e3">
        <Link
          href={href}
          tabIndex={-1}
          aria-hidden="true"
          className="block aspect-[5/3] overflow-hidden bg-sunken"
        >
          <ArticleImage
            src={article.coverMediaUrl}
            columnCode={article.columnCode}
            alt=""
            loading={priority ? "eager" : "lazy"}
            fetchPriority={priority ? "high" : "auto"}
            decoding="async"
            className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-[1.02]"
          />
        </Link>
        <div className="p-[var(--spacing-20)] sm:px-[calc(var(--spacing)*28)] sm:pt-[calc(var(--spacing)*26)] sm:pb-[calc(var(--spacing)*30)]">
          <Tag tone="coral">编辑精选</Tag>
          <h2 className="mt-[var(--spacing-14)] mb-[var(--spacing-10)] text-card-title leading-snug font-bold text-ink">
            <Link href={href} className="transition-colors hover:text-accent">
              {article.title}
            </Link>
          </h2>
          {article.summary ? (
            <p className="mb-[var(--spacing-16)] line-clamp-1 text-lg leading-relaxed text-ink-secondary">
              {article.summary}
            </p>
          ) : null}
          <div className="flex flex-wrap items-center gap-[var(--spacing-8)] text-sm text-ink-tertiary tabular-nums">
            {categoryLabel ? <span>{categoryLabel}</span> : null}
            <span aria-hidden="true">·</span>
            {meta}
          </div>
        </div>
      </article>
    );
  }

  if (variant === "feed") {
    return (
      <article className="group grid grid-cols-[calc(var(--spacing)*112)_minmax(0,1fr)] gap-[calc(var(--spacing)*13)] border-b border-border-subtle py-[calc(var(--spacing)*17)] transition-colors duration-fast hover:bg-surface-hover sm:grid-cols-[calc(var(--spacing)*172)_minmax(0,1fr)] sm:gap-[calc(var(--spacing)*22)] sm:py-[calc(var(--spacing)*22)]">
        <Link
          href={href}
          tabIndex={-1}
          aria-hidden="true"
          className="h-[calc(var(--spacing)*86)] w-[calc(var(--spacing)*112)] shrink-0 overflow-hidden rounded-[calc(var(--spacing)*13)] border border-thumb-border bg-sunken sm:h-[calc(var(--spacing)*112)] sm:w-[calc(var(--spacing)*172)]"
        >
          <ArticleImage
            src={article.coverMediaUrl}
            columnCode={article.columnCode}
            alt=""
            loading="lazy"
            decoding="async"
            className="h-full w-full object-cover"
          />
        </Link>
        <div className="flex min-w-0 flex-col items-start">
          {categoryLabel ? (
            <Tag tone={categoryToTagTone(categoryLabel)} size="sm">
              {categoryLabel}
            </Tag>
          ) : null}
          <h3 className="mt-[var(--spacing-8)] mb-[calc(var(--spacing)*7)] text-lg leading-[1.45] font-bold text-ink sm:text-[calc(var(--spacing)*19)]">
            <Link href={href} className="transition-colors hover:text-accent">
              {article.title}
            </Link>
          </h3>
          {article.summary ? (
            <p className="mb-[var(--spacing-12)] line-clamp-2 text-sm leading-relaxed text-ink-secondary">
              {article.summary}
            </p>
          ) : null}
          <div className="mt-auto">{meta}</div>
        </div>
      </article>
    );
  }

  if (variant === "list") {
    return (
      <article className="group border-b border-border-subtle py-[var(--spacing-18)] transition-colors duration-fast hover:bg-surface-hover">
        {categoryLabel ? <Tag tone={categoryToTagTone(categoryLabel)} size="sm">{categoryLabel}</Tag> : null}
        <h3 className="mt-[var(--spacing-8)] mb-[calc(var(--spacing)*7)] text-lg leading-[1.45] font-bold text-ink">
          <Link href={href} className="transition-colors hover:text-accent">
            {article.title}
          </Link>
        </h3>
        {article.summary ? (
          <p className="mb-[var(--spacing-12)] line-clamp-2 text-sm leading-relaxed text-ink-secondary">
            {article.summary}
          </p>
        ) : null}
        {meta}
      </article>
    );
  }

  return (
    <article className="group flex h-full flex-col gap-[var(--spacing-14)]">
      <Link
        href={href}
        tabIndex={-1}
        aria-hidden="true"
        className="block aspect-[16/10] overflow-hidden rounded-xl border border-thumb-border bg-sunken"
      >
        <ArticleImage
          src={article.coverMediaUrl}
          columnCode={article.columnCode}
          alt=""
          loading="lazy"
          decoding="async"
          className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.02]"
        />
      </Link>

      <div className="flex flex-1 flex-col gap-[var(--spacing-6)]">
        {categoryLabel ? (
          <div className="mb-[var(--spacing-2)]">
            <Tag tone={categoryToTagTone(categoryLabel)} size="sm">
              {categoryLabel}
            </Tag>
          </div>
        ) : null}
        <Link href={href} className="block">
          <h3 className="line-clamp-2 text-lg leading-snug font-bold text-ink transition-colors duration-150 group-hover:text-accent sm:text-xl">
            {article.title}
          </h3>
        </Link>
        {article.summary ? (
          <p className="line-clamp-3 text-sm leading-relaxed text-ink-secondary">{article.summary}</p>
        ) : null}
        {article.tags.length > 0 ? (
          <p className="mt-[var(--spacing-4)] truncate text-xs text-ink-tertiary">
            {article.tags
              .slice(0, 3)
              .map((tag) => `#${tag.name}`)
              .join("  ")}
          </p>
        ) : null}
        <div className="mt-auto pt-[var(--spacing-8)]">{meta}</div>
      </div>
    </article>
  );
});
