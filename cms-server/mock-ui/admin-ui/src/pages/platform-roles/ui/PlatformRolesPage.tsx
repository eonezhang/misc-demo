import React, { useCallback } from 'react';
import { useSession } from '../../../entities/session';
import { errorMessage } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { useGetRolesQuery, useUpdateRolePermissionsMutation } from '../api/roleApi';
import type { RolePermissions } from '../model/types';
import { useRolePermissionMatrix } from '../model/useRolePermissionMatrix';
import { PlatformRolesView } from './PlatformRolesView';

const EMPTY_ROLES: RolePermissions[] = [];

export const PlatformRolesPage: React.FC = () => {
  const { hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const { data: roles, isFetching, error, refetch } = useGetRolesQuery();
  const [updateRolePermissions, { isLoading: saving }] = useUpdateRolePermissionsMutation();
  const { activeRole, selectedPermissions, selectRole, togglePermission, resetFrom } = useRolePermissionMatrix(roles);
  useErrorToast(error, '获取角色权限映射失败', addToast);

  const canManage = hasPermission('siteMembership:manage');

  const handleRefresh = useCallback(async () => {
    try {
      resetFrom(await refetch().unwrap());
    } catch {
      // 加载失败已由 useErrorToast 提示
    }
  }, [refetch, resetFrom]);

  const handleTogglePermission = useCallback(
    (code: string, platformExclusive?: boolean) => {
      if (platformExclusive) {
        addToast('warning', '平台级特权不可授予站点角色');
        return;
      }
      togglePermission(code);
    },
    [togglePermission, addToast]
  );

  const handleSave = useCallback(async () => {
    if (!canManage) {
      addToast('error', '只有平台超级管理员 (SUPER_ADMIN) 可调整角色权限');
      return;
    }
    try {
      await updateRolePermissions({ role: activeRole, permissions: Array.from(selectedPermissions) }).unwrap();
      addToast('success', `角色 ${activeRole} 权限配置已保存`);
    } catch (err: unknown) {
      addToast('error', errorMessage(err, '保存角色权限失败'));
    }
  }, [canManage, activeRole, selectedPermissions, updateRolePermissions, addToast]);

  return (
    <PlatformRolesView
      roles={roles ?? EMPTY_ROLES}
      activeRole={activeRole}
      selectedPermissions={selectedPermissions}
      loading={isFetching}
      saving={saving}
      canManage={canManage}
      toasts={toasts}
      onDismissToast={dismissToast}
      onRefresh={handleRefresh}
      onSave={handleSave}
      onRoleChange={selectRole}
      onTogglePermission={handleTogglePermission}
    />
  );
};
