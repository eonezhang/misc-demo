/**
 * 首页模块的展示逻辑：模块标题与锚点只由公开 API 的模块/导航数据决定。
 * 纯函数，便于用 node:test 覆盖；页面层只负责排版。
 */

import type { HomepageModule, NavigationNode } from "./types";

const TYPE_LABELS: Readonly<Record<string, string>> = {
  FEATURED: "精选",
  COLUMN: "栏目内容",
  LATEST: "最新发布",
};

const FALLBACK_TYPE_LABEL = "内容模块";

/** 在导航树中按栏目编码查名称；找不到返回 null。 */
export function findNavigationName(nodes: readonly NavigationNode[], code: string): string | null {
  for (const node of nodes) {
    if (node.code === code) {
      return node.name;
    }
    const childName = findNavigationName(node.children, code);
    if (childName) {
      return childName;
    }
  }
  return null;
}

/**
 * 模块标题：优先用导航里的栏目名称（含子栏目），否则用稳定的类型标签。
 * 类型标签是 UI 文案，不是站点数据。
 */
export function moduleTitle(
  module: Pick<HomepageModule, "type" | "columnCode">,
  navigation: readonly NavigationNode[],
): string {
  const columnCode = module.columnCode?.trim();
  if (columnCode) {
    const columnName = findNavigationName(navigation, columnCode);
    if (columnName) {
      return columnName;
    }
  }
  return TYPE_LABELS[module.type] ?? FALLBACK_TYPE_LABEL;
}

/**
 * 模块锚点：有栏目编码时严格使用 module-{columnCode}，让页头导航的
 * /#module-{columnCode} 能定位；没有栏目编码时退回类型 + 序号，保持稳定且唯一。
 */
export function moduleAnchorId(
  module: Pick<HomepageModule, "type" | "columnCode">,
  index: number,
): string {
  const columnCode = module.columnCode?.trim();
  if (columnCode) {
    return "module-" + columnCode;
  }
  const type = module.type?.trim().toLowerCase() || "section";
  return "module-" + type + "-" + index;
}

/** 页头导航链接：本应用只存在首页模块锚点，不生成会 404 的栏目/列表链接。 */
export function moduleHref(columnCode: string): string {
  return "/#module-" + columnCode;
}
