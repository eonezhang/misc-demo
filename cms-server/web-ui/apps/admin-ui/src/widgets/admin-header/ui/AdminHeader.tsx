import React from 'react';
import { roleLabel, useSession } from '@/entities/session';
import { useLogout } from '@/features/auth';
import { AdminHeaderView } from './AdminHeaderView';

interface AdminHeaderProps {
  sidebarExpanded: boolean;
  onToggleSidebar: () => void;
}

export const AdminHeader: React.FC<AdminHeaderProps> = ({ sidebarExpanded, onToggleSidebar }) => {
  const { identity, currentSite, setCurrentSite, roleInCurrentSite, isSuperAdmin } = useSession();
  const logout = useLogout();

  const sites = identity?.sites ?? identity?.siteMemberships ?? [];
  const membership = sites.find(m => m.siteCode === currentSite);

  return (
    <AdminHeaderView
      username={identity?.username}
      sites={sites}
      currentSite={currentSite}
      siteName={membership?.siteName || membership?.siteCode || currentSite}
      roleLabel={isSuperAdmin ? '平台超级管理员' : roleLabel(roleInCurrentSite)}
      isSuperAdmin={isSuperAdmin}
      sidebarExpanded={sidebarExpanded}
      onSelectSite={setCurrentSite}
      onLogout={logout}
      onToggleSidebar={onToggleSidebar}
    />
  );
};
