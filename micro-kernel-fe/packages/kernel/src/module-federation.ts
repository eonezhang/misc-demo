/**
 * Module Federation 适配器：kernel 的 ModuleLoader 端口实现。
 * 唯一知道 Federation 细节的位置：createInstance、registerRemotes、loadRemote。
 */

import {
  PluginError,
  KERNEL_API_VERSION,
  isPluginDefinition,
  type ModuleLoader,
  type PluginDefinition,
  type PluginDescriptor,
} from '@micro-kernel-fe/contracts';

/** 由宿主注入的共享模块实例（react、react-dom、store 相关等）。 */
export type SharedModules = Record<string, unknown>;

export interface FederationHostOptions {
  /** host 名称（用于 MF 实例命名）。 */
  hostName: string;
  /** 部署配置的可信 origin（与 manifest 校验共享）。 */
  trustedOrigins: readonly string[];
  currentOrigin: string;
}

/** 注册的 remote 描述：entry 指向 mf-manifest.json。 */
export interface RemoteEntryInfo {
  name: string;
  entry: string;
  /** entry 类型：manifest（默认）或直接 remoteEntry script。 */
  type?: 'manifest' | 'entry';
}

/**
 * 基于 @module-federation/enhanced/runtime 的加载器。
 * remote name = `mkfe-<pluginId>-<version>`（版本升级使用新 remote name）。
 * runtime 实例由 Shell 组合根创建并注入（见 apps/shell/src/federation/runtime.ts）。
 */
export function createFederationModuleLoader(
  runtime: FederationRuntime,
  _options: FederationHostOptions,
): ModuleLoader {
  return {
    async load(
      descriptor: PluginDescriptor,
      loadOptions?: { signal?: AbortSignal },
    ): Promise<PluginDefinition> {
      const remote: RemoteEntryInfo = {
        name: remoteNameOf(descriptor),
        entry: descriptor.entry,
        type: descriptor.entry.endsWith('mf-manifest.json') ? 'manifest' : 'entry',
      };
      // force:false：同 remote 重复注册为幂等 no-op；
      // 禁止运行时覆盖正在使用的 remote（升级必须使用新 remote name）。
      runtime.registerRemotes([remote], { force: false });
      const moduleKey = `${remote.name}/plugin`;
      try {
        const loaded = await runtime.loadRemote(moduleKey, {
          signal: loadOptions?.signal,
        });
        const definition = (loaded as { default?: unknown }).default ?? loaded;
        if (!isPluginDefinition(definition)) {
          throw new PluginError({
            pluginId: descriptor.id,
            phase: 'loading',
            code: 'MODULE_INVALID',
            message: 'remote module default export is not a PluginDefinition',
          });
        }
        return definition;
      } catch (error) {
        if (error instanceof PluginError) throw error;
        const message = error instanceof Error ? error.message : String(error);
        throw new PluginError({
          pluginId: descriptor.id,
          phase: 'loading',
          code: 'NETWORK',
          message: `loadRemote "${moduleKey}" failed: ${message}`,
          cause: error,
        });
      }
    },
  };
}

/** remote 名称规则：mkfe-<pluginId>-<version>（去除不可用字符）。 */
export function remoteNameOf(descriptor: PluginDescriptor): string {
  return `mkfe-${descriptor.id}-${descriptor.version.replace(/[^0-9A-Za-z.-]/g, '-')}`;
}

/** 运行时接口最小化声明（避免 kernel 直接依赖 MF runtime 类型）。 */
export interface FederationRuntime {
  registerRemotes(remotes: RemoteEntryInfo[], options?: { force?: boolean }): void;
  loadRemote(
    moduleKey: string,
    options?: { signal?: AbortSignal },
  ): Promise<unknown>;
}

export { KERNEL_API_VERSION };
