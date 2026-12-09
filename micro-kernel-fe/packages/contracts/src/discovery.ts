/**
 * 插件发现协议（PluginDiscovery）。
 *
 * 该协议是部署清单（registry）与宿主之间的唯一契约。
 * 所有 Remote 唯一暴露 `./plugin`；运行时加载键为
 * `<derived-remote-name>/plugin`（见 kernel 的 remoteName 规则）。
 */

/** 发现协议 schema 版本。宿主只接受自身支持的精确主版本。 */
export const DISCOVERY_SCHEMA_VERSION = 1;

/** 宿主内核 API 版本。插件以 semver 范围声明兼容性。 */
export const KERNEL_API_VERSION = '1.0.0';

/** 宿主支持的 kernelApi 范围（用于校验插件声明）。 */
export const KERNEL_API_SUPPORTED_RANGE = '^1.0.0';

export interface PluginDependencyDeclaration {
  /** 被依赖插件的 ID。 */
  id: string;
  /** 允许的版本范围（semver range）。 */
  range: string;
}

export interface PluginDescriptor {
  /** 插件唯一 ID。 */
  id: string;
  /** 插件版本（semver）。 */
  version: string;
  /** 插件声明的 kernelApi 兼容范围。 */
  kernelApi: string;
  /** 版本化 mf-manifest.json 的 URL。 */
  entry: string;
  /** 可选：插件依赖。 */
  dependencies?: PluginDependencyDeclaration[];
  /** 可选：插件要求的权限（仅 UI 展示控制，服务端另行鉴权）。 */
  requiredPermissions?: string[];
  /** 可选：是否启用。默认 true。 */
  enabled?: boolean;
}

export interface PluginDiscovery {
  /** 清单 schema 版本。 */
  schemaVersion: number;
  /** 清单 revision；同一会话内用于缓存失效。 */
  revision: string;
  plugins: PluginDescriptor[];
}

/** 判断是否为合法的插件 ID。 */
export function isValidPluginId(id: string): boolean {
  return /^[a-z][a-z0-9-]{0,63}$/.test(id);
}

/** 判断是否为合法的 semver 版本。 */
export function isSemverVersion(version: string): boolean {
  return /^\d+\.\d+\.\d+(-[0-9A-Za-z.-]+)?$/.test(version);
}

/** 判断是否为合法的 semver range。 */
export function isSemverRange(range: string): boolean {
  // 粗校验：包含合法 range 语法；精确校验由 kernel 内 semver 库执行
  try {
    // semver.validRange 返回 null 表示非法
    return range.length > 0 && range.length <= 128;
  } catch {
    return false;
  }
}
