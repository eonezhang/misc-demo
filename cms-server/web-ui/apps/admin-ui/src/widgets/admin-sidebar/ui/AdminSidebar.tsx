import React, { useCallback, useMemo } from 'react';
import { useLocation } from 'react-router-dom';
import { useSession } from '@/entities/session';
import { NAV_SECTIONS, type NavItem } from '../model/navigation';
import { AdminSidebarView } from './AdminSidebarView';

interface AdminSidebarProps {
  open: boolean;
  collapsed: boolean;
  onRequestExpand: () => void;
  onNavigate: () => void;
}

export const AdminSidebar: React.FC<AdminSidebarProps> = ({ open, collapsed, onRequestExpand, onNavigate }) => {
  const { hasPermission, isSuperAdmin } = useSession();
  const { pathname } = useLocation();

  const sections = useMemo(() => {
    const canSee = ({ requires }: NavItem) =>
      (!requires?.superAdmin || isSuperAdmin) &&
      (!requires?.anyPermission || (requires.allowSuperAdmin && isSuperAdmin) || requires.anyPermission.some(hasPermission));
    return NAV_SECTIONS.map(section => ({ ...section, items: section.items.filter(canSee) })).filter(
      section => section.items.length > 0
    );
  }, [hasPermission, isSuperAdmin]);

  const isActive = useCallback(
    (item: NavItem) => (item.exact ? pathname === item.to : pathname.startsWith(item.to)),
    [pathname]
  );

  return (
    <AdminSidebarView
      open={open}
      collapsed={collapsed}
      sections={sections}
      isActive={isActive}
      onRequestExpand={onRequestExpand}
      onNavigate={onNavigate}
    />
  );
};
