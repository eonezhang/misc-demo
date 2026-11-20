import React from 'react';
import { useGetArticleQueueQuery, type AdminArticle } from '../../../entities/article';
import { useGetMediaQuery } from '../../../entities/media';
import { useSession } from '../../../entities/session';
import { DashboardView } from './DashboardView';

const EMPTY_QUEUE: AdminArticle[] = [];

export const DashboardPage: React.FC = () => {
  const { currentSite, identity } = useSession();

  const inReview = useGetArticleQueueQuery({ siteCode: currentSite, status: 'IN_REVIEW', size: 5 });
  const draft = useGetArticleQueueQuery({ siteCode: currentSite, status: 'DRAFT', size: 1 });
  const approved = useGetArticleQueueQuery({ siteCode: currentSite, status: 'APPROVED', size: 1 });
  const media = useGetMediaQuery({ siteCode: currentSite, size: 1 });

  // 与旧实现一致：任一统计仍在首次加载时整体显示加载态；失败的统计静默显示 0
  const loading = [inReview, draft, approved, media].some(q => q.isFetching && !q.currentData);

  return (
    <DashboardView
      username={identity?.username}
      currentSite={currentSite}
      loading={loading}
      inReviewCount={inReview.currentData?.total ?? 0}
      draftCount={draft.currentData?.total ?? 0}
      approvedCount={approved.currentData?.total ?? 0}
      mediaCount={media.currentData?.total ?? 0}
      recentQueue={inReview.currentData?.items ?? EMPTY_QUEUE}
    />
  );
};
