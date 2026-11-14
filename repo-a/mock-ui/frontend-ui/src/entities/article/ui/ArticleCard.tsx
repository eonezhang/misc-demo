import React from 'react';
import { Link } from 'react-router-dom';
import { Lock } from 'lucide-react';
import { Kicker } from '../../../shared/ui';
import type { PublicArticleSummary } from '../model/types';
import { articlePath, formatPublishedAt, formatViews } from '../lib/format';

interface ArticleCardProps {
  article: PublicArticleSummary;
  variant?: 'card' | 'list';
}

const SubscribedMark: React.FC = () => (
  <span className="inline-flex items-center gap-1 text-kicker">
    <Lock className="size-3.5" strokeWidth={1.5} />
    订阅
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
    <div className="flex items-center gap-3 text-meta text-fg-3 tabular-nums">
      <span>{formattedDate}</span>
      <span>{formatViews(article.views)}</span>
      {isSubscribed && <SubscribedMark />}
    </div>
  );

  if (variant === 'list') {
    return (
      <article className="group py-6 border-b border-line flex flex-col gap-2">
        <Kicker>{article.columnCode}</Kicker>
        <Link to={href} className="block">
          <h3 className="font-serif text-lg font-semibold text-fg leading-snug group-hover:text-accent-ink transition-colors duration-150">
            {article.title}
          </h3>
        </Link>
        {article.summary ? (
          <p className="text-sm text-fg-2 leading-relaxed line-clamp-2">{article.summary}</p>
        ) : null}
        {meta}
      </article>
    );
  }

  return (
    <article className="group flex flex-col gap-4 h-full">
      {/* 封面图只是视觉辅助，键盘焦点由下方标题承担 */}
      <Link
        to={href}
        tabIndex={-1}
        aria-hidden="true"
        className="block aspect-[16/10] rounded-xl overflow-hidden bg-raised border border-line"
      >
        {article.coverMediaUrl ? (
          <img
            src={article.coverMediaUrl}
            alt=""
            loading="lazy"
            decoding="async"
            className="w-full h-full object-cover group-hover:opacity-90 transition-opacity duration-200"
          />
        ) : null}
      </Link>

      <div className="flex flex-col gap-2 flex-1">
        <Kicker>{article.columnCode}</Kicker>
        <Link to={href} className="block">
          <h3 className="font-serif text-xl font-semibold text-fg leading-snug line-clamp-2 group-hover:text-accent-ink transition-colors duration-150">
            {article.title}
          </h3>
        </Link>
        {article.summary ? (
          <p className="text-sm text-fg-2 leading-relaxed line-clamp-3">{article.summary}</p>
        ) : null}
        {article.tags.length > 0 && (
          <p className="text-meta text-fg-3 truncate">
            {article.tags.slice(0, 3).map(tag => `#${tag.name}`).join('  ')}
          </p>
        )}
        <div className="mt-auto pt-2">{meta}</div>
      </div>
    </article>
  );
});
