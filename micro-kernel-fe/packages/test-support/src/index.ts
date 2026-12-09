/**
 * 测试支持：fake ModuleLoader、descriptor factories、publisher 记录器。
 * 仅测试使用；不进入生产 bundle。
 */

import type {
  ModuleLoader,
  PluginDefinition,
  PluginDescriptor,
  ResolvedRoute,
  ResolvedNavigationItem,
} from '@micro-kernel-fe/contracts';

// 本地结构类型：与 kernel 的 ContributionPublisher/Disposer 结构兼容。
// （避免 test-support → kernel 包依赖循环：kernel 测试依赖 test-support。）
type Disposer = () => void;
interface ContributionBatchLocal {
  state: unknown[];
  api: unknown[];
  i18n: { resources: Record<string, Record<string, unknown>> } | null;
}
interface ContributionPublisher {
  publishRoutes(pluginId: string, routes: readonly ResolvedRoute[]): Disposer | void;
  publishNavigation(pluginId: string, navigation: readonly ResolvedNavigationItem[]): Disposer | void;
  publishState(pluginId: string, batch: ContributionBatchLocal, onStateActivated: () => void): Disposer | void;
  publishApi(pluginId: string, batch: ContributionBatchLocal, onApiActivated: () => void): Disposer | void;
  publishI18n(
    pluginId: string,
    resources: Record<string, Record<string, unknown>>,
    onI18nActivated: () => void,
  ): Disposer | void;
}

/** 构造 descriptor 的便捷工厂。 */
export function descriptor(overrides: Partial<PluginDescriptor> & { id: string }): PluginDescriptor {
  return {
    id: overrides.id,
    version: overrides.version ?? '1.0.0',
    kernelApi: overrides.kernelApi ?? '^1.0.0',
    entry: overrides.entry ?? 'http://trusted.local:3001/mf-manifest.json',
    dependencies: overrides.dependencies,
    requiredPermissions: overrides.requiredPermissions,
    enabled: overrides.enabled,
  };
}

/** 构造 PluginDefinition 的便捷工厂。 */
export function pluginDefinition(
  overrides: Partial<PluginDefinition> & { id: string },
): PluginDefinition {
  return {
    id: overrides.id,
    version: overrides.version ?? '1.0.0',
    kernelApi: overrides.kernelApi ?? '^1.0.0',
    activate:
      overrides.activate ??
      (async () => {
        /* noop */
      }),
  };
}

export interface FakeLoaderOptions {
  /** id → definition 映射。 */
  definitions?: Map<string, PluginDefinition>;
  /** 加载延迟（毫秒）。 */
  delayMs?: number;
  /** 模拟失败（按 id）。 */
  failFor?: Set<string>;
}

/** 可编排的 fake loader。 */
export function createFakeLoader(options: FakeLoaderOptions = {}): ModuleLoader & {
  calls: string[];
} {
  const definitions = options.definitions ?? new Map<string, PluginDefinition>();
  const calls: string[] = [];
  return {
    calls,
    async load(desc, loadOptions) {
      calls.push(desc.id);
      if (options.delayMs) {
        await new Promise((resolve) => setTimeout(resolve, options.delayMs));
      }
      if (loadOptions?.signal?.aborted) {
        throw new Error(`load aborted: ${desc.id}`);
      }
      if (options.failFor?.has(desc.id)) {
        throw new Error(`network error loading ${desc.id}`);
      }
      const definition = definitions.get(desc.id);
      if (!definition) {
        throw new Error(`no fake definition for ${desc.id}`);
      }
      return definition;
    },
  };
}

/** 记录所有 publish 调用的 publisher（校验事务行为）。 */
export interface RecordedPublishes {
  routes: Array<{ pluginId: string; count: number }>;
  navigation: Array<{ pluginId: string; count: number }>;
  state: Array<{ pluginId: string }>;
  api: Array<{ pluginId: string }>;
  i18n: Array<{ pluginId: string }>;
  disposersRun: string[];
}

export function createRecordingPublisher(): ContributionPublisher & {
  publishes: RecordedPublishes;
} {
  const publishes: RecordedPublishes = {
    routes: [],
    navigation: [],
    state: [],
    api: [],
    i18n: [],
    disposersRun: [],
  };
  const disposer = (label: string): Disposer => {
    return () => {
      publishes.disposersRun.push(label);
    };
  };
  return {
    publishes,
    publishRoutes(pluginId, routes) {
      publishes.routes.push({ pluginId, count: routes.length });
      return disposer(`routes:${pluginId}`);
    },
    publishNavigation(pluginId, navigation) {
      publishes.navigation.push({ pluginId, count: navigation.length });
      return disposer(`navigation:${pluginId}`);
    },
    publishState(pluginId, _batch, _onStateActivated) {
      publishes.state.push({ pluginId });
      return disposer(`state:${pluginId}`);
    },
    publishApi(pluginId, _batch, _onApiActivated) {
      publishes.api.push({ pluginId });
      return disposer(`api:${pluginId}`);
    },
    publishI18n(pluginId, _resources, _onI18nActivated) {
      publishes.i18n.push({ pluginId });
      return disposer(`i18n:${pluginId}`);
    },
  };
}
