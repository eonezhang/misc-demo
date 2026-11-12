import React, { useCallback } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useSession } from '../../../entities/session';
import { errorMessage } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { useCreateSiteMutation, useGetSitesQuery, useToggleSiteMutation } from '../api/platformSiteApi';
import type { CreateSiteInput, PlatformSite } from '../model/types';
import { PlatformSitesView } from './PlatformSitesView';

const EMPTY_SITES: PlatformSite[] = [];

export const PlatformSitesPage: React.FC = () => {
  const { isSuperAdmin } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const { data: sites = EMPTY_SITES, isFetching, error } = useGetSitesQuery(isSuperAdmin ? undefined : skipToken);
  const [createSite] = useCreateSiteMutation();
  const [toggleSite] = useToggleSiteMutation();
  useErrorToast(error, '加载站点失败', addToast);

  const handleCreateSite = useCallback(
    async ({ code, name }: CreateSiteInput) => {
      try {
        await createSite({ code: code.trim(), name: name.trim() }).unwrap();
        addToast('success', `新站点 [${code}] 创建成功！`);
        return true;
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '创建站点失败'));
        return false;
      }
    },
    [createSite, addToast]
  );

  const handleToggleSite = useCallback(
    async (site: PlatformSite) => {
      const nextState = !site.enabled;
      const actionDesc = nextState ? '启用' : '停用';
      if (!window.confirm(`确定要${actionDesc}站点 [${site.code}] 吗？停用后该站点全部公开前台接口将整体下线，数据保留。`)) return;

      try {
        await toggleSite({ siteCode: site.code, enabled: nextState }).unwrap();
        addToast('success', `站点 [${site.code}] 已${actionDesc}`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '操作失败'));
      }
    },
    [toggleSite, addToast]
  );

  return (
    <PlatformSitesView
      sites={sites}
      loading={isFetching && sites === EMPTY_SITES}
      isSuperAdmin={isSuperAdmin}
      toasts={toasts}
      onDismissToast={dismissToast}
      onCreateSite={handleCreateSite}
      onToggleSite={handleToggleSite}
    />
  );
};
