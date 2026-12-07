import React, { useEffect } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useGetGovernanceSitesQuery } from '@/entities/rbac';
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
  const { data: governanceSites } = useGetGovernanceSitesQuery(isSuperAdmin ? undefined : skipToken);

  const sites = isSuperAdmin
    ? (governanceSites ?? []).map(site => ({ siteCode: site.siteCode, siteName: site.name, role: null, roles: [], permissions: [] }))
    : identity?.sites ?? identity?.siteMemberships ?? [];
  const membership = sites.find(m => m.siteCode === currentSite);

  useEffect(() => {
    if (isSuperAdmin && governanceSites?.length && !governanceSites.some(site => site.siteCode === currentSite)) {
      setCurrentSite(governanceSites[0].siteCode);
    }
  }, [isSuperAdmin, governanceSites, currentSite, setCurrentSite]);

  return (
    <AdminHeaderView
      username={identity?.username}
      sites={sites}
      currentSite={currentSite}
      siteName={membership?.siteName || membership?.siteCode || currentSite}
      roleLabel={isSuperAdmin ? '平台超级管理员' : membership?.roles?.map(roleLabel).join('、') || roleLabel(roleInCurrentSite)}
      isSuperAdmin={isSuperAdmin}
      sidebarExpanded={sidebarExpanded}
      onSelectSite={setCurrentSite}
      onLogout={logout}
      onToggleSidebar={onToggleSidebar}
    />
  );
};
