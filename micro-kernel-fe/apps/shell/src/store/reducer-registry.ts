/**
 * 动态插件 reducer 注册（apps/shell 内部实现，衔接 kernel publisher）。
 * 挂载位置：plugins.<pluginId>.<sliceName>。
 * 通过 ShellStore 实例上的 reducerRegistry 访问（避免全局单例冲突）。
 */

import type { Reducer } from '@reduxjs/toolkit';
import type { ShellStore } from '../app/store.js';
import type { PluginStateContribution } from '@micro-kernel-fe/contracts';

/** 从 store 实例获取独立的 ReducerRegistry。 */
function getRegistry(store: ShellStore) {
  return (store as ShellStore & { reducerRegistry: import('../app/store.js').ReducerRegistry }).reducerRegistry;
}

export function registerPluginState(
  store: ShellStore,
  pluginId: string,
  contributions: readonly PluginStateContribution[],
): () => void {
  const registry = getRegistry(store);
  const disposers: Array<() => void> = contributions.map((contribution) => {
    const slice = contribution.slice as { reducer?: Reducer } | null;
    if (!slice || typeof slice.reducer !== 'function') {
      throw new Error(`slice "${contribution.sliceName}" has no reducer`);
    }
    return registry.registerPluginReducer(pluginId, contribution.sliceName, slice.reducer);
  });
  return () => {
    for (const dispose of disposers) {
      try {
        dispose();
      } catch {
        // 卸载失败不阻断其他清理
      }
    }
  };
}
