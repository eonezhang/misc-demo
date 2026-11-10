import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import { AdminLayout } from './components/AdminLayout';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { ArticlesPage } from './pages/ArticlesPage';
import { ArticleEditorPage } from './pages/ArticleEditorPage';
import { ReviewQueuePage } from './pages/ReviewQueuePage';
import { MediaLibraryPage } from './pages/MediaLibraryPage';
import { ColumnsPage } from './pages/ColumnsPage';
import { TagsPage } from './pages/TagsPage';
import { HomepageLayoutPage } from './pages/HomepageLayoutPage';
import { SiteConfigPage } from './pages/SiteConfigPage';
import { SiteMembersPage } from './pages/SiteMembersPage';
import { PlatformSitesPage } from './pages/PlatformSitesPage';
import { PlatformStaffPage } from './pages/PlatformStaffPage';
import { PlatformRolesPage } from './pages/PlatformRolesPage';
import { PlatformAuditLogsPage } from './pages/PlatformAuditLogsPage';
import { RefreshCw } from 'lucide-react';

const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { identity, loading } = useAuth();

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50">
        <div className="flex flex-col items-center gap-3">
          <RefreshCw className="w-8 h-8 text-indigo-600 animate-spin" />
          <span className="text-sm font-medium text-gray-600">正在检查登录凭据...</span>
        </div>
      </div>
    );
  }

  if (!identity) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
};

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        {/* Protected Admin Routes */}
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <AdminLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="articles" element={<ArticlesPage />} />
          <Route path="articles/new" element={<ArticleEditorPage />} />
          <Route path="articles/:id/edit" element={<ArticleEditorPage />} />
          <Route path="reviews" element={<ReviewQueuePage />} />
          <Route path="media" element={<MediaLibraryPage />} />
          <Route path="columns" element={<ColumnsPage />} />
          <Route path="tags" element={<TagsPage />} />
          <Route path="homepage-layout" element={<HomepageLayoutPage />} />
          <Route path="site-config" element={<SiteConfigPage />} />
          <Route path="site-members" element={<SiteMembersPage />} />

          {/* Platform Level Governance */}
          <Route path="platform/sites" element={<PlatformSitesPage />} />
          <Route path="platform/staff" element={<PlatformStaffPage />} />
          <Route path="platform/roles" element={<PlatformRolesPage />} />
          <Route path="platform/audit-logs" element={<PlatformAuditLogsPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
};

export default App;
