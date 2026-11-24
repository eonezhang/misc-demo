import React, { useCallback, useMemo } from 'react';
import { HeroSection } from './HeroSection';
import { FeatureCarousel } from './FeatureCarousel';
import { TopicStrip } from './TopicStrip';
import { ContentFeed } from './ContentFeed';
import { ContentSidebar } from './ContentSidebar';
import {
  HERO_FEATURED_ARTICLE,
  CAROUSEL_SLIDES,
  SHOWCASE_ARTICLES,
  type ShowcaseArticle,
} from '../model/mockData';
import type { PublicHomepage } from '../model/types';
import { LoadingState, StatePanel, buttonClass } from '../../../shared/ui';

interface HomeViewProps {
  homepage: PublicHomepage | undefined;
  siteName: string;
  isLoading: boolean;
  errorMessage: string | null;
  onRetry: () => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  homepage,
  siteName: _siteName,
  isLoading,
  errorMessage,
  onRetry,
}) => {
  const handleScrollToContent = useCallback(() => {
    const el = document.getElementById('contentFeed');
    if (el) {
      el.scrollIntoView({ behavior: 'smooth' });
    }
  }, []);

  // 将后端返回的真实文章与原型数据融合，确保有真实数据时展示真实数据，无数据或开发演示时展示高完成度原型
  const { featuredArticle, feedArticles, hotArticles } = useMemo(() => {
    const allBackendArticles: ShowcaseArticle[] = [];

    if (homepage && homepage.modules) {
      homepage.modules.forEach(m => {
        const list = m.articles || m.items || [];
        list.forEach(a => {
          allBackendArticles.push({
            id: String(a.id),
            slug: a.slug,
            title: a.title,
            category: a.columnCode || '精选',
            summary: a.summary || '',
            image: a.coverMediaUrl || '/assets/images/thumb-culture-1794800697.svg',
            time: '刚刚',
            hot: Math.max(60, 96 - allBackendArticles.length * 3),
            readMinutes: 6,
          });
        });
      });
    }

    const featured = allBackendArticles[0] || HERO_FEATURED_ARTICLE;
    const feed = allBackendArticles.length > 1
      ? [...allBackendArticles.slice(1), ...SHOWCASE_ARTICLES]
      : SHOWCASE_ARTICLES;

    const hot = [...feed].sort((a, b) => b.hot - a.hot).slice(0, 3);

    return {
      featuredArticle: featured,
      feedArticles: feed,
      hotArticles: hot,
    };
  }, [homepage]);

  if (isLoading) {
    return <LoadingState message="正在加载精选内容..." />;
  }

  if (errorMessage && !homepage) {
    return (
      <div className="shell py-[var(--spacing-48)]">
        <StatePanel
          tone="danger"
          title="首页加载遇到问题"
          description={errorMessage}
          action={<button type="button" onClick={onRetry} className={buttonClass('primary')}>重试加载</button>}
        />
      </div>
    );
  }

  return (
    <div className="shell page-shell">
      {/* 1. 顶部 Hero 区域 */}
      <HeroSection
        featuredArticle={featuredArticle}
        onScrollToContent={handleScrollToContent}
      />

      {/* 2. 精选图文轮播 Carousel */}
      <FeatureCarousel slides={CAROUSEL_SLIDES} />

      {/* 3. 栏目/主题探索条 TopicStrip */}
      <TopicStrip />

      {/* 4. 双栏内容信息流与侧边栏 */}
      <div id="contentFeed" className="py-[var(--spacing-56)] border-t border-border-subtle scroll-mt-[calc(var(--spacing)*80)]">
        <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_var(--layout-content-rail)] gap-[calc(var(--spacing)*36)] lg:gap-[var(--spacing-56)] items-start">
          <ContentFeed articles={feedArticles} />
          <ContentSidebar hotArticles={hotArticles} />
        </div>
      </div>
    </div>
  );
};

