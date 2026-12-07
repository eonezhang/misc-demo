import React, { useCallback, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useGetMemberRolesQuery, useGetSiteRolesQuery, useUpdateMemberRolesMutation } from '@/entities/rbac';
import { useSession } from '@/entities/session';
import { useGetStaffAccountsQuery, type StaffAccountItem } from '@/entities/staff';
import { errorMessage } from '@/shared/api';
import { useErrorToast, useToasts } from '@/shared/ui';
import {
  useAddSiteMemberMutation,
  useGetSiteMembersQuery,
  useRemoveSiteMemberMutation,
} from '../api/siteMemberApi';
import type { AddSiteMemberPayload, SiteMemberItem } from '../model/types';
import { SiteMembersView } from './SiteMembersView';
import { MemberRolesDialog } from './MemberRolesDialog';

const EMPTY_MEMBERS: SiteMemberItem[] = [];
const EMPTY_STAFF: StaffAccountItem[] = [];

export const SiteMembersPage: React.FC = () => {
  const { currentSite } = useSession();
  return <SiteMembersWorkspace key={currentSite} />;
};

const SiteMembersWorkspace: React.FC = () => {
  const { currentSite, isSuperAdmin, hasPermission, permissionsInCurrentSite } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();
  const [selectedMember, setSelectedMember] = useState<SiteMemberItem | null>(null);
  const [draft, setDraft] = useState<{ version: number; roleIds: Set<number> } | null>(null);

  const { currentData: members = EMPTY_MEMBERS, isFetching, error } = useGetSiteMembersQuery(currentSite);
  // 仅超管可分配成员，加载失败静默忽略
  const { data: allStaff = EMPTY_STAFF } = useGetStaffAccountsQuery(isSuperAdmin ? undefined : skipToken);
  const [addSiteMember] = useAddSiteMemberMutation();
  const [removeSiteMember] = useRemoveSiteMemberMutation();
  const [updateMemberRoles, { isLoading: savingRoles }] = useUpdateMemberRolesMutation();
  const { currentData: roles = [] } = useGetSiteRolesQuery(currentSite || skipToken);
  const { currentData: assignments, isFetching: loadingRoles, error: assignmentError } = useGetMemberRolesQuery(
    selectedMember ? { siteCode: currentSite, staffAccountId: selectedMember.staffAccountId } : skipToken
  );
  useErrorToast(error, '加载成员失败', addToast);
  useErrorToast(assignmentError, '加载成员角色失败', addToast);

  const handleAddMember = useCallback(
    async (payload: AddSiteMemberPayload) => {
      try {
        await addSiteMember({ siteCode: currentSite, payload }).unwrap();
        addToast('success', '已将成员纳入本站并授予指定角色');
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '添加成员失败'));
        return false;
      }
    },
    [currentSite, addSiteMember, addToast]
  );

  const handleRemoveMember = useCallback(
    async (m: SiteMemberItem) => {
      if (!window.confirm(`确定要将 ${m.username} 移出本站吗？`)) return;
      try {
        await removeSiteMember({ siteCode: currentSite, staffAccountId: m.staffAccountId }).unwrap();
        addToast('success', `已移出成员 ${m.username}`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '移出成员失败'));
      }
    },
    [currentSite, removeSiteMember, addToast]
  );

  const toggleRole = (roleId: number) => {
    setDraft(previous => {
      const current = previous ?? (assignments && { version: assignments.version, roleIds: new Set(assignments.roleIds) });
      if (!current) return null;
      const next = new Set(current.roleIds);
      if (next.has(roleId)) next.delete(roleId);
      else next.add(roleId);
      return { ...current, roleIds: next };
    });
  };

  const saveRoles = async () => {
    const current = draft ?? (assignments && { version: assignments.version, roleIds: new Set(assignments.roleIds) });
    if (!selectedMember || !current) return;
    try {
      await updateMemberRoles({ siteCode: currentSite, staffAccountId: selectedMember.staffAccountId,
        expectedVersion: current.version, roleIds: [...current.roleIds] }).unwrap();
      setSelectedMember(null);
      setDraft(null);
      addToast('success', '成员角色已更新');
    } catch (error: unknown) {
      addToast('error', errorMessage(error, '更新成员角色失败'));
    }
  };

  return <>
    <SiteMembersView
      members={members}
      roles={roles}
      allStaff={allStaff}
      loading={isFetching && members === EMPTY_MEMBERS}
      isSuperAdmin={isSuperAdmin}
      canManage={isSuperAdmin || hasPermission('staffAccount:manage')}
      toasts={toasts}
      onDismissToast={dismissToast}
      onAddMember={handleAddMember}
      onRemoveMember={handleRemoveMember}
      onEditRoles={member => { setDraft(null); setSelectedMember(member); }}
    />
    {selectedMember && <MemberRolesDialog member={selectedMember} roles={roles}
      selectedRoleIds={draft?.roleIds ?? new Set(assignments?.roleIds ?? [])}
      actorPermissions={permissionsInCurrentSite} isSuperAdmin={isSuperAdmin} loading={loadingRoles || !assignments}
      saving={savingRoles} onToggle={toggleRole} onSave={saveRoles} onClose={() => { setSelectedMember(null); setDraft(null); }} />}
  </>;
};
