"use client";

import React from "react";
import Link from "next/link";
import { Lock } from "lucide-react";
import { Tag } from "@/components/ui/Tag";
import { articlePath, formatPublishedAt } from "@/lib/format";
import {
  applyImageFallback,
  articleFallbackImage,
  resolveArticleCoverSource,
} from "@/lib/imageFallback";
import type { CardArticle } from "@/lib/homepage";

interface ArticleCardProps {
  article: CardArticle;
}

const SubscribedMark: React.FC = () => (
  <span className="inline-flex items-center gap-[var(--spacing-4)] text-accent font-semibold">
    <Lock className="size-[var(--spacing-14)]" strokeWidth={1.5} />
    订阅内容
  </span>
);

export const ArticleCard = React.memo<ArticleCardProps>(function ArticleCard({ article }) {
  const isSubscribed = article.accessPolicy === "SUBSCRIBED";
  const formattedDate = formatPublishedAt(article.publishedAt, "short");
  const href = articlePath(article.slug);
  const coverSrc = resolveArticleCoverSource(article.coverMediaUrl, article.columnCode);

  const meta = (
    <div className="flex items-center gap-[var(--spacing-12)] text-xs text-ink-tertiary tabular-nums">
      <span>{formattedDate}</span>
      {isSubscribed && <SubscribedMark />}
    </div>
  );

  return (
    <article className="group flex flex-col gap-[var(--spacing-14)] h-full">
      {/* 封面图只是视觉辅助，键盘焦点由下方标题承担 */}
      <Link
        href={href}
        tabIndex={-1}
        aria-hidden="true"
        className="block aspect-[16/10] rounded-xl overflow-hidden bg-sunken border border-thumb-border"
      >
        <img
          src={coverSrc}
          alt=""
          loading="lazy"
          decoding="async"
          onError={(event) =>
            applyImageFallback(event.currentTarget, articleFallbackImage(article.columnCode))
          }
          className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-300"
        />
      </Link>

      <div className="flex flex-col gap-[var(--spacing-6)] flex-1">
        {article.columnCode && (
          <div className="mb-[var(--spacing-2)]">
            <Tag tone="coral" size="sm">
              {article.columnCode}
            </Tag>
          </div>
        )}
        <Link href={href} className="block">
          <h3 className="text-lg sm:text-xl font-bold text-ink leading-snug line-clamp-2 group-hover:text-accent transition-colors duration-150">
            {article.title}
          </h3>
        </Link>
        {article.summary ? (
          <p className="text-sm text-ink-secondary leading-relaxed line-clamp-3">
            {article.summary}
          </p>
        ) : null}
        {article.tags.length > 0 && (
          <p className="text-xs text-ink-tertiary truncate mt-[var(--spacing-4)]">
            {article.tags
              .slice(0, 3)
              .map((tag) => `#${tag.name}`)
              .join("  ")}
          </p>
        )}
        <div className="mt-auto pt-[var(--spacing-8)]">{meta}</div>
      </div>
    </article>
  );
});
