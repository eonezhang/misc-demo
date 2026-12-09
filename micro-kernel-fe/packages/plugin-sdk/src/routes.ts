/**
 * 插件路由贡献辅助：类型安全的组件注册。
 * 动态拆包由插件内部完成：component 传 React.lazy(() => import('./pages/x')) 的结果。
 */

import type { ComponentType } from 'react';
import type { PluginRouteContribution } from '@micro-kernel-fe/contracts';

export interface PluginRouteOptions {
  id: string;
  path: string;
  /** 组件（lazy 组件或直接组件）。 */
  component: ComponentType;
  permission?: string;
}

/** 定义插件路由（组件由 Remote 拆包为动态 chunk，用 React.lazy 包装后传入）。 */
export function definePluginRoute(options: PluginRouteOptions): PluginRouteContribution {
  return {
    id: options.id,
    path: options.path,
    component: options.component,
    permission: options.permission,
  };
}
