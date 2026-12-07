import React, { useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useSession } from '@/entities/session';
import {
  useCreateSiteRoleMutation, useDeleteSiteRoleMutation, useGetPermissionCatalogQuery,
  useGetSiteRolesQuery, useUpdateSiteRoleMutation, type SiteRole,
} from '@/entities/rbac';
import { errorMessage } from '@/shared/api';
import { useErrorToast, useToasts } from '@/shared/ui';
import { SiteRolesView } from './SiteRolesView';

export const SiteRolesPage: React.FC = () => {
  const { currentSite } = useSession();
  return <SiteRolesWorkspace key={currentSite} siteCode={currentSite} />;
};

const SiteRolesWorkspace: React.FC<{ siteCode: string }> = ({ siteCode }) => {
  const { isSuperAdmin, hasPermission, permissionsInCurrentSite } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();
  const { currentData: roles = [], isFetching, error } = useGetSiteRolesQuery(siteCode || skipToken);
  const { data: catalog = [], error: catalogError } = useGetPermissionCatalogQuery();
  const [createRole, createState] = useCreateSiteRoleMutation();
  const [updateRole, updateState] = useUpdateSiteRoleMutation();
  const [deleteRole, deleteState] = useDeleteSiteRoleMutation();
  const [selected, setSelected] = useState<SiteRole | null>(null);
  const [creating, setCreating] = useState(false);
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [permissions, setPermissions] = useState<Set<string>>(new Set());
  const canManage = isSuperAdmin || hasPermission('role:manage');

  useErrorToast(error, '加载站点角色失败', addToast);
  useErrorToast(catalogError, '加载权限目录失败', addToast);

  const selectRole = (role: SiteRole) => {
    setSelected(role);
    setCreating(false);
    setCode(role.code);
    setName(role.name);
    setPermissions(new Set(role.permissions));
  };
  const beginCreate = () => {
    setSelected(null);
    setCreating(true);
    setCode('');
    setName('');
    setPermissions(new Set());
  };
  const togglePermission = (permission: string) => {
    setPermissions(previous => {
      const next = new Set(previous);
      if (next.has(permission)) next.delete(permission);
      else next.add(permission);
      return next;
    });
  };
  const save = async () => {
    try {
      const saved = creating
        ? await createRole({ siteCode, code: code.trim(), name: name.trim(), permissions: [...permissions] }).unwrap()
        : selected && await updateRole({ siteCode, roleId: selected.id, expectedVersion: selected.version,
          name: name.trim(), permissions: [...permissions] }).unwrap();
      if (saved) selectRole(saved);
      addToast('success', '角色已保存');
    } catch (error: unknown) {
      addToast('error', errorMessage(error, '保存角色失败'));
    }
  };
  const remove = async () => {
    if (!selected || !window.confirm(`确定删除角色「${selected.name}」吗？`)) return;
    try {
      await deleteRole({ siteCode, roleId: selected.id, expectedVersion: selected.version }).unwrap();
      setSelected(null);
      setCreating(false);
      addToast('success', '角色已删除');
    } catch (error: unknown) {
      addToast('error', errorMessage(error, '删除角色失败'));
    }
  };

  return <SiteRolesView roles={roles} catalog={catalog} selected={selected} creating={creating}
    code={code} name={name} permissions={permissions} actorPermissions={permissionsInCurrentSite}
    canManage={canManage} isSuperAdmin={isSuperAdmin} loading={isFetching}
    saving={createState.isLoading || updateState.isLoading || deleteState.isLoading}
    toasts={toasts} onDismissToast={dismissToast} onSelect={selectRole} onCreate={beginCreate}
    onCodeChange={setCode} onNameChange={setName} onToggle={togglePermission} onSave={save} onDelete={remove} />;
};