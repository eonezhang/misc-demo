import React, { lazy } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { LoginPage } from '../pages/login';
import { AdminLayout } from './layouts/AdminLayout';

const DashboardPage = lazy(() => import('../pages/dashboard').then(m => ({ default: m.DashboardPage })));
const ArticlesPage = lazy(() => import('../pages/articles').then(m => ({ default: m.ArticlesPage })));
const ArticleEditorPage = lazy(() => import('../pages/article-editor').then(m => ({ default: m.ArticleEditorPage })));
const ReviewQueuePage = lazy(() => import('../pages/review-queue').then(m => ({ default: m.ReviewQueuePage })));
const TopicsPage = lazy(() => import('../pages/topics').then(m => ({ default: m.TopicsPage })));
const TopicEditorPage = lazy(() => import('../pages/topic-editor').then(m => ({ default: m.TopicEditorPage })));
const TopicReviewsPage = lazy(() => import('../pages/topic-reviews').then(m => ({ default: m.TopicReviewsPage })));
const MediaLibraryPage = lazy(() => import('../pages/media-library').then(m => ({ default: m.MediaLibraryPage })));
const ColumnsPage = lazy(() => import('../pages/columns').then(m => ({ default: m.ColumnsPage })));
const TagsPage = lazy(() => import('../pages/tags').then(m => ({ default: m.TagsPage })));
const HomepageLayoutPage = lazy(() => import('../pages/homepage-layout').then(m => ({ default: m.HomepageLayoutPage })));
const SiteConfigPage = lazy(() => import('../pages/site-config').then(m => ({ default: m.SiteConfigPage })));
const SiteMembersPage = lazy(() => import('../pages/site-members').then(m => ({ default: m.SiteMembersPage })));
const WechatPage = lazy(() => import('../pages/wechat').then(m => ({ default: m.WechatPage })));
const PlatformSitesPage = lazy(() => import('../pages/platform-sites').then(m => ({ default: m.PlatformSitesPage })));
const PlatformStaffPage = lazy(() => import('../pages/platform-staff').then(m => ({ default: m.PlatformStaffPage })));
const SiteRolesPage = lazy(() => import('../pages/site-roles').then(m => ({ default: m.SiteRolesPage })));
const PlatformAuditLogsPage = lazy(() =>
  import('../pages/platform-audit-logs').then(m => ({ default: m.PlatformAuditLogsPage }))
);
const DesignSystemGallery = lazy(() => import('../design-system'));

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        {/* Protected Admin Routes */}
        <Route path="/" element={<AdminLayout />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="articles" element={<ArticlesPage />} />
          <Route path="articles/new" element={<ArticleEditorPage />} />
          <Route path="articles/:id/edit" element={<ArticleEditorPage />} />
          <Route path="reviews" element={<ReviewQueuePage />} />
          <Route path="topics" element={<TopicsPage />} />
          <Route path="topics/new" element={<TopicEditorPage />} />
          <Route path="topics/:id/edit" element={<TopicEditorPage />} />
          <Route path="topic-reviews" element={<TopicReviewsPage />} />
          <Route path="media" element={<MediaLibraryPage />} />
          <Route path="columns" element={<ColumnsPage />} />
          <Route path="tags" element={<TagsPage />} />
          <Route path="homepage-layout" element={<HomepageLayoutPage />} />
          <Route path="site-config" element={<SiteConfigPage />} />
          <Route path="site-members" element={<SiteMembersPage />} />
          <Route path="site-roles" element={<SiteRolesPage />} />
          <Route path="wechat-account" element={<WechatPage />} />

          {/* Platform Level Governance */}
          <Route path="platform/sites" element={<PlatformSitesPage />} />
          <Route path="platform/staff" element={<PlatformStaffPage />} />
          <Route path="platform/roles" element={<Navigate to="/site-roles" replace />} />
          <Route path="platform/audit-logs" element={<PlatformAuditLogsPage />} />
        </Route>

        <Route path="/design-system" element={<DesignSystemGallery />} />
        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
};

export default App;
