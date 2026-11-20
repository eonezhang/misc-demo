import { useCallback, useState } from 'react';
import type { SiteConfigMap } from './types';

interface FormState {
  siteCode: string | null;
  values: Record<string, string>;
}

function toFormValues(configs: SiteConfigMap): Record<string, string> {
  return Object.fromEntries(
    Object.entries(configs).map(([key, item]) => [key, item.value != null ? String(item.value) : ''])
  );
}

// 仅在站点配置首次到达（或切换站点）时初始化表单，保存后的重新拉取不会覆盖其他未保存输入
export function useSiteConfigForm(siteCode: string, configs: SiteConfigMap | undefined) {
  const [form, setForm] = useState<FormState>({ siteCode: null, values: {} });

  let current = form;
  if (configs && form.siteCode !== siteCode) {
    current = { siteCode, values: toFormValues(configs) };
    setForm(current);
  }

  const setFieldValue = useCallback((key: string, value: string) => {
    setForm(prev => ({ ...prev, values: { ...prev.values, [key]: value } }));
  }, []);

  return { formValues: current.values, setFieldValue };
}
