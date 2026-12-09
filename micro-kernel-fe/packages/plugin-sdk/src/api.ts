/**
 * 插件 API 贡献辅助：endpoint 只能访问 /api/plugins/<pluginId>/**。
 * 宿主将本地 endpoint 名映射为 mk<PascalPluginId>_<localName>；
 * tag 使用 plugin:<pluginId>:<tag>。SDK 隐藏全局命名细节。
 */

export interface PluginEndpointDefinition<Arg = unknown, Result = unknown> {
  /** 插件内 endpoint 本地名。 */
  name: string;
  /** 相对 /api/plugins/<pluginId>/ 的查询路径。 */
  path: string | ((arg: Arg) => string);
  /** 可选：缓存 tag（自动加插件前缀）。 */
  providesTag?: string;
  /** 可选：keepUnusedDataFor（秒）。插件默认受限于较短 TTL。 */
  keepUnusedDataFor?: number;
}

export interface PluginApiBundle<Arg = unknown, Result = unknown> {
  id: string;
  endpoints: PluginEndpointDefinition<Arg, Result>[];
}

/** 宿主侧使用的全局 endpoint 名（确定性映射）。 */
export function globalEndpointName(pluginId: string, localName: string): string {
  const pascal = pluginId
    .split('-')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join('');
  const safeLocal = localName.replace(/[^A-Za-z0-9_]/g, '_');
  return `mk${pascal}_${safeLocal}`;
}

/** 宿主侧使用的全局 tag。 */
export function globalTag(pluginId: string, localTag: string): string {
  return `plugin:${pluginId}:${localTag}`;
}

/** 宿主侧使用的命名空间 URL 前缀（相对于 base-api 的 baseUrl '/api'）。 */
export function pluginApiBasePath(pluginId: string): string {
  return `/plugins/${pluginId}`;
}

/** 定义一组插件 endpoints（插件开发者视角）。 */
export function definePluginApi(bundle: PluginApiBundle): PluginApiBundle {
  if (!/^[a-z][a-z0-9-]{0,63}$/.test(bundle.id)) {
    throw new Error(`invalid plugin api bundle id "${bundle.id}"`);
  }
  for (const endpoint of bundle.endpoints) {
    if (!/^[a-z][a-zA-Z0-9]*$/.test(endpoint.name)) {
      throw new Error(`invalid endpoint name "${endpoint.name}"`);
    }
    if (typeof endpoint.path === 'string' && (endpoint.path.includes('..') || endpoint.path.startsWith('/'))) {
      throw new Error(`endpoint path must be relative to plugin namespace: "${endpoint.path}"`);
    }
    if (endpoint.keepUnusedDataFor !== undefined && endpoint.keepUnusedDataFor > 300) {
      throw new Error(`keepUnusedDataFor too large for plugin endpoint: ${endpoint.keepUnusedDataFor}`);
    }
  }
  return bundle;
}

/* ---------- 运行时 endpoint hooks 注册表 ---------- */

/** 宿主注入 endpoint 后生成的 hooks（useQuery 等）。 */
export interface EndpointHooks {
  /** RTK Query useQuery hook。 */
  useQuery(arg?: unknown): { data?: unknown; isLoading: boolean; error?: unknown };
  /** 手动发起请求。 */
  initiate(arg?: unknown): unknown;
}

/**
 * 运行时 hooks 注册表：宿主注入 endpoint 后注册；
 * 插件组件通过全局名读取。plugin-sdk 为 MF singleton shared，
 * 宿主与插件共享同一模块实例。
 */
const endpointHooksRegistry = new Map<string, EndpointHooks>();

/** 宿主侧：注册注入后的 endpoint hooks。 */
export function registerEndpointHooks(name: string, hooks: EndpointHooks): void {
  endpointHooksRegistry.set(name, hooks);
}

/** 插件侧：按全局名读取 endpoint hooks（未注入时返回 null）。 */
export function getEndpointHooks(name: string): EndpointHooks | null {
  return endpointHooksRegistry.get(name) ?? null;
}

/** 注入后撤销（停用清理）。 */
export function unregisterEndpointHooks(name: string): void {
  endpointHooksRegistry.delete(name);
}
