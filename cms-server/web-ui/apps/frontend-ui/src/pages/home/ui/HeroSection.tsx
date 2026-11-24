import React from 'react';
import { Link } from 'react-router-dom';
import { applyImageFallback } from '../../../entities/article';
import { Eyebrow, Tag, buttonClass } from '../../../shared/ui';
import { HERO_FEATURED_ARTICLE, type ShowcaseArticle } from '../model/mockData';

interface HeroSectionProps {
  featuredArticle: ShowcaseArticle;
  onScrollToContent?: () => void;
}

export const HeroSection: React.FC<HeroSectionProps> = ({
  featuredArticle,
  onScrollToContent,
}) => {
  return (
    <section className="pt-[var(--spacing-40)] pb-[calc(var(--spacing)*52)] sm:pt-[calc(var(--spacing)*52)] sm:pb-[var(--spacing-64)] lg:pt-[calc(var(--spacing)*78)] lg:pb-[calc(var(--spacing)*92)]">
      <div className="grid grid-cols-1 md:grid-cols-[0.92fr_1.08fr] gap-[calc(var(--spacing)*36)] lg:gap-[var(--spacing-64)] items-center">
        {/* 左侧文字与操作区 */}
        <div className="flex flex-col items-start">
          <Eyebrow>今天值得读一点</Eyebrow>
          <h1 className="w-full text-fluid-hero-mobile md:text-fluid-hero font-display text-ink mb-[var(--spacing-20)]">
            发现新内容，<br />
            <span className="text-accent">也找回阅读的轻松。</span>
          </h1>
          <p className="text-ink-secondary text-hero-summary-mobile sm:text-hero-summary max-w-[calc(var(--spacing)*470)] leading-relaxed mb-[calc(var(--spacing)*30)]">
            从新鲜观点到生活灵感，为你整理值得花时间的文章。无需注册，就可以从感兴趣的栏目开始逛。
          </p>

          <div className="flex flex-wrap items-center gap-[var(--spacing-12)] mt-[calc(var(--spacing)*30)] mb-[calc(var(--spacing)*34)]">
            <Link to="/columns" className={buttonClass('primary')}>
              开始浏览栏目
            </Link>
            <button type="button" onClick={onScrollToContent} className={buttonClass('secondary')}>
              看看最新内容
            </button>
          </div>

          <div className="flex items-center gap-[calc(var(--spacing)*28)] text-sm text-ink-tertiary select-none" aria-label="内容概览">
            <span>
              <strong className="text-[var(--spacing-18)] text-ink font-bold mr-[calc(var(--spacing)*5)] tabular-nums">36</strong> 个精选栏目
            </span>
            <span>
              <strong className="text-[var(--spacing-18)] text-ink font-bold mr-[calc(var(--spacing)*5)] tabular-nums">1,280</strong> 篇持续更新
            </span>
          </div>
        </div>

        {/* 右侧编辑精选大卡片 */}
        <article className="overflow-hidden bg-surface border border-border-subtle rounded-[calc(var(--spacing)*24)] shadow-e3 group">
          <Link
            to={`/articles/${featuredArticle.slug}`}
            className="block aspect-[5/3] overflow-hidden bg-sunken"
            tabIndex={-1}
            aria-hidden="true"
          >
            <img
              src={featuredArticle.image}
              alt=""
              loading="eager"
              decoding="async"
              onError={event => applyImageFallback(event.currentTarget, HERO_FEATURED_ARTICLE.image)}
              className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-500"
            />
          </Link>
          <div className="p-[var(--spacing-20)] sm:px-[calc(var(--spacing)*28)] sm:pt-[calc(var(--spacing)*26)] sm:pb-[calc(var(--spacing)*30)]">
            <Tag tone="coral">编辑精选</Tag>
            <h2 className="text-card-title font-bold text-ink mt-[var(--spacing-14)] mb-[var(--spacing-10)] leading-snug">
              <Link
                to={`/articles/${featuredArticle.slug}`}
                className="hover:text-accent transition-colors"
              >
                {featuredArticle.title}
              </Link>
            </h2>
            <p className="text-lg text-ink-secondary leading-relaxed mb-[var(--spacing-16)] line-clamp-1">
              {featuredArticle.summary}
            </p>
            <span className="text-sm text-ink-tertiary tabular-nums">
              {featuredArticle.category} · {featuredArticle.readMinutes} 分钟阅读 · {featuredArticle.time}
            </span>
          </div>
        </article>
      </div>
    </section>
  );
};
