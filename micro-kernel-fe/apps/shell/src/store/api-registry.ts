/**
 * 插件 API 注入注册表：将插件 endpoint 注入唯一 baseApi。
 * 全局 endpoint 名：mk<PascalPluginId>_<localName>；tag：plugin:<pluginId>:<tag>。
 * RTK Query endpoint 定义不承诺物理反注入；停用时清理缓存与访问。
 * 注入后经 plugin-sdk 的 endpoint hooks 注册表暴露给插件组件（singleton shared）。
 */

import { baseApi } from './base-api.js';
import {
  globalEndpointName,
  globalTag,
  pluginApiBasePath,
  registerEndpointHooks,
  unregisterEndpointHooks,
  type PluginApiBundle,
  type PluginEndpointDefinition,
} from '@micro-kernel-fe/plugin-sdk';
import type { PluginApiContribution } from '@micro-kernel-fe/contracts';

/** 已注入的 endpoint 全局名（用于冲突检查与缓存清理）。 */
const injected = new Map<string, { pluginId: string; tags: string[] }>();

export function registerPluginApi(
  pluginId: string,
  contributions: readonly PluginApiContribution[],
): () => void {
  const injectedNames: string[] = [];

  for (const contribution of contributions) {
    const bundle = contribution.factory as PluginApiBundle | null;
    if (!bundle || !Array.isArray(bundle.endpoints)) {
      throw new Error(`plugin ${pluginId} api contribution "${contribution.id}" has invalid factory`);
    }
    for (const endpoint of bundle.endpoints) {
      injectEndpoint(pluginId, endpoint, injectedNames);
    }
  }

  return () => {
    // 撤销访问：按插件命名空间清理缓存（不 reset 整个 api）
    cleanupPluginCache(pluginId);
    for (const name of injectedNames) {
      unregisterEndpointHooks(name);
    }
  };
}

function injectEndpoint(
  pluginId: string,
  endpoint: PluginEndpointDefinition,
  injectedNames: string[],
): void {
  const name = globalEndpointName(pluginId, endpoint.name);
  const tag = endpoint.providesTag ? globalTag(pluginId, endpoint.providesTag) : undefined;
  const basePath = pluginApiBasePath(pluginId);
  const queryPath = endpoint.path;

  // 已注入（停用后重新激活场景）：复用已存在的 endpoint 定义，仅重新注册 hooks
  if (injected.has(name)) {
    const existingApi = (baseApi.endpoints as Record<string, { useQuery: (arg?: unknown) => { data?: unknown; isLoading: boolean; error?: unknown }; initiate: (arg?: unknown) => unknown }>)[name];
    if (existingApi) {
      registerEndpointHooks(name, {
        useQuery: (arg?: unknown) => existingApi.useQuery(arg),
        initiate: (arg?: unknown) => existingApi.initiate(arg),
      });
      injectedNames.push(name);
      return;
    }
    // 元数据残留但 endpoint 不存在：清理后重新注入
    injected.delete(name);
  }

  const query = baseApi.injectEndpoints({
    overrideExisting: 'throw',
    endpoints: (build) => ({
      [name]: build.query({
        query: (arg: unknown) => {
          const path = typeof queryPath === 'function' ? queryPath(arg) : queryPath;
          return { url: `${basePath}/${path}` };
        },
        providesTags: tag ? [tag as never] : undefined,
        keepUnusedDataFor: Math.min(endpoint.keepUnusedDataFor ?? 60, 300),
      }),
    }),
  });

  // 注册 hooks 到 SDK 注册表：插件组件按全局名访问
  const endpointApi = query.endpoints[name]!;
  registerEndpointHooks(name, {
    useQuery: (arg?: unknown) => endpointApi.useQuery(arg as never),
    initiate: (arg?: unknown) => endpointApi.initiate(arg as never),
  });

  injected.set(name, { pluginId, tags: tag ? [tag] : [] });
  injectedNames.push(name);
}

/** 按插件清理 RTK Query 缓存（不影响其他插件）。
 *  只清理缓存数据，不删除 `injected` 元数据——endpoint 定义不可逆，
 *  元数据保留使重新激活时走复用路径（injectEndpoint 检测 injected.has(name)）。 */
function cleanupPluginCache(pluginId: string): void {
  // 收集该插件所有已注入 endpoint 的 tags，用于缓存清理
  const tags: string[] = [];
  for (const [name, meta] of injected) {
    if (meta.pluginId === pluginId) {
      tags.push(...meta.tags);
    }
  }
  if (tags.length > 0) {
    // 用插件命名空间 tag 清理缓存（tag 格式：plugin:<pluginId>:<tag>）
    baseApi.util.invalidateTags(tags.map((t) => ({ type: 'Plugin' as const, id: t })));
  }
}

/** 登出/身份变化时全局重置（Shell 主动调用，非插件 API）。 */
export function resetShellApiState(): void {
  void baseApi.util.resetApiState();
}
