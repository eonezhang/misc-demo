import React, { useState, useEffect } from 'react';
import { adminApi } from '../api/client';
import { RolePermissions } from '../api/types';
import { useAuth } from '../context/AuthContext';
import { ToastContainer, ToastMessage } from '../components/Toast';
import {
  Shield,
  Save,
  RefreshCw,
  Lock,
  Check,
} from 'lucide-react';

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
      { code: 'column:manage', label: '栏目治理', description: '维护两级栏目树、排序与SEO' },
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
    groupName: '平台级特权 (系统保留硬约束)',
    permissions: [
      { code: 'site:create', label: '创建站点', description: '仅 SUPER_ADMIN 独占，禁止授予站点角色', platformExclusive: true },
      { code: 'site:disable', label: '停用站点', description: '仅 SUPER_ADMIN 独占，禁止授予站点角色', platformExclusive: true },
      { code: 'siteMembership:manage', label: '跨站成员治理', description: '仅 SUPER_ADMIN 独占，管理全平台站点归属', platformExclusive: true },
    ],
  },
];

export const PlatformRolesPage: React.FC = () => {
  const { hasPermission } = useAuth();
  const [roles, setRoles] = useState<RolePermissions[]>([]);
  const [activeRole, setActiveRole] = useState<'ADMIN' | 'AUDITOR' | 'EDITOR'>('ADMIN');
  const [selectedPermissions, setSelectedPermissions] = useState<Set<string>>(new Set());
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  // Toast
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => {
      setToasts(prev => prev.filter(t => t.id !== id));
    }, 4000);
  };
  const dismissToast = (id: string) => {
    setToasts(prev => prev.filter(t => t.id !== id));
  };

  const canManage = hasPermission('siteMembership:manage');

  const fetchRoles = async () => {
    setLoading(true);
    try {
      const data = await adminApi.getRoles();
      setRoles(data);
      const current = data.find((r) => r.role === activeRole);
      if (current) {
        setSelectedPermissions(new Set(current.permissions));
      }
    } catch (err: any) {
      addToast('error', err.message || '获取角色权限映射失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchRoles();
  }, []);

  const handleRoleChange = (roleName: 'ADMIN' | 'AUDITOR' | 'EDITOR') => {
    setActiveRole(roleName);
    const r = roles.find((item) => item.role === roleName);
    if (r) {
      setSelectedPermissions(new Set(r.permissions));
    } else {
      setSelectedPermissions(new Set());
    }
  };

  const togglePermission = (code: string, platformExclusive?: boolean) => {
    if (platformExclusive) {
      addToast('warning', '平台级特权不可授予站点角色');
      return;
    }
    const next = new Set(selectedPermissions);
    if (next.has(code)) {
      next.delete(code);
    } else {
      next.add(code);
    }
    setSelectedPermissions(next);
  };

  const handleSave = async () => {
    if (!canManage) {
      addToast('error', '只有平台超级管理员 (SUPER_ADMIN) 可调整角色权限');
      return;
    }
    setSaving(true);
    try {
      await adminApi.updateRolePermissions(activeRole, Array.from(selectedPermissions));
      addToast('success', `角色 ${activeRole} 权限配置已保存`);
      // refresh roles in state
      setRoles((prev) =>
        prev.map((r) =>
          r.role === activeRole ? { ...r, permissions: Array.from(selectedPermissions) } : r
        )
      );
    } catch (err: any) {
      addToast('error', err.message || '保存角色权限失败');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={dismissToast} />
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <Shield className="w-6 h-6 text-indigo-600" />
            全局角色权限矩阵 (RBAC)
          </h1>
          <p className="text-sm text-gray-500 mt-1">
            定义站点内置角色 (ADMIN / AUDITOR / EDITOR) 拥有的细粒度权限码。平台级硬约束禁止将平台权限下放。
          </p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={fetchRoles}
            className="p-2 border border-gray-200 rounded-lg text-gray-600 hover:bg-gray-50"
            title="刷新"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          </button>
          <button
            onClick={handleSave}
            disabled={saving || !canManage}
            className="inline-flex items-center gap-2 px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 shadow-sm"
          >
            <Save className="w-4 h-4" />
            {saving ? '保存中...' : `保存 ${activeRole} 权限配置`}
          </button>
        </div>
      </div>

      {/* Role Tabs */}
      <div className="bg-white rounded-xl border border-gray-200 p-2 shadow-sm flex items-center gap-2">
        {(['ADMIN', 'AUDITOR', 'EDITOR'] as const).map((r) => {
          const isActive = activeRole === r;
          const roleData = roles.find((item) => item.role === r);
          const count = roleData?.permissions.length ?? 0;
          return (
            <button
              key={r}
              onClick={() => handleRoleChange(r)}
              className={`flex-1 flex items-center justify-center gap-2 py-3 px-4 rounded-lg font-medium text-sm transition-all ${
                isActive
                  ? 'bg-indigo-50 text-indigo-700 border border-indigo-200 shadow-sm'
                  : 'text-gray-600 hover:bg-gray-50 border border-transparent'
              }`}
            >
              <Shield className={`w-4 h-4 ${isActive ? 'text-indigo-600' : 'text-gray-400'}`} />
              <span>{r}</span>
              <span
                className={`text-xs px-2 py-0.5 rounded-full ${
                  isActive ? 'bg-indigo-200/60 text-indigo-800' : 'bg-gray-100 text-gray-500'
                }`}
              >
                {count} 项
              </span>
            </button>
          );
        })}
      </div>

      {/* Permission groups */}
      <div className="space-y-6">
        {PERMISSION_GROUPS.map((group) => (
          <div
            key={group.groupName}
            className="bg-white rounded-xl border border-gray-200 shadow-sm overflow-hidden"
          >
            <div className="px-6 py-4 bg-gray-50/80 border-b border-gray-200 flex items-center justify-between">
              <h3 className="font-semibold text-gray-900 text-sm">{group.groupName}</h3>
              <span className="text-xs text-gray-500">{group.permissions.length} 个功能项</span>
            </div>
            <div className="p-6 grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {group.permissions.map((perm) => {
                const isChecked = selectedPermissions.has(perm.code);
                const isLocked = perm.platformExclusive;

                return (
                  <div
                    key={perm.code}
                    onClick={() => !isLocked && togglePermission(perm.code, perm.platformExclusive)}
                    className={`relative flex items-start gap-3 p-3.5 rounded-lg border transition-all ${
                      isLocked
                        ? 'bg-gray-50 border-gray-200 opacity-60 cursor-not-allowed'
                        : isChecked
                        ? 'bg-indigo-50/40 border-indigo-300 shadow-xs cursor-pointer'
                        : 'bg-white border-gray-200 hover:border-gray-300 hover:bg-gray-50/50 cursor-pointer'
                    }`}
                  >
                    <div className="pt-0.5">
                      {isLocked ? (
                        <div className="w-4 h-4 rounded bg-gray-200 flex items-center justify-center text-gray-500">
                          <Lock className="w-3 h-3" />
                        </div>
                      ) : (
                        <div
                          className={`w-4 h-4 rounded flex items-center justify-center border transition-colors ${
                            isChecked
                              ? 'bg-indigo-600 border-indigo-600 text-white'
                              : 'border-gray-300 bg-white'
                          }`}
                        >
                          {isChecked && <Check className="w-3 h-3 stroke-[3]" />}
                        </div>
                      )}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-semibold text-gray-900">{perm.label}</span>
                        {isLocked && (
                          <span className="text-[10px] font-mono px-1.5 py-0.2 bg-red-100 text-red-700 rounded">
                            平台保留
                          </span>
                        )}
                      </div>
                      <p className="text-[11px] text-gray-500 mt-0.5 line-clamp-1">
                        {perm.description}
                      </p>
                      <div className="text-[10px] font-mono text-gray-400 mt-1 select-all">
                        {perm.code}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
