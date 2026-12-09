/**
 * Shell 侧 Module Federation runtime：唯一 createInstance 位置。
 * 动态 registerRemotes（force:false）、loadRemote('<remote>/plugin')。
 * 宿主静态导入关键依赖并将实例注入 runtime shared，确保 Remote 协商到宿主实例。
 */

import { createInstance } from '@module-federation/enhanced/runtime';
import type { FederationRuntime } from '@micro-kernel-fe/kernel/module-federation';
import { SHARED_DEPENDENCIES } from '@micro-kernel-fe/plugin-sdk/federation';
import * as pluginSdk from '@micro-kernel-fe/plugin-sdk';
import * as ui from '@micro-kernel-fe/ui';
import * as contracts from '@micro-kernel-fe/contracts';
import { SHARED_MODULE_INSTANCES, SHARED_MODULE_VERSIONS } from './shared-modules.js';

export function createShellFederationRuntime(hostName = 'mkfe-shell'): FederationRuntime {
  const instance = createInstance({
    name: hostName,
    remotes: [],
    shared: buildHostShared(),
  });
  return {
    registerRemotes: (remotes, options) => {
      instance.registerRemotes(remotes as never, options as never);
    },
    loadRemote: async (moduleKey, loadOptions) => {
      // 使用超时 race 实现加载超时（MF loadRemote 不直接支持 AbortSignal）
      // TODO: MF 后续版本若支持 AbortSignal，应替换为原生取消（当前超时后底层请求仍继续）
      const timeoutMs = (loadOptions as { timeoutMs?: number } | undefined)?.timeoutMs ?? 10_000;
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), timeoutMs);
      try {
        const result = await Promise.race([
          instance.loadRemote(moduleKey),
          new Promise<never>((_, reject) => {
            controller.signal.addEventListener('abort', () => {
              reject(new Error(`loadRemote timeout: ${moduleKey} (${timeoutMs}ms)`));
            });
          }),
        ]);
        return result as unknown;
      } finally {
        clearTimeout(timer);
      }
    },
  };
}

/** 宿主侧 workspace 包实例（与 SSOT 对齐，供 remote singleton 协商）。
 *  注意：MF runtime 的 `lib` 字段是 factory 语义（`() => moduleExports`），
 *  不是模块 exports 本身（ consumes 安装时会以 `lib()` 调用）。 */
const HOST_WORKSPACE_LIBS: Record<string, { lib: () => unknown; version: string }> = {
  '@micro-kernel-fe/contracts': { lib: () => contracts, version: '0.1.0' },
  '@micro-kernel-fe/plugin-sdk': { lib: () => pluginSdk, version: '0.1.0' },
  '@micro-kernel-fe/ui': { lib: () => ui, version: '0.1.0' },
};

function buildHostShared(): Record<
  string,
  { version: string; scope: string; lib: () => unknown; shareConfig: { singleton: boolean; requiredVersion: string } }
> {
  const shared: Record<
    string,
    { version: string; scope: string; lib: () => unknown; shareConfig: { singleton: boolean; requiredVersion: string } }
  > = {};
  // 外部依赖：静态导入的宿主实例（react/react-dom/redux/i18n 等 singleton）
  for (const [name, version] of Object.entries(SHARED_MODULE_VERSIONS)) {
    shared[name] = {
      version,
      scope: 'default',
      lib: () => SHARED_MODULE_INSTANCES[name],
      shareConfig: {
        singleton: true,
        requiredVersion: SHARED_DEPENDENCIES[name]?.requiredVersion ?? '*',
      },
    };
  }
  // workspace 内部包：契约层/SDK/UI 同样必须 singleton（kernel 依赖其引用稳定性）
  for (const [name, entry] of Object.entries(HOST_WORKSPACE_LIBS)) {
    shared[name] = {
      version: entry.version,
      scope: 'default',
      lib: entry.lib,
      shareConfig: {
        singleton: true,
        requiredVersion: '*',
      },
    };
  }
  return shared;
}
