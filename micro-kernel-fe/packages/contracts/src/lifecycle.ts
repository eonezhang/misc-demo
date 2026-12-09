/**
 * 生命周期状态与快照契约。
 */

import type { PluginDescriptor } from './discovery.js';

export type PluginState =
  | 'registered'
  | 'loading'
  | 'loaded'
  | 'activating'
  | 'active'
  | 'deactivating'
  | 'inactive'
  | 'failed';

/** 激活事务提交后的完整插件视图（供 Shell 渲染）。 */
export interface ActivePluginView {
  readonly descriptor: PluginDescriptor;
  readonly routes: readonly ResolvedRoute[];
  readonly navigation: readonly ResolvedNavigationItem[];
}

export interface ResolvedRoute {
  /** 全局路由 ID：`pluginId:routeId`。 */
  readonly id: string;
  /** 插件 ID。 */
  readonly pluginId: string;
  /** 相对路径（如 "detail/:id"）。 */
  readonly path: string;
  /** 完整 URL：`/plugins/<pluginId>/<path>`。 */
  readonly url: string;
  readonly component: unknown;
  readonly permission?: string;
}

export interface ResolvedNavigationItem {
  readonly pluginId: string;
  readonly routeId: string;
  readonly url: string;
  readonly labelKey: string;
  readonly order: number;
  readonly permission?: string;
}

export interface PluginSnapshotEntry {
  readonly id: string;
  readonly state: PluginState;
  readonly version: string;
  readonly error?: {
    readonly code: string;
    readonly phase: string;
    readonly message: string;
    readonly diagnostic: string;
    readonly retryable: boolean;
  };
}

export interface KernelSnapshot {
  readonly revision: string | null;
  readonly entries: readonly PluginSnapshotEntry[];
}
