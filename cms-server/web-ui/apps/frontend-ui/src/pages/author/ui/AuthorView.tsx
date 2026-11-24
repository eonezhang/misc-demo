import React, { useState } from 'react';
import { Link } from 'react-router-dom';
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
    <div className="w-[min(calc(100%-48px),1200px)] mx-auto py-[46px] pb-[80px]">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[10px] text-xs text-ink-tertiary mb-[30px] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">{author.name} 的专栏</span>
      </nav>

      {/* 作者 Hero 展台 */}
      <div className="grid grid-cols-1 md:grid-cols-[auto_1fr_auto] gap-[24px] sm:gap-[28px] items-center p-[28px] sm:p-[34px] border border-border-subtle rounded-[22px] bg-surface shadow-e2 mb-[16px]">
        {/* 大头像 */}
        <div
          className={cn(
            'size-[80px] sm:size-[88px] rounded-[24px] grid place-items-center text-3xl font-bold select-none shrink-0 shadow-sm',
            avatarTones[author.tone]
          )}
        >
          {author.avatarChar}
        </div>

        {/* 个人资料 */}
        <div className="flex flex-col">
          <h1 className="text-2xl sm:text-3xl lg:text-[34px] font-extrabold text-ink mb-1">
            {author.name}
          </h1>
          <p className="text-xs sm:text-sm font-bold text-accent mb-2">
            {author.role}
          </p>
          <p className="text-sm text-ink-secondary leading-relaxed max-w-2xl mb-3">
            {author.bio}
          </p>
          <div className="flex flex-wrap gap-2">
            {author.topics.map(t => (
              <span key={t} className="text-xs px-2.5 py-1 rounded-full bg-sunken text-ink-secondary">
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
              'min-h-[40px] px-[22px] rounded-[11px] text-sm font-semibold transition-colors cursor-pointer select-none',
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
      <div className="grid grid-cols-3 gap-[12px] mb-[48px] text-center select-none">
        <div className="p-[20px] rounded-[16px] border border-border-subtle bg-surface">
          <strong className="block text-2xl sm:text-[26px] font-extrabold text-ink tabular-nums mb-1">
            {author.articlesCount}
          </strong>
          <span className="text-xs text-ink-tertiary">发表文章</span>
        </div>
        <div className="p-[20px] rounded-[16px] border border-border-subtle bg-surface">
          <strong className="block text-2xl sm:text-[26px] font-extrabold text-ink tabular-nums mb-1">
            {author.readersCount}
          </strong>
          <span className="text-xs text-ink-tertiary">累计读者</span>
        </div>
        <div className="p-[20px] rounded-[16px] border border-border-subtle bg-surface">
          <strong className="block text-2xl sm:text-[26px] font-extrabold text-ink tabular-nums mb-1">
            {author.likesCount}
          </strong>
          <span className="text-xs text-ink-tertiary">获得认同</span>
        </div>
      </div>

      {/* 作者名下专栏文章列表 */}
      <section aria-labelledby="authorArticlesTitle">
        <div className="flex items-center justify-between pb-[16px] border-b border-border-subtle mb-[12px]">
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

        <div className="divide-y divide-border-subtle min-h-[300px]">
          {pagedArticles.map(article => (
            <article
              key={article.id}
              className="group grid grid-cols-[130px_1fr] sm:grid-cols-[172px_1fr] gap-[18px] sm:gap-[22px] py-[22px] hover:bg-surface-hover/50 transition-colors"
            >
              <Link
                to={`/articles/${article.slug}`}
                tabIndex={-1}
                aria-hidden="true"
                className="w-full aspect-[5/3] sm:w-[172px] sm:h-[112px] overflow-hidden rounded-[12px] border border-thumb-border bg-sunken shrink-0"
              >
                <img
                  src={article.image}
                  alt=""
                  loading="lazy"
                  decoding="async"
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                />
              </Link>
              <div className="flex flex-col items-start min-w-0">
                <Tag tone={categoryToTagTone(article.category)} size="sm">
                  {article.category}
                </Tag>
                <h3 className="font-bold text-ink text-base sm:text-lg leading-snug mt-1.5 mb-1.5">
                  <Link
                    to={`/articles/${article.slug}`}
                    className="hover:text-accent transition-colors line-clamp-2"
                  >
                    {article.title}
                  </Link>
                </h3>
                <p className="text-xs sm:text-sm text-ink-secondary line-clamp-2 leading-relaxed mb-2.5">
                  {article.summary}
                </p>
                <div className="mt-auto flex items-center gap-3 text-2xs sm:text-xs text-ink-tertiary tabular-nums">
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
          <div className="pt-[32px] flex justify-center">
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
