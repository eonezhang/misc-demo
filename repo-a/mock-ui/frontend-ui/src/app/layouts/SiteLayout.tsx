import React, { Suspense } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { useSiteFromUrl } from '../../features/switch-site';
import { SiteFooter } from '../../widgets/site-footer';
import { SiteHeader } from '../../widgets/site-header';
import { ErrorBoundary, LoadingState } from '../../shared/ui';

export const SiteLayout: React.FC = () => {
  useSiteFromUrl();
  const { pathname } = useLocation();

  return (
    <div className="min-h-screen flex flex-col bg-canvas text-fg font-sans">
      <SiteHeader />
      <main className="flex-1 max-w-[1440px] w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-12">
        <ErrorBoundary resetKey={pathname}>
          <Suspense fallback={<LoadingState message="加载中" />}>
            <Outlet />
          </Suspense>
        </ErrorBoundary>
      </main>
      <SiteFooter />
    </div>
  );
};
