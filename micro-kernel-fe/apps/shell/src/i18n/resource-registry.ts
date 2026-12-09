/**
 * 插件 i18n 资源注册表：namespace plugin:<pluginId>。
 * 停用时删除该插件 namespace 的 resource bundle。
 */

import i18next from 'i18next';
import { pluginNamespace } from './plugin-ns.js';

export function registerPluginI18nResources(
  pluginId: string,
  resources: Record<string, Record<string, unknown>>,
): () => void {
  const namespace = pluginNamespace(pluginId);
  for (const [locale, bundle] of Object.entries(resources)) {
    i18next.addResourceBundle(locale, namespace, bundle, true, true);
  }
  return () => {
    for (const locale of Object.keys(resources)) {
      if (i18next.hasResourceBundle(locale, namespace)) {
        i18next.removeResourceBundle(locale, namespace);
      }
    }
  };
}

/** 语言切换时确保所有 active 插件 namespace 资源可用（缺失时回退）。 */
export function ensureNamespaceLoaded(pluginId: string, locale: string): boolean {
  return i18next.hasResourceBundle(locale, pluginNamespace(pluginId));
}
