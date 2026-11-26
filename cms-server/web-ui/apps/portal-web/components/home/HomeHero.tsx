import Link from "next/link";

import { ArticleCard } from "@/components/ArticleCard";
import { Eyebrow } from "@/components/ui/Eyebrow";
import type { HomepageFeedArticle } from "@/lib/homepage";

type HomeHeroProps = {
  siteName: string | null;
  tagline: string | null;
  featuredArticle: HomepageFeedArticle;
  articleCount: number;
  topicCount: number;
};

const primaryButtonClass =
  "inline-flex min-h-[var(--button-height-md)] items-center justify-center rounded-[var(--button-radius)] bg-accent px-[var(--button-padding-x-md)] text-sm font-bold text-on-accent shadow-accent transition-colors hover:bg-accent-hover";
const secondaryButtonClass =
  "inline-flex min-h-[var(--button-height-md)] items-center justify-center rounded-[var(--button-radius)] border border-border-subtle bg-surface px-[var(--button-padding-x-md)] text-sm font-bold text-ink transition-colors hover:border-border-strong";

export function HomeHero({
  siteName,
  tagline,
  featuredArticle,
  articleCount,
  topicCount,
}: HomeHeroProps) {
  return (
    <section className="pt-[var(--spacing-40)] pb-[calc(var(--spacing)*52)] sm:pt-[calc(var(--spacing)*52)] sm:pb-[var(--spacing-64)] lg:pt-[calc(var(--spacing)*78)] lg:pb-[calc(var(--spacing)*92)]">
      <div className="grid grid-cols-1 items-center gap-[calc(var(--spacing)*36)] md:grid-cols-[0.92fr_1.08fr] lg:gap-[var(--spacing-64)]">
        <div className="flex flex-col items-start">
          <Eyebrow>今天值得读一点</Eyebrow>
          <h1 className="mb-[var(--spacing-20)] w-full font-display text-fluid-hero-mobile text-ink md:text-fluid-hero">
            发现新内容，
            <br />
            <span className="text-accent">也找回阅读的轻松。</span>
          </h1>
          <p className="mb-[calc(var(--spacing)*30)] max-w-[calc(var(--spacing)*470)] text-hero-summary-mobile leading-relaxed text-ink-secondary sm:text-hero-summary">
            {tagline || "从新鲜观点到生活灵感，为你整理值得花时间的文章。无需注册，就可以从感兴趣的栏目开始逛。"}
          </p>

          <div className="mt-[calc(var(--spacing)*30)] mb-[calc(var(--spacing)*34)] flex flex-wrap items-center gap-[var(--spacing-12)]">
            <Link href="#topics" className={primaryButtonClass}>
              开始浏览栏目
            </Link>
            <Link href="#latest-content" className={secondaryButtonClass}>
              看看最新内容
            </Link>
          </div>

          <div
            className="flex items-center gap-[calc(var(--spacing)*28)] text-sm text-ink-tertiary select-none"
            aria-label={`${siteName ?? "当前站点"}首页内容概览`}
          >
            <span>
              <strong className="mr-[calc(var(--spacing)*5)] text-[var(--spacing-18)] font-bold text-ink tabular-nums">
                {topicCount}
              </strong>
              个栏目入口
            </span>
            <span>
              <strong className="mr-[calc(var(--spacing)*5)] text-[var(--spacing-18)] font-bold text-ink tabular-nums">
                {articleCount}
              </strong>
              篇已编排文章
            </span>
          </div>
        </div>

        <ArticleCard article={featuredArticle} variant="hero" priority />
      </div>
    </section>
  );
}
