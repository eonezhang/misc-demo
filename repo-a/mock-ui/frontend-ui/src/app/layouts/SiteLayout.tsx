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
    <div className="min-h-screen flex flex-col bg-[#faf9f4] text-ink font-sans selection:bg-forest-light selection:text-forest-dark">
      <SiteHeader />
      <main className="flex-1 max-w-[1500px] w-full mx-auto px-4 sm:px-6 lg:px-10 py-8">
        <ErrorBoundary resetKey={pathname}>
          <Suspense fallback={<LoadingState message="正在准备页面内容..." />}>
            <Outlet />
          </Suspense>
        </ErrorBoundary>
      </main>
      <SiteFooter />
    </div>
  );
};
