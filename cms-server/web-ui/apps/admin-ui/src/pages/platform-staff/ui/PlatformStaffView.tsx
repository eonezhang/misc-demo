import React, { useState } from 'react';
import type { StaffAccountItem } from '@/entities/staff';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import { UserPlus, KeyRound, Search, RefreshCw, X } from 'lucide-react';

export interface CreateStaffInput {
  username: string;
  password: string;
}

export interface ResetPasswordInput {
  staff: StaffAccountItem | null;
  password: string;
}

interface PlatformStaffViewProps {
  staffList: StaffAccountItem[];
  loading: boolean;
  refreshing: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onRefresh: () => void;
  // 成功返回 true，弹窗据此关闭并清空表单
  onCreateStaff: (input: CreateStaffInput) => Promise<boolean>;
  onToggleEnabled: (staff: StaffAccountItem) => void;
  onResetPassword: (input: ResetPasswordInput) => Promise<boolean>;
}

export const PlatformStaffView: React.FC<PlatformStaffViewProps> = ({
  staffList,
  loading,
  refreshing,
  toasts,
  onDismissToast,
  onRefresh,
  onCreateStaff,
  onToggleEnabled,
  onResetPassword,
}) => {
  const [filterQuery, setFilterQuery] = useState('');

  // 弹窗
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [newUsername, setNewUsername] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [savingNew, setSavingNew] = useState(false);

  const [passwordModalOpen, setPasswordModalOpen] = useState(false);
  const [selectedStaff, setSelectedStaff] = useState<StaffAccountItem | null>(null);
  const [resetPassword, setResetPassword] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);

  const handleCreateStaff = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingNew(true);
    const created = await onCreateStaff({ username: newUsername, password: newPassword });
    setSavingNew(false);
    if (created) {
      setCreateModalOpen(false);
      setNewUsername('');
      setNewPassword('');
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingPassword(true);
    const saved = await onResetPassword({ staff: selectedStaff, password: resetPassword });
    setSavingPassword(false);
    if (saved) {
      setPasswordModalOpen(false);
      setSelectedStaff(null);
      setResetPassword('');
    }
  };

  const filteredStaff = staffList.filter((s) =>
    s.username.toLowerCase().includes(filterQuery.toLowerCase())
  );

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="平台员工账号治理"
        description="全平台统一的员工认证主体库，跨站点授权前需先在此注册"
        actions={
          <>
            <button
              type="button"
              onClick={onRefresh}
              className={`${ui.btnSecondary} ${ui.icon}`}
              title="刷新"
              aria-label="刷新"
            >
              <RefreshCw className={`w-[18px] h-[18px] text-fg-3 ${refreshing ? 'animate-spin' : ''}`} strokeWidth={1.5} />
            </button>
            <button type="button" onClick={() => setCreateModalOpen(true)} className={ui.btnPrimary}>
              <UserPlus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>创建员工账号</span>
            </button>
          </>
        }
      />

      {/* 筛选栏 */}
      <div className={`${ui.card} p-[var(--spacing-16)] flex items-center justify-between gap-[var(--spacing-16)]`}>
        <div className="relative flex-1 max-w-sm">
          <Search className="w-[var(--spacing-16)] h-[var(--spacing-16)] absolute left-[var(--spacing-12)] top-[var(--spacing-10)] text-fg-3 pointer-events-none" strokeWidth={1.5} />
          <input
            type="text"
            placeholder="搜索用户名"
            aria-label="搜索用户名"
            value={filterQuery}
            onChange={(e) => setFilterQuery(e.target.value)}
            className={`${ui.input} pl-[calc(var(--spacing)*36)]!`}
          />
        </div>
        <div className="text-meta text-fg-3 tabular-nums">共 {staffList.length} 位员工</div>
      </div>

      {/* 员工表格 */}
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载员工列表</div>
        ) : filteredStaff.length === 0 ? (
          <div className={ui.empty}>未找到匹配的员工账号</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr>
                  <th className={ui.th}>ID</th>
                  <th className={ui.th}>用户名</th>
                  <th className={ui.th}>状态</th>
                  <th className={ui.th}>创建时间</th>
                  <th className={`${ui.th} text-right`}>操作</th>
                </tr>
              </thead>
              <tbody className="[&>tr:last-child>td]:border-b-0">
                {filteredStaff.map((staff) => (
                  <tr key={staff.id} className={ui.tr}>
                    <td className={`${ui.td} font-mono tabular-nums text-fg-3`}>{staff.id}</td>
                    <td className={ui.td}>
                      <div className="flex items-center gap-[var(--spacing-8)]">
                        <span
                          aria-hidden
                          className="w-[var(--spacing-28)] h-[var(--spacing-28)] shrink-0 rounded-full bg-raised text-fg-2 flex items-center justify-center text-xs font-medium"
                        >
                          {staff.username.slice(0, 2).toUpperCase()}
                        </span>
                        <span className="font-medium text-fg">{staff.username}</span>
                      </div>
                    </td>
                    <td className={ui.td}>
                      <span className="inline-flex items-center gap-[var(--spacing-8)]">
                        <span
                          aria-hidden
                          className={`w-[var(--spacing-6)] h-[var(--spacing-6)] rounded-full ${staff.enabled ? 'bg-forest' : 'bg-fg-3'}`}
                        />
                        <span className={staff.enabled ? 'text-fg' : 'text-fg-3'}>
                          {staff.enabled ? '正常' : '已停用'}
                        </span>
                      </span>
                    </td>
                    <td className={`${ui.td} tabular-nums whitespace-nowrap`}>{formatDateTime(staff.createdAt)}</td>
                    <td className={ui.td}>
                      <div className="flex items-center justify-end gap-[var(--spacing-4)]">
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedStaff(staff);
                            setPasswordModalOpen(true);
                          }}
                          className={`${ui.btnSecondary} ${ui.sm}`}
                        >
                          <KeyRound className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                          <span>重置密码</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => onToggleEnabled(staff)}
                          className={`${staff.enabled ? ui.btnDangerGhost : ui.btnSecondary} ${ui.sm}`}
                        >
                          {staff.enabled ? '停用' : '启用'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* 创建员工弹窗 */}
      {createModalOpen && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-md!`} role="dialog" aria-modal="true" aria-labelledby="create-staff-title">
            <div className="flex items-center justify-between gap-[var(--spacing-16)] pl-[var(--spacing-24)] pr-[var(--spacing-12)] pt-[var(--spacing-16)]">
              <h2 id="create-staff-title" className="font-serif text-lg font-semibold text-fg">
                创建新员工账号
              </h2>
              <button
                type="button"
                onClick={() => setCreateModalOpen(false)}
                className={`${ui.btnGhost} ${ui.icon}`}
                aria-label="关闭"
              >
                <X className="w-[18px] h-[18px]" strokeWidth={1.5} />
              </button>
            </div>
            <form onSubmit={handleCreateStaff} className="p-[var(--spacing-24)] pt-[var(--spacing-16)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="create-staff-username" className={ui.label}>
                  登录用户名<span className="text-danger">*</span>
                </label>
                <input
                  id="create-staff-username"
                  type="text"
                  required
                  placeholder="例如 staff_zhang"
                  value={newUsername}
                  onChange={(e) => setNewUsername(e.target.value)}
                  className={ui.input}
                />
              </div>
              <div>
                <label htmlFor="create-staff-password" className={ui.label}>
                  初始密码<span className="text-danger">*</span>
                </label>
                <input
                  id="create-staff-password"
                  type="password"
                  required
                  placeholder="请输入至少 6 位初始密码"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className={ui.input}
                />
              </div>
              <div className="flex justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setCreateModalOpen(false)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={savingNew} className={ui.btnPrimary}>
                  {savingNew ? '创建中' : '确认创建'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* 重置密码弹窗 */}
      {passwordModalOpen && selectedStaff && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-md!`} role="dialog" aria-modal="true" aria-labelledby="reset-password-title">
            <div className="flex items-center justify-between gap-[var(--spacing-16)] pl-[var(--spacing-24)] pr-[var(--spacing-12)] pt-[var(--spacing-16)]">
              <h2 id="reset-password-title" className="font-serif text-lg font-semibold text-fg min-w-0 truncate">
                重置密码：{selectedStaff.username}
              </h2>
              <button
                type="button"
                onClick={() => setPasswordModalOpen(false)}
                className={`${ui.btnGhost} ${ui.icon}`}
                aria-label="关闭"
              >
                <X className="w-[18px] h-[18px]" strokeWidth={1.5} />
              </button>
            </div>
            <form onSubmit={handleResetPassword} className="p-[var(--spacing-24)] pt-[var(--spacing-16)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="reset-password-input" className={ui.label}>
                  新密码<span className="text-danger">*</span>
                </label>
                <input
                  id="reset-password-input"
                  type="password"
                  required
                  placeholder="请输入新密码"
                  value={resetPassword}
                  onChange={(e) => setResetPassword(e.target.value)}
                  className={ui.input}
                />
              </div>
              <div className="flex justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setPasswordModalOpen(false)} className={ui.btnSecondary}>
                  取消
                </button>
                <button type="submit" disabled={savingPassword} className={ui.btnPrimary}>
                  {savingPassword ? '保存中' : '确认重置'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
