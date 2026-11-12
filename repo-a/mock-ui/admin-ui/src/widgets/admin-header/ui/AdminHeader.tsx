import React from 'react';
import { useSession } from '../../../entities/session';
import { useLogout } from '../../../features/auth';
import { AdminHeaderView } from './AdminHeaderView';

interface AdminHeaderProps {
  onToggleSidebar: () => void;
}

export const AdminHeader: React.FC<AdminHeaderProps> = ({ onToggleSidebar }) => {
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
      roleLabel={isSuperAdmin ? 'PLATFORM SUPER_ADMIN' : roleInCurrentSite || 'MEMBER'}
      isSuperAdmin={isSuperAdmin}
      onSelectSite={setCurrentSite}
      onLogout={logout}
      onToggleSidebar={onToggleSidebar}
    />
  );
};
