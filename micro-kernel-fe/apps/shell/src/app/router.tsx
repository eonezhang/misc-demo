/**
 * React Router v7 Data Mode：唯一 Router 构建入口。
 * Host 固定 /、/plugins/:pluginId/* 与 *；插件页面由 PluginOutlet 渲染内部相对路由。
 */

import type { ReactNode } from 'react';
import { createBrowserRouter, type RouteObject } from 'react-router';
import { PluginOutlet } from './plugin-outlet.js';
import { HomePage, NotFoundPage, ForbiddenPage } from '../pages/shell-pages.js';
import { ShellFrame } from './shell-frame.js';
import type { MicroKernel, KernelSessionProvider } from '@micro-kernel-fe/kernel';
import { Outlet } from 'react-router';
import type { Store } from '@reduxjs/toolkit';
import { Provider } from 'react-redux';
import { I18nextProvider } from 'react-i18next';
import i18next from 'i18next';

export interface ShellRouterOptions {
  kernel: MicroKernel;
  store: Store;
  session: KernelSessionProvider;
}

export function createShellRouter(options: ShellRouterOptions): ReturnType<typeof createBrowserRouter> {
  const { kernel, store, session } = options;

  function ShellRoot(): ReactNode {
    return (
      <Provider store={store}>
        <I18nextProvider i18n={i18next}>
          <ShellFrame kernel={kernel} session={session}>
            <Outlet />
          </ShellFrame>
        </I18nextProvider>
      </Provider>
    );
  }

  function hasPermission(permission: string): boolean {
    return session.get().permissions.includes(permission);
  }

  const routes: RouteObject[] = [
    {
      path: '/',
      Component: ShellRoot,
      children: [
        { index: true, Component: HomePage },
        {
          path: 'plugins/:pluginId/*',
          element: <PluginOutlet kernel={kernel} hasPermission={hasPermission} />,
        },
        { path: 'forbidden', Component: ForbiddenPage },
        { path: '*', Component: NotFoundPage },
      ],
    },
  ];
  return createBrowserRouter(routes);
}

/** 深链安全辅助：从 pathname 提取插件 ID。 */
export function pluginIdFromPath(pathname: string): string | null {
  const match = /^\/plugins\/([a-z0-9-]+)\//.exec(pathname) ?? /^\/plugins\/([a-z0-9-]+)$/.exec(pathname);
  return match?.[1] ?? null;
}
