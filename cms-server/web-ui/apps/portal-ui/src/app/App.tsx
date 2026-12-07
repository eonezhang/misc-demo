import React, { lazy } from 'react';
import { Provider } from 'react-redux';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { ErrorBoundary } from '../shared/ui';
import { SiteLayout } from './layouts/SiteLayout';
import { store } from './store';

// 懒加载页面切片
const HomePage = lazy(() => import('../pages/home').then(m => ({ default: m.HomePage })));
const ColumnsPage = lazy(() => import('../pages/columns').then(m => ({ default: m.ColumnsPage })));
const CategoryPage = lazy(() => import('../pages/category').then(m => ({ default: m.CategoryPage })));
const TagPage = lazy(() => import('../pages/tag').then(m => ({ default: m.TagPage })));
const ArchivePage = lazy(() => import('../pages/archive').then(m => ({ default: m.ArchivePage })));
const SearchPage = lazy(() => import('../pages/search').then(m => ({ default: m.SearchPage })));
const AuthorPage = lazy(() => import('../pages/author').then(m => ({ default: m.AuthorPage })));
const ArticleDetailPage = lazy(() => import('../pages/article-detail').then(m => ({ default: m.ArticleDetailPage })));
const TopicDetailPage = lazy(() => import('../pages/topic-detail').then(m => ({ default: m.TopicDetailPage })));
const ArticlesPage = lazy(() => import('../pages/articles').then(m => ({ default: m.ArticlesPage })));
const AboutPage = lazy(() => import('../pages/about').then(m => ({ default: m.AboutPage })));
const ContactPage = lazy(() => import('../pages/contact').then(m => ({ default: m.ContactPage })));
const SubscribePage = lazy(() => import('../pages/subscribe').then(m => ({ default: m.SubscribePage })));
const SitemapPage = lazy(() => import('../pages/sitemap').then(m => ({ default: m.SitemapPage })));
const LegalPage = lazy(() => import('../pages/legal').then(m => ({ default: m.LegalPage })));
const LoginPage = lazy(() => import('../pages/login').then(m => ({ default: m.LoginPage })));
const RegisterPage = lazy(() => import('../pages/register').then(m => ({ default: m.RegisterPage })));
const ForgotPage = lazy(() => import('../pages/forgot').then(m => ({ default: m.ForgotPage })));
const AccountPage = lazy(() => import('../pages/account').then(m => ({ default: m.AccountPage })));
const NotFoundPage = lazy(() => import('../pages/not-found').then(m => ({ default: m.NotFoundPage })));
const DesignSystemGallery = lazy(() => import('../design-system'));

export const App: React.FC = () => {
  return (
    <ErrorBoundary>
      <Provider store={store}>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<SiteLayout />}>
              <Route index element={<HomePage />} />
              <Route path="columns" element={<ColumnsPage />} />
              <Route path="category" element={<CategoryPage />} />
              <Route path="tag" element={<TagPage />} />
              <Route path="archive" element={<ArchivePage />} />
              <Route path="search" element={<SearchPage />} />
              <Route path="author" element={<AuthorPage />} />
              <Route path="author/:id" element={<AuthorPage />} />
              <Route path="articles" element={<ArticlesPage />} />
              <Route path="articles/:slug" element={<ArticleDetailPage />} />
              <Route path="topics/:slug" element={<TopicDetailPage />} />
              <Route path="about" element={<AboutPage />} />
              <Route path="contact" element={<ContactPage />} />
              <Route path="subscribe" element={<SubscribePage />} />
              <Route path="sitemap" element={<SitemapPage />} />
              <Route path="legal" element={<LegalPage />} />
              <Route path="login" element={<LoginPage />} />
              <Route path="register" element={<RegisterPage />} />
              <Route path="forgot" element={<ForgotPage />} />
              <Route path="account" element={<AccountPage />} />
              <Route path="*" element={<NotFoundPage />} />
            </Route>
            <Route path="/design-system" element={<DesignSystemGallery />} />
          </Routes>
        </BrowserRouter>
      </Provider>
    </ErrorBoundary>
  );
};

