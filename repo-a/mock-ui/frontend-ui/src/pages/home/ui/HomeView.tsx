import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArticleCard,
  articlePath,
  columnArticlesPath,
  formatPublishedAt,
  formatViews,
  type PublicArticleSummary,
} from '../../../entities/article';
import { Kicker, LoadingState, StatePanel, buttonClass } from '../../../shared/ui';
import type { PublicHomepage } from '../model/types';
import { ArrowRight } from 'lucide-react';

interface HomeViewProps {
  homepage: PublicHomepage | undefined;
  siteName: string;
  isLoading: boolean;
  errorMessage: string | null;
  onRetry: () => void;
}

interface SectionHeaderProps {
  title: string;
  linkTo?: string;
  linkLabel?: string;
}

const SectionHeader: React.FC<SectionHeaderProps> = ({ title, linkTo, linkLabel }) => (
  <div className="flex items-baseline justify-between gap-4 pb-4 border-b border-line-strong">
    <h2 className="font-serif text-2xl font-semibold text-fg">{title}</h2>
    {linkTo && linkLabel ? (
      <Link
        to={linkTo}
        className="inline-flex items-center gap-1 text-sm text-accent-ink hover:text-fg transition-colors duration-150"
      >
        {linkLabel}
        <ArrowRight className="size-4" strokeWidth={1.5} />
      </Link>
    ) : null}
  </div>
);

const CoverStory: React.FC<{ article: PublicArticleSummary }> = ({ article }) => {
  const href = articlePath(article.slug);
  const hasCover = Boolean(article.coverMediaUrl);

  return (
    <div className={`grid grid-cols-1 gap-8 lg:gap-12 items-center ${hasCover ? 'lg:grid-cols-12' : ''}`}>
      {hasCover ? (
        <Link
          to={href}
          tabIndex={-1}
          aria-hidden="true"
          className="lg:col-span-7 block aspect-[4/3] rounded-2xl overflow-hidden bg-raised border border-line"
        >
          <img
            src={article.coverMediaUrl!}
            alt=""
            fetchPriority="high"
            decoding="async"
            className="w-full h-full object-cover"
          />
        </Link>
      ) : null}

      <div className={`flex flex-col gap-4 ${hasCover ? 'lg:col-span-5' : 'max-w-3xl py-8'}`}>
        <Kicker>{article.columnCode}</Kicker>
        <Link to={href} className="block group">
          <h1 className="font-serif text-3xl sm:text-4xl lg:text-5xl font-semibold text-fg leading-[1.25] group-hover:text-accent-ink transition-colors duration-150">
            {article.title}
          </h1>
        </Link>
        {article.summary ? (
          <p className="text-base text-fg-2 leading-relaxed line-clamp-4">{article.summary}</p>
        ) : null}
        <div className="flex items-center gap-4 pt-4">
          <Link to={href} className={buttonClass('primary')}>
            阅读全文
            <ArrowRight className="size-4" strokeWidth={1.5} />
          </Link>
          <span className="text-meta text-fg-3 tabular-nums">
            {formatPublishedAt(article.publishedAt, 'long')} · {formatViews(article.views)}
          </span>
        </div>
      </div>
    </div>
  );
};

export const HomeView: React.FC<HomeViewProps> = ({ homepage, siteName, isLoading, errorMessage, onRetry }) => {
  if (isLoading) {
    return <LoadingState message="正在加载首页" />;
  }

  if (errorMessage) {
    return (
      <StatePanel
        tone="danger"
        title="首页加载失败"
        description={errorMessage}
        action={<button type="button" onClick={onRetry} className={buttonClass('primary')}>重新加载</button>}
      />
    );
  }

  if (!homepage || homepage.modules.length === 0) {
    return (
      <StatePanel
        title={`${siteName} 还没有编排首页`}
        description="首页版式需要在后台配置，现在可以先浏览全部文章"
        action={
          <Link to="/articles" className={buttonClass('primary')}>
            浏览全部文章
            <ArrowRight className="size-4" strokeWidth={1.5} />
          </Link>
        }
      />
    );
  }

  return (
    <div className="flex flex-col gap-16 sm:gap-24">
      {homepage.modules.map((module, idx) => {
        if (module.articles.length === 0) return null;
        const moduleKey = `${module.type}-${module.columnCode || idx}`;

        if (module.type === 'FEATURED') {
          const bannerArticle = module.articles.find(a => a.id === module.bannerArticleId) || module.articles[0];
          const otherArticles = module.articles.filter(a => a !== bannerArticle);

          return (
            <section key={moduleKey} className="flex flex-col gap-16">
              {bannerArticle && <CoverStory article={bannerArticle} />}

              {otherArticles.length > 0 && (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-x-8 gap-y-12 pt-12 border-t border-line">
                  {otherArticles.map(art => (
                    <ArticleCard key={art.slug} article={art} />
                  ))}
                </div>
              )}
            </section>
          );
        }

        if (module.type === 'LATEST') {
          return (
            <section key={moduleKey} className="flex flex-col gap-8">
              <SectionHeader title="最新文章" linkTo="/articles" linkLabel="全部文章" />
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-8 gap-y-12">
                {module.articles.map((art: PublicArticleSummary) => (
                  <ArticleCard key={art.slug} article={art} />
                ))}
              </div>
            </section>
          );
        }

        if (module.type === 'COLUMN') {
          return (
            <section key={moduleKey} className="flex flex-col gap-2">
              <SectionHeader
                title={`栏目 · ${module.columnCode}`}
                linkTo={module.columnCode ? columnArticlesPath(module.columnCode) : undefined}
                linkLabel="本栏目全部文章"
              />
              <div className="grid grid-cols-1 md:grid-cols-2 gap-x-12">
                {module.articles.map((art: PublicArticleSummary) => (
                  <ArticleCard key={art.slug} article={art} variant="list" />
                ))}
              </div>
            </section>
          );
        }

        return null;
      })}
    </div>
  );
};
