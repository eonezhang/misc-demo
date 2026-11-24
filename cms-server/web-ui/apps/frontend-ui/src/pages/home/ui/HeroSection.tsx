import React from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, Tag } from '../../../shared/ui';
import type { ShowcaseArticle } from '../model/mockData';

interface HeroSectionProps {
  featuredArticle: ShowcaseArticle;
  onScrollToContent?: () => void;
}

export const HeroSection: React.FC<HeroSectionProps> = ({
  featuredArticle,
  onScrollToContent,
}) => {
  return (
    <section className="py-[48px] sm:py-[64px] lg:py-[78px]">
      <div className="grid grid-cols-1 lg:grid-cols-[0.92fr_1.08fr] gap-[36px] lg:gap-[64px] items-center">
        {/* 左侧文字与操作区 */}
        <div className="flex flex-col items-start">
          <Eyebrow>今天值得读一点</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[48px] font-extrabold text-ink leading-[1.14] tracking-tight mb-[20px]">
            发现新内容，<br />
            <span className="text-accent font-serif font-normal">也找回阅读的轻松。</span>
          </h1>
          <p className="text-ink-secondary text-base sm:text-lg max-w-[480px] leading-relaxed mb-[30px]">
            从新鲜观点到生活灵感，为你整理值得花时间的文章。无需注册，就可以从感兴趣的栏目开始逛。
          </p>

          <div className="flex flex-wrap items-center gap-[12px] mb-[32px]">
            <Link
              to="/columns"
              className="inline-flex items-center justify-center min-h-[44px] px-[20px] rounded-[11px] font-semibold text-sm bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-all duration-180 hover:-translate-y-[1px]"
            >
              开始浏览栏目
            </Link>
            <button
              type="button"
              onClick={onScrollToContent}
              className="inline-flex items-center justify-center min-h-[44px] px-[20px] rounded-[11px] font-semibold text-sm border border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-raised transition-all duration-180 hover:-translate-y-[1px] cursor-pointer"
            >
              看看最新内容
            </button>
          </div>

          <div className="flex items-center gap-[28px] text-xs text-ink-tertiary select-none" aria-label="内容概览">
            <span>
              <strong className="text-base text-ink font-bold mr-1 tabular-nums">36</strong> 个精选栏目
            </span>
            <span>
              <strong className="text-base text-ink font-bold mr-1 tabular-nums">1,280</strong> 篇持续更新
            </span>
          </div>
        </div>

        {/* 右侧编辑精选大卡片 */}
        <article className="overflow-hidden bg-surface border border-border-subtle rounded-[24px] shadow-e3 hover:shadow-e4 transition-shadow duration-300 group">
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
              className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-500"
            />
          </Link>
          <div className="p-[24px] sm:p-[28px] lg:p-[30px]">
            <Tag tone="coral">编辑精选</Tag>
            <h2 className="text-xl sm:text-2xl font-bold text-ink mt-[14px] mb-[10px] leading-snug">
              <Link
                to={`/articles/${featuredArticle.slug}`}
                className="hover:text-accent transition-colors"
              >
                {featuredArticle.title}
              </Link>
            </h2>
            <p className="text-sm text-ink-secondary leading-relaxed mb-[16px] line-clamp-2">
              {featuredArticle.summary}
            </p>
            <span className="text-xs text-ink-tertiary tabular-nums">
              {featuredArticle.category} · {featuredArticle.readMinutes} 分钟阅读 · {featuredArticle.time}
            </span>
          </div>
        </article>
      </div>
    </section>
  );
};
