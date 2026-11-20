import { useCallback, useState } from 'react';
import type { RolePermissions, SiteRoleName } from './types';

export function useRolePermissionMatrix(roles: RolePermissions[] | undefined) {
  const [activeRole, setActiveRole] = useState<SiteRoleName>('ADMIN');
  const [selectedPermissions, setSelectedPermissions] = useState<Set<string>>(() => new Set());
  const [syncedRoles, setSyncedRoles] = useState<RolePermissions[] | undefined>(undefined);

  // 角色数据到达或变化时，用服务端数据重置当前角色的勾选
  if (roles !== syncedRoles) {
    setSyncedRoles(roles);
    const current = roles?.find(r => r.role === activeRole);
    if (current) setSelectedPermissions(new Set(current.permissions));
  }

  // 手动刷新时即使数据未变也要丢弃未保存的勾选
  const resetFrom = useCallback(
    (fresh: RolePermissions[]) => {
      const current = fresh.find(r => r.role === activeRole);
      if (current) setSelectedPermissions(new Set(current.permissions));
    },
    [activeRole]
  );

  const selectRole = useCallback(
    (roleName: SiteRoleName) => {
      setActiveRole(roleName);
      const r = roles?.find(item => item.role === roleName);
      setSelectedPermissions(new Set(r ? r.permissions : []));
    },
    [roles]
  );

  const togglePermission = useCallback((code: string) => {
    setSelectedPermissions(prev => {
      const next = new Set(prev);
      if (next.has(code)) {
        next.delete(code);
      } else {
        next.add(code);
      }
      return next;
    });
  }, []);

  return { activeRole, selectedPermissions, selectRole, togglePermission, resetFrom };
}
