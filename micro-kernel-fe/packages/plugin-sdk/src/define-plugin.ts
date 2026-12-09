/**
 * definePlugin：类型安全的插件定义辅助。
 * 插件开发者只使用本包与 contracts；不得 import Shell/kernel 内部实现。
 */

import type {
  PluginCleanup,
  PluginContext,
  PluginDefinition,
} from '@micro-kernel-fe/contracts';

export interface PluginAuthoringOptions {
  id: string;
  version: string;
  /** kernelApi 兼容范围，如 '^1.0.0'。 */
  kernelApi: string;
  activate(context: PluginContext): MaybeAsync<PluginCleanup | void>;
}

export type MaybeAsync<T> = T | Promise<T>;

/** 无魔法、保留泛型的插件定义函数。 */
export function definePlugin(options: PluginAuthoringOptions): PluginDefinition {
  const { id, version, kernelApi, activate } = options;
  return {
    id,
    version,
    kernelApi,
    activate: async (context: PluginContext) => activate(context),
  };
}
