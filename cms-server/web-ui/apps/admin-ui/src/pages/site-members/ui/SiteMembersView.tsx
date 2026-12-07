import React, { useState } from 'react';
import type { SiteRole } from '@/entities/rbac';
import { roleLabel } from '@/entities/session';
import type { StaffAccountItem } from '@/entities/staff';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { AddSiteMemberPayload, SiteMemberItem, SiteMemberRole } from '../model/types';
import { UserPlus, UserRoundCog } from 'lucide-react';

interface SiteMembersViewProps {
  members: SiteMemberItem[];
  roles: SiteRole[];
  allStaff: StaffAccountItem[];
  loading: boolean;
  isSuperAdmin: boolean;
  canManage: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  // 成功返回 true，弹窗据此关闭
  onAddMember: (payload: AddSiteMemberPayload) => Promise<boolean>;
  onRemoveMember: (member: SiteMemberItem) => void;
  onEditRoles: (member: SiteMemberItem) => void;
}

export const SiteMembersView: React.FC<SiteMembersViewProps> = ({
  members,
  roles,
  allStaff,
  loading,
  isSuperAdmin,
  canManage,
  toasts,
  onDismissToast,
  onAddMember,
  onRemoveMember,
  onEditRoles,
}) => {
  // 添加成员弹窗
  const [addModal, setAddModal] = useState(false);
  const [selectedStaffId, setSelectedStaffId] = useState<number | undefined>(undefined);
  const [selectedRole, setSelectedRole] = useState<SiteMemberRole>('EDITOR');
  const [submitting, setSubmitting] = useState(false);

  const handleAddMember = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedStaffId) return;

    setSubmitting(true);
    const added = await onAddMember({ staffAccountId: selectedStaffId, role: selectedRole });
    setSubmitting(false);
    if (added) setAddModal(false);
  };

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="站点成员"
        description="管理有权访问本站的人员；后台账号全局通用，同一个人可在不同站点担任不同角色"
        actions={
          isSuperAdmin && (
            <button
              type="button"
              onClick={() => {
                setSelectedStaffId(undefined);
                setSelectedRole('EDITOR');
                setAddModal(true);
              }}
              className={ui.btnPrimary}
            >
              <UserPlus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>添加成员</span>
            </button>
          )
        }
      />

      {/* 成员表格 */}
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载成员</div>
        ) : members.length === 0 ? (
          <div className={ui.empty}>本站暂无成员</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead>
                <tr>
                  <th className={ui.th}>用户名</th>
                  <th className={ui.th}>本站角色</th>
                  <th className={ui.th}>加入时间</th>
                  <th className={`${ui.th} text-right`}>操作</th>
                </tr>
              </thead>
              <tbody>
                {members.map(m => (
                  <tr key={m.staffAccountId} className={ui.tr}>
                    <td className={`${ui.td} font-mono font-medium text-fg`}>{m.username}</td>
                    <td className={ui.td}>
                      <span className="inline-flex flex-wrap items-center gap-[var(--spacing-8)]">
                        {m.roles.length === 0 ? <span className="text-fg-3">无角色</span> : m.roles.map(role =>
                          <span key={role} className={ui.tag}>{roles.find(item => item.code === role)?.name || roleLabel(role)}</span>)}
                      </span>
                    </td>
                    <td className={`${ui.td} tabular-nums text-fg-3`}>{formatDateTime(m.joinedAt)}</td>
                    <td className={`${ui.td} text-right`}>
                      {canManage && <button type="button" onClick={() => onEditRoles(m)}
                        className={`${ui.btnGhost} ${ui.sm}`} title="管理角色" aria-label={`管理 ${m.username} 的角色`}>
                        <UserRoundCog size={16} aria-hidden="true" />
                      </button>}
                      {canManage && (
                        <button
                          type="button"
                          onClick={() => onRemoveMember(m)}
                          className={`${ui.btnDangerGhost} ${ui.sm}`}
                        >
                          移出本站
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* 添加成员弹窗（仅平台超级管理员） */}
      {addModal && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} max-w-sm p-[var(--spacing-24)]`} role="dialog" aria-modal="true" aria-labelledby="member-add-title">
            <h3 id="member-add-title" className={ui.cardTitle}>添加本站成员</h3>
            <form onSubmit={handleAddMember} className="mt-[var(--spacing-16)] space-y-[var(--spacing-16)]">
              <div>
                <label htmlFor="member-staff" className={ui.label}>后台账号</label>
                <select
                  id="member-staff"
                  required
                  value={selectedStaffId || ''}
                  onChange={e => setSelectedStaffId(parseInt(e.target.value, 10))}
                  className={ui.input}
                >
                  <option value="">选择账号</option>
                  {allStaff.map(s => (
                    <option key={s.id} value={s.id}>
                      {s.username}{s.enabled ? '' : '（已停用）'}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label htmlFor="member-role" className={ui.label}>本站角色</label>
                <select
                  id="member-role"
                  value={selectedRole}
                  onChange={e => setSelectedRole(e.target.value as 'EDITOR' | 'AUDITOR' | 'ADMIN')}
                  className={ui.input}
                >
                  <option value="EDITOR">{roleLabel('EDITOR')}：内容创作与草稿</option>
                  <option value="AUDITOR">{roleLabel('AUDITOR')}：内容审校与发布</option>
                  <option value="ADMIN">{roleLabel('ADMIN')}：站点配置与栏目管理</option>
                </select>
              </div>

              <div className="flex items-center justify-end gap-[var(--spacing-8)] pt-[var(--spacing-8)]">
                <button type="button" onClick={() => setAddModal(false)} className={ui.btnSecondary}>
                  取消
                </button>
                <button
                  type="submit"
                  disabled={submitting || !selectedStaffId}
                  className={ui.btnPrimary}
                >
                  添加
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
