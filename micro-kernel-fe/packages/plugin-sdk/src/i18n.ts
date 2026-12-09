/**
 * 插件 i18n/l10n 辅助。Shell 独占 i18next 实例；插件通过命名空间 key 翻译，
 * 格式化使用原生 Intl（语言与格式化 locale 分开建模）。
 */

import { useTranslation as useReactI18nextTranslation } from 'react-i18next';

/** 插件命名空间。 */
export function pluginNamespace(pluginId: string): string {
  return `plugin:${pluginId}`;
}

/** 插件内使用翻译 hook（自动绑定命名空间）。 */
export function usePluginTranslation(pluginId: string) {
  // 翻译资源在激活前已加载；不使用 Suspense 悬浮等待
  return useReactI18nextTranslation([pluginNamespace(pluginId)] as never, {
    useSuspense: false,
  });
}

/** 使用原生 Intl 格式化日期（语言与区域可分开）。 */
export function formatPluginDate(
  value: Date | number,
  locale: string,
  options?: Intl.DateTimeFormatOptions,
): string {
  return new Intl.DateTimeFormat(locale, options).format(value);
}

/** 使用原生 Intl 格式化数字。 */
export function formatPluginNumber(
  value: number,
  locale: string,
  options?: Intl.NumberFormatOptions,
): string {
  return new Intl.NumberFormat(locale, options).format(value);
}
