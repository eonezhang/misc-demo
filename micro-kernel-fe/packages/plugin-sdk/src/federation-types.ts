/** MF shared 单项配置（与 @module-federation/rsbuild-plugin 的 SharedConfig 对齐）。 */
export interface ModuleFederationSharedEntry {
  singleton: boolean;
  requiredVersion: string;
  /** 严格版本：不满足时加载失败而非降级。 */
  strictVersion?: boolean;
}
