/**
 * Shell i18n：独占 i18next 实例、语言检测、fallback、语言切换。
 * 插件 namespace：plugin:<pluginId>。
 */

import i18next from 'i18next';
import { initReactI18next } from 'react-i18next';

export const SUPPORTED_LOCALES = ['en', 'zh-CN'] as const;
export const FALLBACK_LOCALE = 'en';

const shellResources: Record<string, { translation: Record<string, string> }> = {
  en: {
    translation: {
      'shell.home': 'Home',
      'shell.notFound': 'Not Found',
      'shell.forbidden': 'Forbidden',
      'shell.initializing': 'Initializing plugins…',
      'shell.pluginError': 'Plugin failed to load',
      'shell.retry': 'Retry',
      'shell.pluginUnavailable': 'This plugin is no longer available.',
      'shell.brand': 'Micro Kernel',
      'shell.language': 'Language',
    },
  },
  'zh-CN': {
    translation: {
      'shell.home': '首页',
      'shell.notFound': '未找到',
      'shell.forbidden': '无权限',
      'shell.initializing': '正在初始化插件…',
      'shell.pluginError': '插件加载失败',
      'shell.retry': '重试',
      'shell.pluginUnavailable': '该插件已不可用。',
      'shell.brand': '微内核',
      'shell.language': '语言',
    },
  },
};

export async function initShellI18n(locale: string): Promise<typeof i18next> {
  if (!i18next.isInitialized) {
    await i18next.use(initReactI18next).init({
      lng: locale,
      fallbackLng: FALLBACK_LOCALE,
      supportedLngs: ['en', 'zh-CN'],
      resources: shellResources,
      interpolation: { escapeValue: false },
      react: { useSuspense: false },
      returnEmptyString: false,
    });
  }
  return i18next;
}

export function changeLanguage(locale: string): void {
  if (SUPPORTED_LOCALES.includes(locale as (typeof SUPPORTED_LOCALES)[number])) {
    void i18next.changeLanguage(locale);
  }
}

export function currentLanguage(): string {
  return i18next.language ?? FALLBACK_LOCALE;
}

/** 检测初始语言（仅浏览器）。 */
export function detectLocale(): string {
  if (typeof navigator === 'undefined') return FALLBACK_LOCALE;
  const preferred = navigator.language?.toLowerCase() ?? 'en';
  if (preferred.startsWith('zh')) return 'zh-CN';
  return 'en';
}
