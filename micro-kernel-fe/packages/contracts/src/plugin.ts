import type { PluginDescriptor } from './discovery.js';
import type { ContributionBatch } from './contributions.js';

/**
 * 插件模块契约。
 *
 * 所有 Remote 唯一暴露 `./plugin`，默认导出 PluginDefinition。
 * Shell 在执行 activate 前校验模块身份与清单一致。
 */
export interface PluginDefinition {
  /** 必须与清单中的 id 一致。 */
  id: string;
  /** 必须与清单中的 version 一致。 */
  version: string;
  /** 必须与清单中的 kernelApi 兼容宿主。 */
  kernelApi: string;
  /** 激活插件：注册贡献并返回清理函数。 */
  activate(context: PluginContext): MaybeAsync<PluginCleanup | void>;
}

export type MaybeAsync<T> = T | Promise<T>;

export type PluginCleanup = () => MaybeAsync<void>;

/**
 * 插件上下文：唯一向插件暴露的运行时接口。
 * 不得包含 Router、Store、i18next 实例、MF 实例或 service locator。
 */
export interface PluginContext {
  readonly pluginId: string;
  readonly kernelApi: string;
  /** 停用/卸载时中止所有未完成操作。 */
  readonly signal: AbortSignal;
  /** 受限的会话服务（只读快照）。 */
  readonly session: PluginSessionView;
  /** 受限的日志服务。 */
  readonly logger: PluginLogger;
  /** 贡献面。 */
  readonly routes: RouteContributionApi;
  readonly navigation: NavigationContributionApi;
  readonly state: StateContributionApi;
  readonly api: ApiContributionApi;
  readonly i18n: I18nContributionApi;
}

export interface PluginSessionView {
  readonly userId: string | null;
  readonly displayName: string | null;
  readonly permissions: readonly string[];
  hasPermission(permission: string): boolean;
}

export interface PluginLogger {
  debug(message: string, meta?: Record<string, unknown>): void;
  info(message: string, meta?: Record<string, unknown>): void;
  warn(message: string, meta?: Record<string, unknown>): void;
  error(message: string, meta?: Record<string, unknown>): void;
}

/* ---------- 贡献 API（由各扩展面定义） ---------- */

export interface RouteContributionApi {
  /** 注册一个路由。path 必须为相对路径且位于插件命名空间内。 */
  register(route: PluginRouteContribution): void;
}

export interface NavigationContributionApi {
  register(item: PluginNavigationContribution): void;
}

export interface StateContributionApi {
  /** 注册一个 Redux slice 到 plugins.<pluginId>.<sliceName>。 */
  register(slice: PluginStateContribution): void;
}

export interface ApiContributionApi {
  /** 注册一组 RTK Query endpoints（仅可访问 /api/plugins/<pluginId>/**）。 */
  register(endpoints: PluginApiContribution): void;
}

export interface I18nContributionApi {
  /** 注册插件命名空间翻译资源。 */
  register(resources: PluginI18nContribution): void;
}

import type {
  PluginApiContribution,
  PluginI18nContribution,
  PluginNavigationContribution,
  PluginRouteContribution,
  PluginStateContribution,
} from './contributions.js';

/** 激活结果：内核用于校验后原子发布。 */
export interface ActivationResult {
  contributions: ContributionBatch;
  cleanup: PluginCleanup | null;
}

/** 模块加载器端口：kernel 通过它获得 PluginDefinition。 */
export interface ModuleLoader {
  load(descriptor: PluginDescriptor, options?: { signal?: AbortSignal }): Promise<PluginDefinition>;
}

/** 校验加载到的模块是否与清单一致。 */
export function isPluginDefinition(value: unknown): value is PluginDefinition {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Partial<PluginDefinition>;
  return (
    typeof candidate.id === 'string' &&
    typeof candidate.version === 'string' &&
    typeof candidate.kernelApi === 'string' &&
    typeof candidate.activate === 'function'
  );
}
