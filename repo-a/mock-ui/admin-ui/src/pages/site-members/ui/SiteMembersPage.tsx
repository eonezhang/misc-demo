import React, { useCallback } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useSession } from '../../../entities/session';
import { useGetStaffAccountsQuery, type StaffAccountItem } from '../../../entities/staff';
import { errorMessage } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import {
  useAddSiteMemberMutation,
  useGetSiteMembersQuery,
  useRemoveSiteMemberMutation,
} from '../api/siteMemberApi';
import type { AddSiteMemberPayload, SiteMemberItem } from '../model/types';
import { SiteMembersView } from './SiteMembersView';

const EMPTY_MEMBERS: SiteMemberItem[] = [];
const EMPTY_STAFF: StaffAccountItem[] = [];

export const SiteMembersPage: React.FC = () => {
  const { currentSite, isSuperAdmin } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const { currentData: members = EMPTY_MEMBERS, isFetching, error } = useGetSiteMembersQuery(currentSite);
  // 仅超管可分配成员，加载失败静默忽略
  const { data: allStaff = EMPTY_STAFF } = useGetStaffAccountsQuery(isSuperAdmin ? undefined : skipToken);
  const [addSiteMember] = useAddSiteMemberMutation();
  const [removeSiteMember] = useRemoveSiteMemberMutation();
  useErrorToast(error, '加载成员失败', addToast);

  const handleAddMember = useCallback(
    async (payload: AddSiteMemberPayload) => {
      try {
        await addSiteMember({ siteCode: currentSite, payload }).unwrap();
        addToast('success', '已将成员纳入本站并授予指定角色！');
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

  return (
    <SiteMembersView
      members={members}
      allStaff={allStaff}
      loading={isFetching && members === EMPTY_MEMBERS}
      isSuperAdmin={isSuperAdmin}
      toasts={toasts}
      onDismissToast={dismissToast}
      onAddMember={handleAddMember}
      onRemoveMember={handleRemoveMember}
    />
  );
};
