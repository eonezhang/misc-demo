/**
 * Shell 贡献发布器：实现 kernel 的 ContributionPublisher。
 * 将五类贡献接入 Router 路由表、Redux reducer 注册表、baseApi、i18n。
 */

import type { ContributionPublisher } from '@micro-kernel-fe/kernel';
import type { ResolvedNavigationItem, ResolvedRoute } from '@micro-kernel-fe/contracts';
import type { ShellStore } from './store.js';
import { registerPluginState } from '../store/reducer-registry.js';
import { registerPluginApi } from '../store/api-registry.js';
import { registerPluginI18nResources } from '../i18n/resource-registry.js';

/** 已发布路由（Shell 路由表数据源；由 router 模块读取）。 */
export interface PublishedRoutesState {
  routes: Map<string, ResolvedRoute[]>;
  navigation: Map<string, ResolvedNavigationItem[]>;
}

export function createPublishedRoutesState(): PublishedRoutesState {
  return { routes: new Map(), navigation: new Map() };
}

/** Shell Publisher：所有 publish 返回 disposer 供 kernel 事务回滚/停用。 */
export function createShellPublisher(state: PublishedRoutesState, store: ShellStore): ContributionPublisher {
  return {
    publishRoutes(pluginId, routes) {
      state.routes.set(pluginId, [...routes]);
      return () => {
        state.routes.delete(pluginId);
      };
    },
    publishNavigation(pluginId, navigation) {
      state.navigation.set(pluginId, [...navigation]);
      return () => {
        state.navigation.delete(pluginId);
      };
    },
    publishState(pluginId, batch) {
      return registerPluginState(store, pluginId, batch.state);
    },
    publishApi(pluginId, batch) {
      return registerPluginApi(pluginId, batch.api);
    },
    publishI18n(pluginId, resources) {
      return registerPluginI18nResources(pluginId, resources);
    },
  };
}
