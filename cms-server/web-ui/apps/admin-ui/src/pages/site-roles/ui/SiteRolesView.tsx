import React from 'react';
import { Plus, Save, Trash2 } from 'lucide-react';
import type { PermissionEntry, SiteRole } from '@/entities/rbac';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';

interface Props {
  roles: SiteRole[];
  catalog: PermissionEntry[];
  selected: SiteRole | null;
  creating: boolean;
  code: string;
  name: string;
  permissions: Set<string>;
  actorPermissions: string[];
  canManage: boolean;
  isSuperAdmin: boolean;
  loading: boolean;
  saving: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onSelect: (role: SiteRole) => void;
  onCreate: () => void;
  onCodeChange: (value: string) => void;
  onNameChange: (value: string) => void;
  onToggle: (code: string) => void;
  onSave: () => void;
  onDelete: () => void;
}

const GROUPS: Record<string, string> = {
  article: '文章', revision: '历史版本', reviewRecord: '审核记录', tag: '标签', column: '栏目',
  siteConfig: '站点配置', staffAccount: '成员', role: '角色', media: '媒体', wechat: '公众号',
};

export const SiteRolesView: React.FC<Props> = ({
  roles, catalog, selected, creating, code, name, permissions, actorPermissions, canManage, isSuperAdmin,
  loading, saving, toasts, onDismissToast, onSelect, onCreate, onCodeChange, onNameChange, onToggle, onSave, onDelete,
}) => {
  const groups = catalog.reduce<Record<string, PermissionEntry[]>>((result, permission) => {
    (result[permission.group] ??= []).push(permission);
    return result;
  }, {});
  const editing = creating || selected !== null;

  return <div className="space-y-[var(--spacing-24)]">
    <ToastContainer toasts={toasts} onDismiss={onDismissToast} />
    <PageHeader title="站点角色" actions={canManage && <button type="button" className={ui.btnPrimary} onClick={onCreate}>
      <Plus size={16} aria-hidden="true" /> 新建角色
    </button>} />
    <div className="grid gap-[var(--spacing-24)] lg:grid-cols-[minmax(190px,240px)_minmax(0,1fr)]">
      <nav aria-label="角色列表" className="space-y-[var(--spacing-4)]">
        {loading && roles.length === 0 ? <p className={ui.empty}>正在加载角色</p> : roles.map(role =>
          <button key={role.id} type="button" onClick={() => onSelect(role)} aria-current={selected?.id === role.id ? 'true' : undefined}
            className={`w-full rounded-md border px-[var(--spacing-12)] py-[var(--spacing-10)] text-left ${selected?.id === role.id ? 'border-accent bg-accent-subtle' : 'border-transparent hover:bg-raised'}`}>
            <span className="block text-sm font-medium text-ink">{role.name}</span>
            <span className="block text-xs text-ink-tertiary">{role.code} · {role.permissions.length} 项权限</span>
          </button>)}
      </nav>
      {!editing ? <div className={ui.empty}>选择角色</div> : <section className="min-w-0 space-y-[var(--spacing-20)]">
        <div className="grid gap-[var(--spacing-12)] sm:grid-cols-2">
          <label className={ui.label}>角色编码
            <input className={ui.input} value={code} onChange={event => onCodeChange(event.target.value)} disabled={!creating || !canManage} maxLength={64} />
          </label>
          <label className={ui.label}>角色名称
            <input className={ui.input} value={name} onChange={event => onNameChange(event.target.value)} disabled={!canManage} maxLength={120} />
          </label>
        </div>
        <div className="flex flex-wrap gap-[var(--spacing-8)]">
          <button type="button" className={ui.btnPrimary} onClick={onSave} disabled={!canManage || saving || !name.trim() || (creating && !code.trim())}>
            <Save size={16} aria-hidden="true" /> 保存
          </button>
          {selected && !selected.builtIn && canManage && <button type="button" className={ui.btnDangerGhost} onClick={onDelete} disabled={saving}>
            <Trash2 size={16} aria-hidden="true" /> 删除
          </button>}
        </div>
        {Object.entries(groups).map(([group, entries]) => <fieldset key={group} className="border-t border-border-subtle pt-[var(--spacing-12)]">
          <legend className="text-sm font-semibold text-ink">{GROUPS[group] ?? group}</legend>
          <div className="grid gap-[var(--spacing-8)] sm:grid-cols-2 xl:grid-cols-3">
            {entries.map(entry => {
              const checked = permissions.has(entry.code);
              const grantable = isSuperAdmin || actorPermissions.includes(entry.code);
              return <label key={entry.code} className="flex min-w-0 items-start gap-[var(--spacing-8)] py-[var(--spacing-6)] text-sm text-ink">
                <input type="checkbox" checked={checked} disabled={!canManage || (!grantable && !checked)} onChange={() => onToggle(entry.code)} />
                <span className="min-w-0"><span className="block">{entry.label}</span><span className="block break-all text-xs text-ink-tertiary">{entry.code}</span></span>
              </label>;
            })}
          </div>
        </fieldset>)}
      </section>}
    </div>
  </div>;
};