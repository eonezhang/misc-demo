import React from 'react';
import { Link } from 'react-router-dom';
import { Eye, Lock, ArrowUpRight } from 'lucide-react';
import { PublicArticleSummary } from '../api/types';

interface ArticleCardProps {
  article: PublicArticleSummary;
  variant?: 'card' | 'list';
}

const dateFormatter = new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: 'short',
  day: 'numeric',
});

export const ArticleCard = React.memo<ArticleCardProps>(function ArticleCard({
  article,
  variant = 'card',
}) {
  const isSubscribed = article.accessPolicy === 'SUBSCRIBED';
  const formattedDate = article.publishedAt
    ? dateFormatter.format(new Date(article.publishedAt))
    : '';

  if (variant === 'list') {
    return (
      <article className="group flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 py-5 border-b border-[#e7eee3] hover:bg-white/60 px-3 rounded-xl transition-colors">
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2 mb-1.5 flex-wrap">
            <span className="text-[11px] font-bold text-terracotta tracking-wider uppercase">
              {article.columnCode}
            </span>
            <span className="text-[#becabf]">·</span>
            <span className="text-xs text-[#899c8b]">{formattedDate}</span>
            {isSubscribed && (
              <span className="inline-flex items-center gap-1 text-[10px] font-bold bg-[#fbf2ea] text-terracotta px-2 py-0.5 rounded-full border border-[#f3ddd0]">
                <Lock className="w-2.5 h-2.5" /> 需订阅
              </span>
            )}
          </div>

          <Link to={`/articles/${article.slug}`} className="block group-hover:text-forest transition-colors">
            <h3 className="font-serif font-bold text-lg sm:text-xl text-ink leading-snug">
              {article.title}
            </h3>
          </Link>

          <p className="text-xs text-[#6e8271] line-clamp-1 mt-1 font-sans">
            {article.summary}
          </p>
        </div>

        <div className="flex items-center gap-4 shrink-0 text-xs text-[#8ca08e]">
          <span className="flex items-center gap-1">
            <Eye className="w-3.5 h-3.5" /> {article.views}
          </span>
          <Link
            to={`/articles/${article.slug}`}
            tabIndex={-1}
            aria-hidden="true"
            className="p-2 rounded-full border border-[#dce5d8] text-forest group-hover:bg-forest group-hover:text-white transition-colors"
          >
            <ArrowUpRight className="w-4 h-4" />
          </Link>
        </div>
      </article>
    );
  }

  // Card Variant
  return (
    <article className="group bg-white rounded-xl border border-[#e4ebe0] overflow-hidden hover:shadow-lg hover:border-[#ccd9c6] transition-[box-shadow,border-color] flex flex-col h-full">
      {/* 封面图（作为视觉辅助区域，键盘主焦点由下方的标题承担） */}
      <Link
        to={`/articles/${article.slug}`}
        tabIndex={-1}
        aria-hidden="true"
        className="block aspect-[16/10] overflow-hidden bg-[#eaf0e6] relative"
      >
        {article.coverMediaUrl ? (
          <img
            src={article.coverMediaUrl}
            alt={article.title}
            loading="lazy"
            decoding="async"
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
          />
        ) : (
          <div className="w-full h-full flex flex-col items-center justify-center p-6 text-center bg-linear-to-br from-[#eff4eb] to-[#e4ede0]">
            <span className="text-3xl text-forest/40 font-serif mb-2">✳</span>
            <span className="text-xs text-[#718774] font-serif font-semibold">{article.title}</span>
          </div>
        )}

        {/* 访问策略标签 */}
        {isSubscribed && (
          <span className="absolute top-3 right-3 inline-flex items-center gap-1 text-[11px] font-bold bg-[#fffdfa]/95 text-terracotta px-2.5 py-1 rounded-full shadow-sm border border-[#f5ded2]">
            <Lock className="w-3 h-3" /> 专享
          </span>
        )}
      </Link>

      {/* 内容信息 */}
      <div className="p-5 sm:p-6 flex flex-col flex-1">
        <div className="flex items-center justify-between text-xs text-[#8ba08d] mb-2.5">
          <span className="font-semibold text-terracotta tracking-wider uppercase text-[11px]">
            {article.columnCode}
          </span>
          <span>{formattedDate}</span>
        </div>

        <Link to={`/articles/${article.slug}`} className="block mb-2 group-hover:text-forest transition-colors">
          <h3 className="font-serif font-bold text-lg text-ink leading-snug line-clamp-2">
            {article.title}
          </h3>
        </Link>

        <p className="text-xs text-[#6e8371] leading-relaxed line-clamp-3 mb-4 font-sans flex-1">
          {article.summary}
        </p>

        {/* 标签与阅读数 */}
        <div className="pt-3 border-t border-[#f0f4ee] flex items-center justify-between text-xs text-[#8fa291]">
          <div className="flex items-center gap-1.5 flex-wrap">
            {article.tags.slice(0, 3).map(tag => (
              <span key={tag.id} className="text-[10px] bg-[#f2f7ef] text-[#557158] px-2 py-0.5 rounded-full font-medium">
                #{tag.name}
              </span>
            ))}
          </div>

          <span className="flex items-center gap-1 shrink-0 ml-2">
            <Eye className="w-3.5 h-3.5" /> {article.views}
          </span>
        </div>
      </div>
    </article>
  );
});
