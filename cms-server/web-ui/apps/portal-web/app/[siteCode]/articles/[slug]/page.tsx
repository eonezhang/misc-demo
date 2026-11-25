import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";

import { AccessNotice } from "../../../../components/AccessNotice";
import { ArticleCover } from "../../../../components/ArticleCover";
import { JsonLd } from "../../../../components/JsonLd";
import { Tag, categoryToTagTone } from "../../../../components/ui/Tag";
import { getArticle, getSiteConfig, isNotFound } from "../../../../lib/api";
import { resolveArticleBody } from "../../../../lib/articleView";
import { formatPublishedAt } from "../../../../lib/format";
import { articleJsonLd, articleMetadata, breadcrumbJsonLd, siteBaseUrl } from "../../../../lib/seo";
import type { PublicArticleDetail, PublicSiteConfigResponse } from "../../../../lib/types";

export const revalidate = 300;

type ArticlePageProps = {
  params: Promise<{ siteCode: string; slug: string }>;
};

type ArticlePageData = {
  article: PublicArticleDetail;
  config: PublicSiteConfigResponse;
};

/**
 * 详情与站点配置并行读取：配置只用来判断 canonical 条件。
 * 公开 API 的 404 映射为 notFound()，其他失败继续抛出让 Next 呈现错误。
 */
async function loadArticlePageData(siteCode: string, slug: string): Promise<ArticlePageData> {
  try {
    const [article, config] = await Promise.all([
      getArticle(siteCode, slug),
      getSiteConfig(siteCode),
    ]);
    return { article, config };
  } catch (error) {
    if (isNotFound(error)) {
      notFound();
    }
    throw error;
  }
}

// oxlint-disable-next-line react/only-export-components -- Next.js 要求页面同时导出 generateMetadata。
export async function generateMetadata({ params }: ArticlePageProps): Promise<Metadata> {
  const { siteCode, slug } = await params;
  const { article, config } = await loadArticlePageData(siteCode, slug);
  return articleMetadata(article, siteBaseUrl(config));
}

/**
 * 静态可索引的文章详情：正文只来自 API 的 bodyHtml；
 * 被遮蔽时渲染 preview 与中性提示，不伪造正文、不显示阅读数、不跳转到 SPA 登录/订阅。
 */
export default async function ArticleDetailPage({ params }: ArticlePageProps) {
  const { siteCode, slug } = await params;
  const { article, config } = await loadArticlePageData(siteCode, slug);

  const base = siteBaseUrl(config);
  const body = resolveArticleBody(article);
  const columnName = article.columnName?.trim() || null;
  const columnLabel = columnName ?? article.columnCode;
  const publishedAt = formatPublishedAt(article.publishedAt, "long");

  return (
    <article className="shell page-shell">
      <JsonLd data={articleJsonLd(article, base)} />
      <JsonLd data={breadcrumbJsonLd(article, base)} />

      <nav
        aria-label="面包屑"
        className="mb-[calc(var(--spacing)*30)] flex flex-wrap items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary select-none"
      >
        <Link href="/" className="transition-colors hover:text-accent">
          首页
        </Link>
        {columnName ? (
          <>
            <span aria-hidden="true">/</span>
            <span>{columnName}</span>
          </>
        ) : null}
        <span aria-hidden="true">/</span>
        <span aria-current="page" className="font-medium text-ink">
          {article.title}
        </span>
      </nav>

      <header className="mb-[calc(var(--spacing)*30)] max-w-[calc(var(--spacing)*720)]">
        {columnLabel ? (
          <Tag tone={categoryToTagTone(columnLabel)} size="md">
            {columnLabel}
          </Tag>
        ) : null}
        <h1 className="mt-[calc(var(--spacing)*16)] mb-[calc(var(--spacing)*18)] font-display text-fluid-article text-ink">
          {article.title}
        </h1>
        {article.summary ? (
          <p className="mb-[calc(var(--spacing)*24)] text-hero-summary leading-loose text-ink-secondary">
            {article.summary}
          </p>
        ) : null}
        {publishedAt ? (
          <div className="border-t border-border-subtle pt-[calc(var(--spacing)*16)] text-xs text-ink-tertiary tabular-nums">
            <time dateTime={article.publishedAt}>{publishedAt}</time>
          </div>
        ) : null}
      </header>

      <div className="mb-[calc(var(--spacing)*36)] max-w-[calc(var(--spacing)*960)]">
        <ArticleCover src={article.coverMediaUrl} columnCode={article.columnCode} />
      </div>

      {body.kind === "full" ? (
        <div className="article-prose" dangerouslySetInnerHTML={{ __html: body.html }} />
      ) : (
        <AccessNotice title={body.notice}>{body.preview}</AccessNotice>
      )}

      {article.tags.length > 0 ? (
        <div
          aria-label="文章标签"
          className="mt-[calc(var(--spacing)*36)] flex max-w-[70ch] flex-wrap gap-[calc(var(--spacing)*8)] border-t border-border-subtle pt-[calc(var(--spacing)*20)]"
        >
          {article.tags.map((tag) => (
            <Tag key={tag.id} tone="neutral">
              {tag.name}
            </Tag>
          ))}
        </div>
      ) : null}
    </article>
  );
}
