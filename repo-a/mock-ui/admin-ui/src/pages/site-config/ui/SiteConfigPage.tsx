import React, { useCallback, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useSession } from '../../../entities/session';
import { errorMessage } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import {
  useGetSiteConfigChangesQuery,
  useGetSiteConfigQuery,
  useUpdateSiteConfigMutation,
} from '../api/siteConfigApi';
import { parseConfigValue } from '../model/parseConfigValue';
import type { SiteConfigChange, SiteConfigMap } from '../model/types';
import { useSiteConfigForm } from '../model/useSiteConfigForm';
import { SiteConfigView } from './SiteConfigView';

const EMPTY_CONFIGS: SiteConfigMap = {};
const EMPTY_CHANGES: SiteConfigChange[] = [];

export const SiteConfigPage: React.FC = () => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();
  const [historyOpen, setHistoryOpen] = useState(false);
  const [savingKey, setSavingKey] = useState<string | null>(null);

  const { currentData: configs, isFetching, error } = useGetSiteConfigQuery(currentSite);
  // 每次打开抽屉都重新拉取留痕
  const { currentData: changes = EMPTY_CHANGES } = useGetSiteConfigChangesQuery(
    historyOpen ? currentSite : skipToken,
    { refetchOnMountOrArgChange: true }
  );
  const [updateSiteConfig] = useUpdateSiteConfigMutation();
  const { formValues, setFieldValue } = useSiteConfigForm(currentSite, configs);
  useErrorToast(error, '加载站点配置失败', addToast);

  const handleSaveKey = useCallback(
    async (key: string) => {
      const parsed = parseConfigValue(key, formValues[key] ?? '');
      if (!parsed.ok) {
        addToast('warning', parsed.warning);
        return;
      }

      setSavingKey(key);
      try {
        await updateSiteConfig({ siteCode: currentSite, key, value: parsed.value }).unwrap();
        addToast('success', `配置项 [${key}] 已成功更新并留痕！`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '更新配置失败'));
      } finally {
        setSavingKey(null);
      }
    },
    [formValues, currentSite, updateSiteConfig, addToast]
  );

  const handleOpenHistory = useCallback(() => setHistoryOpen(true), []);
  const handleCloseHistory = useCallback(() => setHistoryOpen(false), []);

  return (
    <SiteConfigView
      configs={configs ?? EMPTY_CONFIGS}
      formValues={formValues}
      loading={isFetching && !configs}
      canManage={hasPermission('siteConfig:manage')}
      savingKey={savingKey}
      historyOpen={historyOpen}
      changes={changes}
      toasts={toasts}
      onDismissToast={dismissToast}
      onFieldChange={setFieldValue}
      onSaveKey={handleSaveKey}
      onOpenHistory={handleOpenHistory}
      onCloseHistory={handleCloseHistory}
    />
  );
};
