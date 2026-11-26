import React, { useCallback } from 'react';
import type { CarouselSlide, ShowcaseArticle, TopicItem } from '../../../entities/content';
import { LoadingState, StatePanel, buttonClass } from '../../../shared/ui';
import { ContentFeed } from './ContentFeed';
import { ContentSidebar } from './ContentSidebar';
import { FeatureCarousel } from './FeatureCarousel';
import { HeroSection } from './HeroSection';
import { TopicStrip } from './TopicStrip';

interface HomeViewProps {
  siteName: string;
  isLoading: boolean;
  errorMessage: string | null;
  onRetry: () => void;
  featuredArticle: ShowcaseArticle | null;
  feedArticles: ShowcaseArticle[];
  hotArticles: ShowcaseArticle[];
  slides: CarouselSlide[];
  topics: TopicItem[];
  articleCount: number;
}

export const HomeView: React.FC<HomeViewProps> = ({
  siteName,
  isLoading,
  errorMessage,
  onRetry,
  featuredArticle,
  feedArticles,
  hotArticles,
  slides,
  topics,
  articleCount,
}) => {
  const handleScrollToContent = useCallback(() => {
    document.getElementById('contentFeed')?.scrollIntoView({ behavior: 'smooth' });
  }, []);

  if (isLoading) {
    return <LoadingState message={`正在加载 ${siteName} 的首页内容...`} />;
  }

  if (errorMessage && !featuredArticle) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel
          tone="danger"
          title="首页加载遇到问题"
          description={errorMessage}
          action={
            <button type="button" onClick={onRetry} className={buttonClass('primary')}>
              重试加载
            </button>
          }
        />
      </div>
    );
  }

  if (!featuredArticle) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel
          tone="neutral"
          title={`${siteName} 暂无可见首页内容`}
          description="站点已上线，但尚未编排 HomepageLayout，或编排模块当前没有已发布的 Article。"
        />
      </div>
    );
  }

  return (
    <div className="shell page-shell">
      <HeroSection
        featuredArticle={featuredArticle}
        articleCount={articleCount}
        topicCount={topics.length}
        onScrollToContent={handleScrollToContent}
      />
      <FeatureCarousel slides={slides} />
      <TopicStrip topics={topics} />
      <div
        id="contentFeed"
        className="py-[var(--spacing-56)] border-t border-border-subtle scroll-mt-[calc(var(--spacing)*80)]"
      >
        <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_var(--layout-content-rail)] gap-[calc(var(--spacing)*36)] lg:gap-[var(--spacing-56)] items-start">
          <ContentFeed
            articles={feedArticles}
            categories={['全部', ...new Set(feedArticles.map(article => article.category))]}
          />
          <ContentSidebar hotArticles={hotArticles} />
        </div>
      </div>
    </div>
  );
};

