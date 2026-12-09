/**
 * 贡献类型与校验约束。
 *
 * 路由 ID 全局格式 `pluginId:routeId`；URL 必须位于 `/plugins/<pluginId>/` 命名空间。
 * 所有校验函数同步、纯函数，便于在激活事务 buffer 阶段失败即拒绝。
 */

export interface PluginRouteContribution {
  /** 插件内唯一路由 ID（不含插件前缀）。 */
  id: string;
  /** 相对路径；位于插件命名空间内。支持嵌套（如 "detail/:id"）。 */
  path: string;
  /** React 组件（lazy 组件由 SDK 辅助生成）。 */
  component: unknown;
  /** 可选：路由级权限。 */
  permission?: string;
}

export interface PluginNavigationContribution {
  /** 引用本插件路由 ID（不含插件前缀）。 */
  routeId: string;
  /** 翻译 key（插件命名空间内，如 "nav.title"）。 */
  labelKey: string;
  /** 排序权重，越小越靠前。 */
  order?: number;
  /** 可选：菜单级权限。 */
  permission?: string;
}

export interface PluginStateContribution {
  /** slice 名称。 */
  sliceName: string;
  /** slice 对象（由 SDK createPluginSlice 生成）。 */
  slice: unknown;
}

export interface PluginApiContribution {
  /** endpoints 注入描述（由 SDK definePluginApi 生成）。 */
  id: string;
  /** 端点定义工厂（由 SDK 封装，宿主侧执行注入）。 */
  factory: unknown;
}

export interface PluginI18nContribution {
  /** 语言 → 命名空间翻译资源。 */
  resources: Record<string, Record<string, unknown>>;
}

/** 激活事务 buffer：插件注册贡献的私有暂存。 */
export interface ContributionBatch {
  routes: PluginRouteContribution[];
  navigation: PluginNavigationContribution[];
  state: PluginStateContribution[];
  api: PluginApiContribution[];
  i18n: PluginI18nContribution | null;
}

export function emptyContributionBatch(): ContributionBatch {
  return { routes: [], navigation: [], state: [], api: [], i18n: null };
}

/* ---------- 校验 ---------- */

const ROUTE_ID_PATTERN = /^[a-z][a-z0-9-]{0,63}$/;
const RELATIVE_PATH_PATTERN = /^(?!\/)(?!.*\/\/)[a-zA-Z0-9/_-][a-zA-Z0-9/_:.-]*$/;

/** 校验插件内路由 ID。 */
export function isValidRouteId(id: string): boolean {
  return ROUTE_ID_PATTERN.test(id);
}

/**
 * 校验相对路径：不得为绝对路径、含 ".."、"//"、反斜杠、空白。
 */
export function isValidRelativePath(path: string): boolean {
  if (path === '' || path === '/') return false;
  if (path.includes('..') || path.includes('\\') || /\s/.test(path)) return false;
  return RELATIVE_PATH_PATTERN.test(path);
}

/** 校验 slice 名。 */
export function isValidSliceName(name: string): boolean {
  return ROUTE_ID_PATTERN.test(name);
}

/** 校验翻译 key 基本格式。 */
export function isValidLabelKey(key: string): boolean {
  return key.length > 0 && key.length <= 128 && /^[a-zA-Z0-9._/-]+$/.test(key);
}

/** 校验导航贡献。 */
export function isValidNavigation(item: PluginNavigationContribution): boolean {
  return isValidRouteId(item.routeId) && isValidLabelKey(item.labelKey);
}

/** 校验 i18n 资源为普通对象。 */
export function isValidI18nResources(resources: unknown): boolean {
  if (typeof resources !== 'object' || resources === null) return false;
  for (const locale of Object.keys(resources)) {
    const bundle = (resources as Record<string, unknown>)[locale];
    if (typeof bundle !== 'object' || bundle === null || Array.isArray(bundle)) return false;
  }
  return true;
}
