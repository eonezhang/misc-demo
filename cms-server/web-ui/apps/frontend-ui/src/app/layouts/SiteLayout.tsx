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
    <div className="min-h-screen flex flex-col bg-page text-ink font-sans transition-colors duration-base">
      {/* 键盘无障碍跳跃链接 */}
      <a
        href="#main"
        className="sr-only focus-visible:not-sr-only focus-visible:fixed focus-visible:top-[var(--spacing-12)] focus-visible:left-[var(--spacing-16)] focus-visible:z-[var(--z-skip)] focus-visible:px-[var(--spacing-16)] focus-visible:py-[var(--spacing-10)] focus-visible:bg-ink focus-visible:text-ink-inverse focus-visible:rounded-sm focus-visible:shadow-e2"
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

