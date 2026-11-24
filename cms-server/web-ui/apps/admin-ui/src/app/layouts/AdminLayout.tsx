import React, { Suspense, useState } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useSession } from '../../entities/session';
import { AdminHeader } from '../../widgets/admin-header';
import { AdminSidebar } from '../../widgets/admin-sidebar';
import { ErrorBoundary, LoadingState } from '../../shared/ui';

export const AdminLayout: React.FC = () => {
  const { identity, loading } = useSession();
  const { pathname } = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  if (loading) {
    return <LoadingState message="正在检查登录状态" fullScreen />;
  }

  if (!identity) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div className="min-h-screen flex flex-col bg-canvas text-fg">
      <AdminHeader onToggleSidebar={() => setSidebarOpen(open => !open)} />

      <div className="flex-1 flex min-w-0">
        <AdminSidebar open={sidebarOpen} />

        <main className="flex-1 min-w-0 w-full max-w-[1440px] px-[var(--spacing-24)] py-[var(--spacing-32)] sm:px-[var(--spacing-32)]">
          <ErrorBoundary resetKey={pathname}>
            <Suspense fallback={<LoadingState message="正在加载" />}>
              <Outlet />
            </Suspense>
          </ErrorBoundary>
        </main>
      </div>
    </div>
  );
};
