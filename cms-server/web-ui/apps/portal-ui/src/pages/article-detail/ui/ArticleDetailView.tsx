import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Lock, Share2 } from 'lucide-react';
import { ArticleBodyHtml } from '@cms/ui';
import {
  ArticleCard,
  applyImageFallback,
  articleFallbackImage,
  formatPublishedAt,
  formatViews,
  type PublicArticleDetail,
  type PublicArticleSummary,
} from '../../../entities/article';
import {
  Eyebrow,
  LoadingState,
  StatePanel,
  Tag,
  buttonClass,
  categoryToTagTone,
  showNotice,
} from '../../../shared/ui';

interface ArticleDetailViewProps {
  article: PublicArticleDetail | undefined;
  relatedArticles: PublicArticleSummary[];
  loading: boolean;
  error: string | null;
}

const Paywall: React.FC<{ preview: string }> = ({ preview }) => (
  <div className="my-[calc(var(--spacing)*32)] rounded-[calc(var(--spacing)*20)] border border-border-subtle bg-surface p-[calc(var(--spacing)*32)] sm:p-[calc(var(--spacing)*48)] text-center flex flex-col items-center gap-[calc(var(--spacing)*16)] shadow-e2">
    <span className="size-[calc(var(--spacing)*48)] rounded-full grid place-items-center bg-aux-pink text-accent text-xl">
      <Lock className="size-[calc(var(--spacing)*22)]" strokeWidth={1.8} aria-hidden="true" />
    </span>
    <h2 className="text-2xl font-bold text-ink">本文为订阅读者内容</h2>
    <p className="max-w-md text-sm text-ink-secondary leading-relaxed">{preview}</p>
    <Link to="/subscribe" className={buttonClass('primary')}>
      了解订阅方式
    </Link>
  </div>
);

export const ArticleDetailView: React.FC<ArticleDetailViewProps> = ({
  article,
  relatedArticles,
  loading,
  error,
}) => {
  if (loading) return <LoadingState message="正在加载文章..." />;

  if (error || !article) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel
          tone="danger"
          title="文章不存在或已被撤回"
          description={error || '没有找到当前站点的这篇 Article。'}
          action={<Link to="/articles" className={buttonClass('primary')}>返回文章列表</Link>}
        />
      </div>
    );
  }

  const handleShare = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      showNotice('文章链接已复制到剪贴板');
    } catch {
      showNotice('请直接复制浏览器地址栏链接分享');
    }
  };

  const category = article.columnName || article.columnCode;
  const isSubscribedOnly = article.accessPolicy === 'SUBSCRIBED';

  return (
    <div className="shell page-shell">
      <nav
        className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none"
        aria-label="面包屑"
      >
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <Link to={`/category?name=${encodeURIComponent(category)}`} className="hover:text-accent transition-colors">
          {category}
        </Link>
        <span>/</span>
        <span className="text-ink font-medium">正文</span>
      </nav>

      <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_calc(var(--spacing)*280)] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*64)] items-start">
        <article className="min-w-[calc(var(--spacing)*0)]">
          <header className="max-w-[calc(var(--spacing)*720)] mb-[calc(var(--spacing)*30)]">
            <Tag tone={categoryToTagTone(category)} size="md">{category}</Tag>
            <h1 className="text-fluid-article font-bold text-ink mt-[calc(var(--spacing)*16)] mb-[calc(var(--spacing)*18)]">
              {article.title}
            </h1>
            {article.summary ? (
              <p className="text-hero-summary text-ink-secondary leading-loose mb-[calc(var(--spacing)*24)]">
                {article.summary}
              </p>
            ) : null}
            <div className="flex flex-wrap items-center gap-[calc(var(--spacing)*8)] pt-[calc(var(--spacing)*16)] border-t border-border-subtle text-xs text-ink-tertiary tabular-nums">
              <span>{formatPublishedAt(article.publishedAt, 'long')}</span>
              <span>·</span>
              <span>{formatViews(article.views)}</span>
              {isSubscribedOnly ? (
                <span className="inline-flex items-center gap-[calc(var(--spacing)*4)] text-accent font-semibold ml-[calc(var(--spacing)*4)]">
                  <Lock className="size-[calc(var(--spacing)*12)]" aria-hidden="true" />
                  订阅读者
                </span>
              ) : null}
            </div>
          </header>

          {article.coverMediaUrl ? (
            <div className="w-full aspect-[16/9] overflow-hidden rounded-[calc(var(--spacing)*18)] border border-thumb-border bg-sunken mb-[calc(var(--spacing)*36)]">
              <img
                src={article.coverMediaUrl}
                alt=""
                className="w-full h-full object-cover"
                loading="eager"
                decoding="async"
                onError={event =>
                  applyImageFallback(event.currentTarget, articleFallbackImage(article.columnCode))
                }
              />
            </div>
          ) : null}

          {isSubscribedOnly && !article.bodyHtml ? (
            <Paywall preview={article.preview || article.summary} />
          ) : article.bodyHtml ? (
            <ArticleBodyHtml className="article-prose" sanitizedHtml={article.bodyHtml} />
          ) : (
            <StatePanel
              tone="neutral"
              title="正文暂时不可用"
              description="当前 Article 已返回摘要，但没有可渲染的正文 HTML。"
            />
          )}

          {article.tags.length > 0 ? (
            <div className="flex flex-wrap gap-[calc(var(--spacing)*8)] max-w-[70ch] mt-[calc(var(--spacing)*36)] pt-[calc(var(--spacing)*20)] border-t border-border-subtle" aria-label="文章标签">
              {article.tags.map(tag => (
                <Link
                  key={tag.id}
                  to={`/tag?label=${encodeURIComponent(tag.name)}`}
                  className="text-xs px-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*4)] rounded-full bg-sunken text-ink-secondary hover:text-accent hover:bg-aux-pink transition-colors"
                >
                  #{tag.name}
                </Link>
              ))}
            </div>
          ) : null}

          <div className="flex flex-wrap items-center gap-[calc(var(--spacing)*12)] max-w-[70ch] mt-[calc(var(--spacing)*24)] pt-[calc(var(--spacing)*22)] border-t border-border-subtle select-none">
            <button type="button" onClick={handleShare} className={buttonClass('secondary')}>
              <Share2 className="size-[calc(var(--spacing)*15)]" strokeWidth={1.8} aria-hidden="true" />
              分享链接
            </button>
          </div>

          <nav className="flex items-center justify-between max-w-[70ch] mt-[calc(var(--spacing)*28)] text-sm text-ink-secondary font-medium">
            <Link
              to={`/category?name=${encodeURIComponent(category)}`}
              className="hover:text-accent transition-colors inline-flex items-center gap-[calc(var(--spacing)*4)]"
            >
              <ArrowLeft className="size-[calc(var(--spacing)*16)]" />
              返回 {category}
            </Link>
            {relatedArticles.length > 0 ? (
              <a href="#related" className="hover:text-accent transition-colors">相关阅读</a>
            ) : null}
          </nav>

          {relatedArticles.length > 0 ? (
            <section id="related" className="mt-[calc(var(--spacing)*56)] pt-[calc(var(--spacing)*48)] border-t border-border-subtle" aria-labelledby="relatedTitle">
              <div className="mb-[calc(var(--spacing)*24)]">
                <Eyebrow>Keep reading</Eyebrow>
                <h2 id="relatedTitle" className="text-section font-bold text-ink">相关阅读</h2>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-[calc(var(--spacing)*18)]">
                {relatedArticles.map(item => <ArticleCard key={item.slug} article={item} />)}
              </div>
            </section>
          ) : null}
        </article>

        <aside className="hidden lg:grid gap-[calc(var(--spacing)*16)] lg:sticky lg:top-[calc(var(--spacing)*96)]" aria-label="文章信息">
          <div className="p-[calc(var(--spacing)*22)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1">
            <Eyebrow>Article</Eyebrow>
            <dl className="grid gap-[calc(var(--spacing)*12)] mt-[calc(var(--spacing)*16)] text-sm">
              <div><dt className="text-ink-tertiary">栏目</dt><dd className="text-ink font-medium">{category}</dd></div>
              <div><dt className="text-ink-tertiary">发布时间</dt><dd className="text-ink font-medium">{formatPublishedAt(article.publishedAt, 'long')}</dd></div>
              <div><dt className="text-ink-tertiary">阅读量</dt><dd className="text-ink font-medium">{formatViews(article.views)}</dd></div>
              <div><dt className="text-ink-tertiary">访问策略</dt><dd className="text-ink font-medium">{isSubscribedOnly ? 'SUBSCRIBED' : 'FREE'}</dd></div>
            </dl>
          </div>
        </aside>
      </div>
    </div>
  );
};

