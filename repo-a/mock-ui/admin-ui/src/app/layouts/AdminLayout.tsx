import React, { Suspense, useState } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useSession } from '../../entities/session';
import { AdminHeader } from '../../widgets/admin-header';
import { AdminSidebar } from '../../widgets/admin-sidebar';
import { ErrorBoundary, LoadingState } from '../../shared/ui';

export const AdminLayout: React.FC = () => {
  const { identity, loading } = useSession();
  const { pathname } = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(true);

  if (loading) {
    return <LoadingState message="正在检查登录凭据..." fullScreen />;
  }

  if (!identity) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div className="min-h-screen flex flex-col bg-[#f7f8f4] text-[#263b30]">
      <AdminHeader onToggleSidebar={() => setSidebarOpen(open => !open)} />

      <div className="flex-1 flex min-w-0">
        <AdminSidebar open={sidebarOpen} />

        <main className="flex-1 p-6 sm:p-8 overflow-y-auto max-w-[1400px]">
          <ErrorBoundary resetKey={pathname}>
            <Suspense fallback={<LoadingState message="正在加载页面..." />}>
              <Outlet />
            </Suspense>
          </ErrorBoundary>
        </main>
      </div>
    </div>
  );
};
