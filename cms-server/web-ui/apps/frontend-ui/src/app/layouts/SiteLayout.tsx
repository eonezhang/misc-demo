import React, { Suspense } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { useSiteFromUrl } from '../../features/switch-site';
import { SiteFooter } from '../../widgets/site-footer';
import { SiteHeader } from '../../widgets/site-header';
import { ErrorBoundary, LoadingState, Notice } from '../../shared/ui';

export const SiteLayout: React.FC = () => {
  useSiteFromUrl();
  const { pathname } = useLocation();

  return (
    <div className="min-h-screen flex flex-col bg-page text-ink font-sans transition-colors duration-200">
      {/* 键盘无障碍跳跃链接 */}
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-4 focus:z-50 focus:px-4 focus:py-2 focus:bg-ink focus:text-ink-inverse focus:rounded-md focus:shadow-e2"
      >
        跳到主要内容
      </a>

      <SiteHeader />

      <main id="main" className="flex-1 w-full mx-auto">
        <ErrorBoundary resetKey={pathname}>
          <Suspense fallback={<LoadingState message="加载中" />}>
            <Outlet />
          </Suspense>
        </ErrorBoundary>
      </main>

      <SiteFooter />

      {/* 全局反馈通知浮层 */}
      <Notice />
    </div>
  );
};

