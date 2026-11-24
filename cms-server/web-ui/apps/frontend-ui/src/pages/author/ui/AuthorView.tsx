import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { applyImageFallback, articleFallbackImage } from '../../../entities/article';
import { Eyebrow, Tag, showNotice, Pagination, categoryToTagTone } from '../../../shared/ui';
import type { Author } from '../../../entities/content/model/contentData';
import type { ShowcaseArticle } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

interface AuthorViewProps {
  author: Author;
  articles: ShowcaseArticle[];
}

const avatarTones: Record<Author['tone'], string> = {
  amber: 'bg-aux-apricot text-aux-apricot-ink',
  coral: 'bg-aux-pink text-aux-pink-ink',
  blue: 'bg-aux-blue text-aux-blue-ink',
  green: 'bg-aux-mint text-aux-mint-ink',
};

export const AuthorView: React.FC<AuthorViewProps> = ({ author, articles }) => {
  const [isFollowing, setIsFollowing] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const pageSize = 6;

  const handleFollowToggle = () => {
    const next = !isFollowing;
    setIsFollowing(next);
    showNotice(next ? `已关注作者 ${author.name}` : `已取消关注 ${author.name}`);
  };

  const total = articles.length;
  const totalPages = Math.ceil(total / pageSize) || 1;
  const pagedArticles = articles.slice((currentPage - 1) * pageSize, currentPage * pageSize);

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">{author.name} 的专栏</span>
      </nav>

      {/* 作者 Hero 展台 */}
      <div className="grid grid-cols-1 md:grid-cols-[auto_1fr_auto] gap-[calc(var(--spacing)*24)] sm:gap-[calc(var(--spacing)*28)] items-center p-[calc(var(--spacing)*28)] sm:p-[calc(var(--spacing)*34)] border border-border-subtle rounded-[calc(var(--spacing)*22)] bg-surface shadow-e2 mb-[calc(var(--spacing)*16)]">
        {/* 大头像 */}
        <div
          className={cn(
            'size-[calc(var(--spacing)*80)] sm:size-[calc(var(--spacing)*88)] rounded-[calc(var(--spacing)*24)] grid place-items-center text-3xl font-bold select-none shrink-0 shadow-sm',
            avatarTones[author.tone]
          )}
        >
          {author.avatarChar}
        </div>

        {/* 个人资料 */}
        <div className="flex flex-col">
          <h1 className="text-2xl sm:text-3xl lg:text-[calc(var(--spacing)*34)] font-extrabold text-ink mb-[calc(var(--spacing)*4)]">
            {author.name}
          </h1>
          <p className="text-xs sm:text-sm font-bold text-accent mb-[calc(var(--spacing)*8)]">
            {author.role}
          </p>
          <p className="text-sm text-ink-secondary leading-relaxed max-w-2xl mb-[calc(var(--spacing)*12)]">
            {author.bio}
          </p>
          <div className="flex flex-wrap gap-[calc(var(--spacing)*8)]">
            {author.topics.map(t => (
              <span key={t} className="text-xs px-[calc(var(--spacing)*10)] py-[calc(var(--spacing)*4)] rounded-full bg-sunken text-ink-secondary">
                #{t}
              </span>
            ))}
          </div>
        </div>

        {/* 关注按钮 */}
        <div className="self-start md:self-center">
          <button
            type="button"
            onClick={handleFollowToggle}
            className={cn(
              'min-h-[calc(var(--spacing)*40)] px-[calc(var(--spacing)*22)] rounded-[calc(var(--spacing)*11)] text-sm font-semibold transition-colors cursor-pointer select-none',
              isFollowing
                ? 'border border-border-strong bg-sunken text-ink'
                : 'bg-accent text-on-accent shadow-accent hover:bg-accent-hover'
            )}
          >
            {isFollowing ? '已关注' : '关注作者'}
          </button>
        </div>
      </div>

      {/* 统计指标卡片 */}
      <div className="grid grid-cols-3 gap-[calc(var(--spacing)*12)] mb-[calc(var(--spacing)*48)] text-center select-none">
        <div className="p-[calc(var(--spacing)*20)] rounded-[calc(var(--spacing)*16)] border border-border-subtle bg-surface">
          <strong className="block text-2xl sm:text-[calc(var(--spacing)*26)] font-extrabold text-ink tabular-nums mb-[calc(var(--spacing)*4)]">
            {author.articlesCount}
          </strong>
          <span className="text-xs text-ink-tertiary">发表文章</span>
        </div>
        <div className="p-[calc(var(--spacing)*20)] rounded-[calc(var(--spacing)*16)] border border-border-subtle bg-surface">
          <strong className="block text-2xl sm:text-[calc(var(--spacing)*26)] font-extrabold text-ink tabular-nums mb-[calc(var(--spacing)*4)]">
            {author.readersCount}
          </strong>
          <span className="text-xs text-ink-tertiary">累计读者</span>
        </div>
        <div className="p-[calc(var(--spacing)*20)] rounded-[calc(var(--spacing)*16)] border border-border-subtle bg-surface">
          <strong className="block text-2xl sm:text-[calc(var(--spacing)*26)] font-extrabold text-ink tabular-nums mb-[calc(var(--spacing)*4)]">
            {author.likesCount}
          </strong>
          <span className="text-xs text-ink-tertiary">获得认同</span>
        </div>
      </div>

      {/* 作者名下专栏文章列表 */}
      <section aria-labelledby="authorArticlesTitle">
        <div className="flex items-center justify-between pb-[calc(var(--spacing)*16)] border-b border-border-subtle mb-[calc(var(--spacing)*12)]">
          <div>
            <Eyebrow>Author's archive</Eyebrow>
            <h2 id="authorArticlesTitle" className="text-2xl font-bold text-ink">
              专栏文章
            </h2>
          </div>
          <span className="text-xs text-ink-tertiary tabular-nums">
            共 {total} 篇
          </span>
        </div>

        <div className="divide-y divide-border-subtle min-h-[calc(var(--spacing)*300)]">
          {pagedArticles.map(article => (
            <article
              key={article.id}
              className="group grid grid-cols-[calc(var(--spacing)*130)_1fr] sm:grid-cols-[calc(var(--spacing)*172)_1fr] gap-[calc(var(--spacing)*18)] sm:gap-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*22)] hover:bg-surface-hover/50 transition-colors"
            >
              <Link
                to={`/articles/${article.slug}`}
                tabIndex={-1}
                aria-hidden="true"
                className="w-full aspect-[5/3] sm:w-[calc(var(--spacing)*172)] sm:h-[calc(var(--spacing)*112)] overflow-hidden rounded-[calc(var(--spacing)*12)] border border-thumb-border bg-sunken shrink-0"
              >
                <img
                  src={article.image}
                  alt=""
                  loading="lazy"
                  decoding="async"
                  onError={event => applyImageFallback(event.currentTarget, articleFallbackImage(article.category))}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                />
              </Link>
              <div className="flex flex-col items-start min-w-[calc(var(--spacing)*0)]">
                <Tag tone={categoryToTagTone(article.category)} size="sm">
                  {article.category}
                </Tag>
                <h3 className="font-bold text-ink text-base sm:text-lg leading-snug mt-[calc(var(--spacing)*6)] mb-[calc(var(--spacing)*6)]">
                  <Link
                    to={`/articles/${article.slug}`}
                    className="hover:text-accent transition-colors line-clamp-2"
                  >
                    {article.title}
                  </Link>
                </h3>
                <p className="text-xs sm:text-sm text-ink-secondary line-clamp-2 leading-relaxed mb-[calc(var(--spacing)*10)]">
                  {article.summary}
                </p>
                <div className="mt-auto flex items-center gap-[calc(var(--spacing)*12)] text-2xs sm:text-xs text-ink-tertiary tabular-nums">
                  <span>{article.time}</span>
                  <span>·</span>
                  <span>{article.readMinutes} 分钟阅读</span>
                  <span>·</span>
                  <span>{article.hot}℃ 热度</span>
                </div>
              </div>
            </article>
          ))}
        </div>

        {total > pageSize && (
          <div className="pt-[calc(var(--spacing)*32)] flex justify-center">
            <Pagination
              currentPage={currentPage}
              totalPages={totalPages}
              onPageChange={p => setCurrentPage(p)}
            />
          </div>
        )}
      </section>
    </div>
  );
};
