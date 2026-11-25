import React, { Suspense, useEffect, useState } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useSession } from '../../entities/session';
import { AdminHeader } from '../../widgets/admin-header';
import { AdminSidebar } from '../../widgets/admin-sidebar';
import { ErrorBoundary, LoadingState } from '../../shared/ui';

export const AdminLayout: React.FC = () => {
  const { identity, loading } = useSession();
  const { pathname } = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [, setIsDesktop] = useState(() => window.matchMedia('(min-width: 980px)').matches);

  useEffect(() => {
    const media = window.matchMedia('(min-width: 980px)');
    const update = (event: MediaQueryListEvent | MediaQueryList) => {
      setIsDesktop(event.matches);
      if (event.matches) setSidebarOpen(false);
    };
    update(media);
    media.addEventListener('change', update);
    return () => media.removeEventListener('change', update);
  }, []);

  const toggleSidebar = () => {
    if (window.matchMedia('(min-width: 980px)').matches) {
      setSidebarCollapsed(collapsed => !collapsed);
      return;
    }
    setSidebarOpen(open => !open);
  };

  if (loading) {
    return <LoadingState message="正在检查登录状态" appearance="console" fullScreen />;
  }

  if (!identity) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div
      className={`min-h-dvh bg-page text-ink lg:grid ${
        sidebarCollapsed
          ? 'lg:grid-cols-[var(--layout-sidebar-width-collapsed)_minmax(0,1fr)]'
          : 'lg:grid-cols-[var(--layout-sidebar-width)_minmax(0,1fr)]'
      }`}
    >
      <a className="admin-skip-link" href="#adminMain">跳到主要内容</a>

      <AdminSidebar
        open={sidebarOpen}
        collapsed={sidebarCollapsed}
        onRequestExpand={() => setSidebarCollapsed(false)}
        onNavigate={() => setSidebarOpen(false)}
      />

      <div className="min-w-0">
        <AdminHeader
          sidebarExpanded={window.matchMedia('(min-width: 980px)').matches ? !sidebarCollapsed : sidebarOpen}
          onToggleSidebar={toggleSidebar}
        />

        <main
          id="adminMain"
          className="mx-auto min-w-0 w-full max-w-[calc(var(--spacing)*1500)] px-[var(--layout-gutter-sm)] pb-[var(--spacing-64)] pt-[var(--spacing-24)] sm:px-[var(--layout-gutter)] sm:pt-[var(--spacing-32)]"
        >
          <ErrorBoundary appearance="console" resetKey={pathname}>
            <Suspense fallback={<LoadingState message="正在加载" appearance="console" />}>
              <Outlet />
            </Suspense>
          </ErrorBoundary>
        </main>
      </div>

      {sidebarOpen && (
        <button
          type="button"
          className="fixed inset-0 z-scrim-local bg-overlay lg:hidden"
          aria-label="关闭侧边栏"
          onClick={() => setSidebarOpen(false)}
        />
      )}
    </div>
  );
};
