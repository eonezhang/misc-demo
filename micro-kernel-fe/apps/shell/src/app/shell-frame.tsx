/**
 * Shell 帧组件：导航由 active 插件贡献派生；语言切换。
 */

import React, { useSyncExternalStore } from 'react';
import { useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { ShellLayout, type NavItem } from '@micro-kernel-fe/ui';
import type { MicroKernel, KernelSessionProvider } from '@micro-kernel-fe/kernel';
import { SUPPORTED_LOCALES, changeLanguage, currentLanguage } from './i18n.js';
import { pluginNamespace } from '../i18n/plugin-ns.js';

export interface ShellFrameProps {
  kernel: MicroKernel;
  session: KernelSessionProvider;
  children: React.ReactNode;
}

export function ShellFrame(props: ShellFrameProps): React.ReactNode {
  const { t } = useTranslation();
  const navigate = useNavigate();
  // 订阅 kernel 快照：菜单/插件状态变化时重渲染
  useSyncExternalStore(
    (listener) => props.kernel.subscribe(listener),
    () => props.kernel.snapshot(),
    () => props.kernel.snapshot(),
  );

  const session = props.session.get();
  const hasPermission = (permission: string) => session.permissions.includes(permission);

  const navItems: NavItem[] = [];
  for (const view of props.kernel.activeViews()) {
    for (const item of view.navigation) {
      if (item.permission && !hasPermission(item.permission)) continue;
      navItems.push({
        id: `${item.pluginId}:${item.routeId}`,
        // 插件导航标签：plugin:<pluginId> namespace 内的 labelKey
        label: t(item.labelKey, { ns: pluginNamespace(item.pluginId) }) as string,
        href: item.url,
        testId: `nav-plugin-${item.pluginId}-${item.routeId}`,
      });
    }
  }
  navItems.push({
    id: 'shell-home',
    label: t('shell.home'),
    href: '/',
  });

  return (
    <ShellLayout
      brand={t('shell.brand')}
      navItems={navItems}
      availableLocales={SUPPORTED_LOCALES.map((code) => ({ code, label: code }))}
      currentLocale={currentLanguage()}
      onLanguageChange={changeLanguage}
      onNavigate={navigate}
    >
      {props.children}
    </ShellLayout>
  );
}
