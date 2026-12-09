/**
 * 插件 i18n namespace 辅助（Shell 侧）。
 * 插件资源注册到独立 namespace `plugin:<pluginId>`；
 * Shell 导航标签用 `t(labelKey, { ns: pluginNamespace(id) })` 查找，
 * 插件组件内使用 SDK 的 `usePluginTranslation`（ns 绑定）读取同一份 bundle。
 */

/** 插件独立 namespace 名。 */
export function pluginNamespace(pluginId: string): string {
  return `plugin:${pluginId}`;
}
