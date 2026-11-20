import React, { lazy } from 'react';
import { Provider } from 'react-redux';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { ErrorBoundary } from '../shared/ui';
import { SiteLayout } from './layouts/SiteLayout';
import { store } from './store';

const HomePage = lazy(() => import('../pages/home').then(m => ({ default: m.HomePage })));
const ArticlesPage = lazy(() => import('../pages/articles').then(m => ({ default: m.ArticlesPage })));
const ArticleDetailPage = lazy(() => import('../pages/article-detail').then(m => ({ default: m.ArticleDetailPage })));

export const App: React.FC = () => {
  return (
    <ErrorBoundary>
      <Provider store={store}>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<SiteLayout />}>
              <Route index element={<HomePage />} />
              <Route path="articles" element={<ArticlesPage />} />
              <Route path="articles/:slug" element={<ArticleDetailPage />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Route>
          </Routes>
        </BrowserRouter>
      </Provider>
    </ErrorBoundary>
  );
};
