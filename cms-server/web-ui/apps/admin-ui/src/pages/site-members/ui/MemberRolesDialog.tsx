import React, { useEffect, useRef } from 'react';
import type { SiteRole } from '@/entities/rbac';
import { ui } from '@/shared/ui';
import type { SiteMemberItem } from '../model/types';

interface Props {
  member: SiteMemberItem;
  roles: SiteRole[];
  selectedRoleIds: Set<number>;
  actorPermissions: string[];
  isSuperAdmin: boolean;
  loading: boolean;
  saving: boolean;
  onToggle: (roleId: number) => void;
  onSave: () => void;
  onClose: () => void;
}

export const MemberRolesDialog: React.FC<Props> = ({
  member, roles, selectedRoleIds, actorPermissions, isSuperAdmin, loading, saving, onToggle, onSave, onClose,
}) => {
  const dialogRef = useRef<HTMLDivElement>(null);
  const closeRef = useRef(onClose);
  useEffect(() => { closeRef.current = onClose; }, [onClose]);
  useEffect(() => {
    const previous = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const dialog = dialogRef.current;
    const focusable = () => [...(dialog?.querySelectorAll<HTMLElement>(
      'button:not([disabled]), input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])'
    ) ?? [])];
    focusable()[0]?.focus();
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        closeRef.current();
      } else if (event.key === 'Tab') {
        const elements = focusable();
        if (!elements.length) return;
        const first = elements[0];
        const last = elements[elements.length - 1];
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first.focus();
        }
      }
    };
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('keydown', onKeyDown);
      if (previous?.isConnected) previous.focus();
    };
  }, []);

  return <div className={ui.overlay}>
  <div ref={dialogRef} className={`${ui.dialog} max-w-md p-[var(--spacing-24)]`} role="dialog" aria-modal="true" aria-labelledby="member-roles-title">
    <h3 id="member-roles-title" className={ui.cardTitle}>管理 {member.username} 的角色</h3>
    {loading ? <div className={ui.empty}>正在加载角色</div> : <fieldset className="mt-[var(--spacing-16)] space-y-[var(--spacing-8)]">
      <legend className="sr-only">站点角色</legend>
      {roles.map(role => {
        const checked = selectedRoleIds.has(role.id);
        const grantable = isSuperAdmin || role.permissions.every(permission => actorPermissions.includes(permission));
        return <label key={role.id} className="flex items-start gap-[var(--spacing-8)] py-[var(--spacing-6)] text-sm text-ink">
          <input type="checkbox" checked={checked} disabled={!grantable && !checked} onChange={() => onToggle(role.id)} />
          <span><span className="block">{role.name}</span><span className="block text-xs text-ink-tertiary">{role.code}</span></span>
        </label>;
      })}
    </fieldset>}
    <div className="mt-[var(--spacing-20)] flex justify-end gap-[var(--spacing-8)]">
      <button type="button" className={ui.btnSecondary} onClick={onClose}>取消</button>
      <button type="button" className={ui.btnPrimary} disabled={loading || saving} onClick={onSave}>保存</button>
    </div>
  </div>
</div>;
};