import React from 'react';
import { roleLabel } from '@/entities/session';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { RolePermissions, SiteRoleName } from '../model/types';
import { Save, RefreshCw, Lock, Check } from 'lucide-react';

interface PermissionGroup {
  groupName: string;
  permissions: {
    code: string;
    label: string;
    description: string;
    platformExclusive?: boolean;
  }[];
}

const PERMISSION_GROUPS: PermissionGroup[] = [
  {
    groupName: '文章与创作生命周期',
    permissions: [
      { code: 'article:create', label: '创建草稿', description: '允许起草新文章' },
      { code: 'article:update', label: '编辑修改', description: '允许编辑自己拥有或可改的文章' },
      { code: 'article:submit', label: '提交送审', description: '将草稿推入待审核状态' },
      { code: 'article:withdrawSubmission', label: '撤回提审', description: '将待审文章撤回为草稿' },
      { code: 'article:approve', label: '审核通过', description: '批准文章并立即发布或排期' },
      { code: 'article:reject', label: '审核驳回', description: '将待审文章驳回并附带原因' },
      { code: 'article:withdraw', label: '下线文章', description: '将已发布文章下线撤回' },
      { code: 'article:delete', label: '删除文章', description: '物理/软删除文章记录' },
      { code: 'article:readAny', label: '查看任意文章', description: '查看站点内所有状态文章' },
    ],
  },
  {
    groupName: '审计与历史版本',
    permissions: [
      { code: 'revision:readHistory', label: '查看版本快照', description: '查阅文章历次发布快照与差异' },
      { code: 'reviewRecord:read', label: '查看审核日志', description: '查看文章历次审核驳回/通过理由' },
    ],
  },
  {
    groupName: '分类、标签与栏目',
    permissions: [
      { code: 'column:manage', label: '栏目治理', description: '维护两级栏目树、排序与 SEO' },
      { code: 'tag:attach', label: '贴标关联', description: '向文章打标签或新建标签' },
      { code: 'tag:rename', label: '标签重命名', description: '更新标签显示名称' },
      { code: 'tag:merge', label: '标签合并', description: '将冗余标签合并至目标标签' },
      { code: 'tag:deactivate', label: '标签停用', description: '停用弃用标签' },
      { code: 'tag:delete', label: '标签删除', description: '清理无关联标签' },
    ],
  },
  {
    groupName: '媒体资产与站点配置',
    permissions: [
      { code: 'media:upload', label: '媒体上传', description: '上传图片与音视频媒体文件' },
      { code: 'media:readAny', label: '检索媒体库', description: '查看全站素材与缩略图' },
      { code: 'media:delete', label: '删除媒体', description: '物理清理媒体文件' },
      { code: 'siteConfig:manage', label: '站点配置治理', description: '修改站点名称、域名及高级参数' },
      { code: 'staffAccount:manage', label: '员工账号维护', description: '创建与重置员工账号状态' },
    ],
  },
  {
    groupName: '平台级特权（系统保留硬约束）',
    permissions: [
      { code: 'site:create', label: '创建站点', description: '仅平台超级管理员独占，禁止授予站点角色', platformExclusive: true },
      { code: 'site:disable', label: '停用站点', description: '仅平台超级管理员独占，禁止授予站点角色', platformExclusive: true },
      { code: 'siteMembership:manage', label: '跨站成员治理', description: '仅平台超级管理员独占，管理全平台站点归属', platformExclusive: true },
    ],
  },
];

interface PlatformRolesViewProps {
  roles: RolePermissions[];
  activeRole: SiteRoleName;
  selectedPermissions: Set<string>;
  loading: boolean;
  saving: boolean;
  canManage: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onRefresh: () => void;
  onSave: () => void;
  onRoleChange: (role: SiteRoleName) => void;
  onTogglePermission: (code: string, platformExclusive?: boolean) => void;
}

export const PlatformRolesView: React.FC<PlatformRolesViewProps> = ({
  roles,
  activeRole,
  selectedPermissions,
  loading,
  saving,
  canManage,
  toasts,
  onDismissToast,
  onRefresh,
  onSave,
  onRoleChange,
  onTogglePermission,
}) => {
  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="全局角色权限矩阵"
        description="定义站点内置角色（站点管理员、审核员、编辑）拥有的细粒度权限；平台级权限受硬约束保护，禁止下放给站点角色"
        actions={
          <>
            <button
              type="button"
              onClick={onRefresh}
              className={`${ui.btnSecondary} ${ui.icon}`}
              title="刷新"
              aria-label="刷新"
            >
              <RefreshCw className={`w-[18px] h-[18px] text-fg-3 ${loading ? 'animate-spin' : ''}`} strokeWidth={1.5} />
            </button>
            <button type="button" onClick={onSave} disabled={saving || !canManage} className={ui.btnPrimary}>
              <Save className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              {saving ? '保存中' : `保存${roleLabel(activeRole)}权限配置`}
            </button>
          </>
        }
      />

      {/* 角色切换：分段控件 */}
      <div className="inline-flex items-center gap-[var(--spacing-4)] rounded-lg bg-raised p-[var(--spacing-4)]">
        {(['ADMIN', 'AUDITOR', 'EDITOR'] as const).map((r) => {
          const isActive = activeRole === r;
          const roleData = roles.find((item) => item.role === r);
          const count = roleData?.permissions.length ?? 0;
          return (
            <button
              key={r}
              type="button"
              onClick={() => onRoleChange(r)}
              aria-pressed={isActive}
              className={`inline-flex items-center gap-[var(--spacing-8)] h-[var(--spacing-32)] px-[var(--spacing-12)] rounded-md border text-sm transition-colors duration-150 ${
                isActive
                  ? 'bg-surface border-line text-fg font-medium'
                  : 'border-transparent text-fg-2 hover:text-fg'
              }`}
            >
              <span>{roleLabel(r)}</span>
              <span className="text-xs font-normal text-fg-3 tabular-nums">{count} 项</span>
            </button>
          );
        })}
      </div>

      {/* 权限分组 */}
      <div className="space-y-[var(--spacing-24)]">
        {PERMISSION_GROUPS.map((group) => (
          <section key={group.groupName} className={ui.card}>
            <div className={ui.cardHeader}>
              <h2 className={ui.cardTitle}>{group.groupName}</h2>
              <span className={`${ui.hint} tabular-nums`}>{group.permissions.length} 个功能项</span>
            </div>
            <div className="p-[var(--spacing-20)] grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-[var(--spacing-12)]">
              {group.permissions.map((perm) => {
                const isChecked = selectedPermissions.has(perm.code);
                const isLocked = perm.platformExclusive;

                return (
                  <button
                    key={perm.code}
                    type="button"
                    onClick={() => !isLocked && onTogglePermission(perm.code, perm.platformExclusive)}
                    disabled={isLocked}
                    aria-pressed={isLocked ? undefined : isChecked}
                    className={`flex items-start gap-[var(--spacing-12)] p-[var(--spacing-16)] rounded-lg border text-left transition-colors duration-150 ${
                      isLocked
                        ? 'bg-raised border-line cursor-not-allowed'
                        : isChecked
                        ? 'bg-forest-soft border-forest cursor-pointer'
                        : 'bg-surface border-line hover:border-line-strong hover:bg-raised/60 cursor-pointer'
                    }`}
                  >
                    <span className="pt-[var(--spacing-2)] shrink-0">
                      {isLocked ? (
                        <Lock className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                      ) : (
                        <span
                          className={`w-[var(--spacing-16)] h-[var(--spacing-16)] rounded flex items-center justify-center border transition-colors duration-150 ${
                            isChecked ? 'border-accent bg-accent text-on-accent' : 'bg-surface border-line-strong'
                          }`}
                        >
                          {isChecked && <Check className="w-[var(--spacing-12)] h-[var(--spacing-12)]" strokeWidth={2.5} />}
                        </span>
                      )}
                    </span>
                    <span className="flex-1 min-w-0">
                      <span className="flex items-center gap-[var(--spacing-8)]">
                        <span className={`text-sm font-medium ${isLocked ? 'text-fg-2' : 'text-fg'}`}>{perm.label}</span>
                        {isLocked && <span className={ui.tag}>平台保留</span>}
                      </span>
                      <span className="block mt-[var(--spacing-2)] text-meta text-fg-3 line-clamp-1">{perm.description}</span>
                      <span className={`block mt-[var(--spacing-4)] ${ui.mono}`}>{perm.code}</span>
                    </span>
                  </button>
                );
              })}
            </div>
          </section>
        ))}
      </div>
    </div>
  );
};
