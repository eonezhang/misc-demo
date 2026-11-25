'use client';

import React from 'react';
import Link from 'next/link';
import { Lock } from 'lucide-react';
import { Tag } from './ui/Tag';
import { articlePath, formatPublishedAt } from '../lib/format';
import { applyImageFallback, articleFallbackImage } from '../lib/imageFallback';

/**
 * 卡片只消费这些公开字段；由调用方传入后端公开 API 的 Article 摘要。
 * 阅读数（views）刻意不进入展示层：ISR 下该数字低于实际读者数，v1 不呈现。
 */
export interface ArticleCardArticle {
  slug: string;
  title: string;
  summary: string;
  columnCode: string | null;
  tags: ReadonlyArray<{ id: number; name: string }>;
  publishedAt: string;
  accessPolicy: 'FREE' | 'SUBSCRIBED';
  coverMediaUrl: string | null;
}

interface ArticleCardProps {
  article: ArticleCardArticle;
  variant?: 'card' | 'list';
}

const SubscribedMark: React.FC = () => (
  <span className="inline-flex items-center gap-[calc(var(--spacing)*4)] text-accent font-semibold">
    <Lock className="size-[calc(var(--spacing)*14)]" strokeWidth={1.5} />
    订阅内容
  </span>
);

export const ArticleCard = React.memo<ArticleCardProps>(function ArticleCard({
  article,
  variant = 'card',
}) {
  const isSubscribed = article.accessPolicy === 'SUBSCRIBED';
  const formattedDate = formatPublishedAt(article.publishedAt, 'short');
  const href = articlePath(article.slug);

  const meta = (
    <div className="flex items-center gap-[calc(var(--spacing)*12)] text-xs text-ink-tertiary tabular-nums">
      <span>{formattedDate}</span>
      {isSubscribed && <SubscribedMark />}
    </div>
  );

  if (variant === 'list') {
    return (
      <article className="group py-[calc(var(--spacing)*20)] border-b border-border-subtle flex flex-col gap-[calc(var(--spacing)*8)]">
        {article.columnCode && <Tag tone="coral" size="sm">{article.columnCode}</Tag>}
        <Link href={href} className="block">
          <h3 className="text-lg font-bold text-ink leading-snug group-hover:text-accent transition-colors duration-150">
            {article.title}
          </h3>
        </Link>
        {article.summary ? (
          <p className="text-sm text-ink-secondary leading-relaxed line-clamp-2">{article.summary}</p>
        ) : null}
        {meta}
      </article>
    );
  }

  return (
    <article className="group flex flex-col gap-[calc(var(--spacing)*14)] h-full">
      {/* 封面图只是视觉辅助，键盘焦点由下方标题承担 */}
      <Link
        href={href}
        tabIndex={-1}
        aria-hidden="true"
        className="block aspect-[16/10] rounded-xl overflow-hidden bg-sunken border border-thumb-border"
      >
        {article.coverMediaUrl ? (
          <img
            src={article.coverMediaUrl}
            alt=""
            loading="lazy"
            decoding="async"
            onError={event => applyImageFallback(event.currentTarget, articleFallbackImage(article.columnCode))}
            className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-300"
          />
        ) : null}
      </Link>

      <div className="flex flex-col gap-[calc(var(--spacing)*6)] flex-1">
        {article.columnCode && (
          <div className="mb-[calc(var(--spacing)*2)]">
            <Tag tone="coral" size="sm">{article.columnCode}</Tag>
          </div>
        )}
        <Link href={href} className="block">
          <h3 className="text-lg sm:text-xl font-bold text-ink leading-snug line-clamp-2 group-hover:text-accent transition-colors duration-150">
            {article.title}
          </h3>
        </Link>
        {article.summary ? (
          <p className="text-sm text-ink-secondary leading-relaxed line-clamp-3">{article.summary}</p>
        ) : null}
        {article.tags.length > 0 && (
          <p className="text-xs text-ink-tertiary truncate mt-[calc(var(--spacing)*4)]">
            {article.tags.slice(0, 3).map(tag => `#${tag.name}`).join('  ')}
          </p>
        )}
        <div className="mt-auto pt-[calc(var(--spacing)*8)]">{meta}</div>
      </div>
    </article>
  );
});
