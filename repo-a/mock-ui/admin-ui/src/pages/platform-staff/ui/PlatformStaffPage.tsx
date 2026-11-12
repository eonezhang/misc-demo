import React, { useCallback } from 'react';
import {
  useCreateStaffAccountMutation,
  useGetStaffAccountsQuery,
  useUpdateStaffAccountMutation,
  type StaffAccountItem,
} from '../../../entities/staff';
import { errorMessage } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { PlatformStaffView, type CreateStaffInput, type ResetPasswordInput } from './PlatformStaffView';

const EMPTY_STAFF: StaffAccountItem[] = [];

export const PlatformStaffPage: React.FC = () => {
  const { toasts, addToast, dismissToast } = useToasts();

  const { data: staffList = EMPTY_STAFF, isFetching, error, refetch } = useGetStaffAccountsQuery();
  const [createStaffAccount] = useCreateStaffAccountMutation();
  const [updateStaffAccount] = useUpdateStaffAccountMutation();
  useErrorToast(error, '获取员工账号失败', addToast);

  const handleCreateStaff = useCallback(
    async ({ username, password }: CreateStaffInput) => {
      if (!username.trim() || !password.trim()) {
        addToast('error', '请输入用户名和密码');
        return false;
      }
      try {
        await createStaffAccount({ username: username.trim(), password }).unwrap();
        addToast('success', `员工账号 "${username}" 创建成功`);
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '创建账号失败'));
        return false;
      }
    },
    [createStaffAccount, addToast]
  );

  const handleToggleEnabled = useCallback(
    async (staff: StaffAccountItem) => {
      const actionDesc = staff.enabled ? '禁用' : '启用';
      if (!window.confirm(`确定要${actionDesc}员工账号 "${staff.username}" 吗？`)) {
        return;
      }
      try {
        await updateStaffAccount({ id: staff.id, payload: { enabled: !staff.enabled } }).unwrap();
        addToast('success', `已${actionDesc}账号 "${staff.username}"`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, `${actionDesc}账号失败`));
      }
    },
    [updateStaffAccount, addToast]
  );

  const handleResetPassword = useCallback(
    async ({ staff, password }: ResetPasswordInput) => {
      if (!staff || !password.trim()) {
        addToast('error', '请输入新密码');
        return false;
      }
      try {
        await updateStaffAccount({ id: staff.id, payload: { password: password.trim() } }).unwrap();
        addToast('success', `员工 "${staff.username}" 密码重置成功`);
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '重置密码失败'));
        return false;
      }
    },
    [updateStaffAccount, addToast]
  );

  return (
    <PlatformStaffView
      staffList={staffList}
      loading={isFetching && staffList === EMPTY_STAFF}
      refreshing={isFetching}
      toasts={toasts}
      onDismissToast={dismissToast}
      onRefresh={refetch}
      onCreateStaff={handleCreateStaff}
      onToggleEnabled={handleToggleEnabled}
      onResetPassword={handleResetPassword}
    />
  );
};
