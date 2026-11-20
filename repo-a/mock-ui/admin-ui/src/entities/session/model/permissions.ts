import type { StaffIdentity } from './types';

// 平台超管在平台级治理拥有最高权限
const SUPER_ADMIN_PLATFORM_PERMISSIONS = ['site:create', 'site:disable', 'siteMembership:manage'];

export function isSuperAdmin(identity: StaffIdentity | null): boolean {
  return identity?.platformRole === 'SUPER_ADMIN';
}

export function siteMembership(identity: StaffIdentity | null, siteCode: string) {
  return (identity?.sites ?? identity?.siteMemberships ?? []).find(m => m.siteCode === siteCode) ?? null;
}

export function hasPermission(identity: StaffIdentity | null, siteCode: string, permission: string): boolean {
  const sitePermissions = siteMembership(identity, siteCode)?.permissions ?? [];
  if (sitePermissions.includes(permission)) return true;
  if (!isSuperAdmin(identity)) return false;
  return (
    Boolean(identity?.permissions?.includes(permission)) ||
    SUPER_ADMIN_PLATFORM_PERMISSIONS.includes(permission)
  );
}
