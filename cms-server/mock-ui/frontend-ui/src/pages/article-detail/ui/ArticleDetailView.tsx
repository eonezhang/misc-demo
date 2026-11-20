import React from 'react';
import { Link } from 'react-router-dom';
import {
  columnArticlesPath,
  formatPublishedAt,
  formatViews,
  type PublicArticleDetail,
} from '../../../entities/article';
import { Kicker, LoadingState, StatePanel, buttonClass } from '../../../shared/ui';
import { ArrowLeft, Lock } from 'lucide-react';

interface ArticleDetailViewProps {
  article: PublicArticleDetail | undefined;
  loading: boolean;
  error: string | null;
}

const Paywall: React.FC = () => (
  <div className="mt-4 rounded-2xl border border-line bg-surface px-6 py-12 sm:px-12 text-center flex flex-col items-center gap-4">
    <span className="inline-flex items-center justify-center size-10 rounded-full bg-raised text-kicker">
      <Lock className="size-[18px]" strokeWidth={1.5} />
    </span>
    <h2 className="font-serif text-2xl font-semibold text-fg">本文为订阅内容</h2>
    <p className="max-w-md text-sm text-fg-2 leading-relaxed">
      正文仅向订阅读者开放
    </p>
    <button
      type="button"
      onClick={() => alert('当前环境尚未开放读者在线订阅')}
      className={`${buttonClass('primary')} mt-2`}
    >
      订阅后阅读全文
    </button>
    <p className="text-meta text-fg-3">已订阅的读者请在外部读者系统完成身份核验</p>
  </div>
);

export const ArticleDetailView: React.FC<ArticleDetailViewProps> = ({ article, loading, error }) => {
  if (loading) {
    return <LoadingState message="正在加载文章" />;
  }

  if (error || !article) {
    return (
      <StatePanel
        title="没有找到这篇文章"
        description={error || '文章可能尚未发布、已被撤回，或链接已经变更'}
        action={
          <Link to="/articles" className={buttonClass('primary')}>
            <ArrowLeft className="size-4" strokeWidth={1.5} />
            返回全部文章
          </Link>
        }
      />
    );
  }

  const isSubscribedOnly = article.accessPolicy === 'SUBSCRIBED';
  const hasFullContent = Boolean(article.bodyHtml);
  const formattedDate = formatPublishedAt(article.publishedAt, 'long');

  return (
    <article className="max-w-[880px] mx-auto flex flex-col gap-10">
      <div className="max-w-[720px] w-full mx-auto flex flex-col gap-8">
        <nav className="flex items-center gap-2 text-meta text-fg-3" aria-label="面包屑">
          <Link to="/" className="hover:text-fg transition-colors duration-150">首页</Link>
          <span aria-hidden="true">/</span>
          <Link to="/articles" className="hover:text-fg transition-colors duration-150">全部文章</Link>
          <span aria-hidden="true">/</span>
          <Link to={columnArticlesPath(article.columnCode)} className="text-fg-2 hover:text-fg transition-colors duration-150">
            {article.columnCode}
          </Link>
        </nav>

        <header className="flex flex-col gap-4">
          <Link to={columnArticlesPath(article.columnCode)} className="self-start">
            <Kicker>{article.columnCode}</Kicker>
          </Link>

          <h1 className="font-serif text-3xl sm:text-4xl lg:text-5xl font-semibold text-fg leading-[1.25]">
            {article.title}
          </h1>

          <div className="flex items-center gap-4 flex-wrap text-meta text-fg-3 tabular-nums">
            <span>{formattedDate}</span>
            <span>{formatViews(article.views)}</span>
            {isSubscribedOnly && (
              <span className="inline-flex items-center gap-1 text-kicker">
                <Lock className="size-3.5" strokeWidth={1.5} />
                订阅内容
              </span>
            )}
          </div>

          {article.tags.length > 0 && (
            <div className="flex items-center gap-2 flex-wrap">
              {article.tags.map(tag => (
                <Link
                  key={tag.id}
                  to={`/articles?tag=${encodeURIComponent(tag.name)}`}
                  className="inline-flex items-center h-7 px-2 rounded-md bg-raised text-meta text-fg-2 hover:text-fg hover:bg-sunken transition-colors duration-150"
                >
                  #{tag.name}
                </Link>
              ))}
            </div>
          )}
        </header>
      </div>

      {article.coverMediaUrl && (
        <div className="rounded-2xl overflow-hidden aspect-[16/9] bg-raised border border-line">
          <img
            src={article.coverMediaUrl}
            alt=""
            fetchPriority="high"
            decoding="async"
            className="w-full h-full object-cover"
          />
        </div>
      )}

      <div className="max-w-[720px] w-full mx-auto flex flex-col gap-8">
        {article.summary && (
          <p className="font-serif text-lg sm:text-xl text-fg-2 leading-relaxed pb-8 border-b border-line">
            {article.summary}
          </p>
        )}

        {hasFullContent ? (
          <div className="article-prose" dangerouslySetInnerHTML={{ __html: article.bodyHtml! }} />
        ) : (
          <Paywall />
        )}

        <footer className="mt-8 pt-8 border-t border-line flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <Link to="/articles" className={buttonClass('secondary')}>
            <ArrowLeft className="size-4" strokeWidth={1.5} />
            返回全部文章
          </Link>
          <span className="text-meta text-fg-3">
            永久链接 <code className="font-mono text-xs text-fg-2">/articles/{article.slug}</code>
          </span>
        </footer>
      </div>
    </article>
  );
};
