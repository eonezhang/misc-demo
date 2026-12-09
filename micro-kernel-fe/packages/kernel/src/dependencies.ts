/**
 * 依赖拓扑：缺失依赖、版本不满足、循环依赖在加载代码前拒绝；
 * 返回确定性激活顺序（同层按插件 ID 排序）。
 */

import { satisfies } from 'semver';
import type { PluginDescriptor } from '@micro-kernel-fe/contracts';
import { PluginError } from '@micro-kernel-fe/contracts';

/** 返回按依赖顺序排列的插件 ID 列表。 */
export function resolveActivationOrder(descriptors: PluginDescriptor[]): string[] {
  const byId = new Map(descriptors.map((d) => [d.id, d]));

  // 校验依赖存在与版本
  for (const descriptor of descriptors) {
    for (const dep of descriptor.dependencies ?? []) {
      const target = byId.get(dep.id);
      if (!target) {
        throw new PluginError({
          pluginId: descriptor.id,
          phase: 'registered',
          code: 'DEPENDENCY_MISSING',
          message: `dependency "${dep.id}" not present in registry`,
        });
      }
      if (!satisfies(target.version, dep.range)) {
        throw new PluginError({
          pluginId: descriptor.id,
          phase: 'registered',
          code: 'VERSION_INCOMPATIBLE',
          message: `dependency "${dep.id}" version ${target.version} does not satisfy ${dep.range}`,
        });
      }
    }
  }

  // Kahn 拓扑排序 + 同层字典序
  const inDegree = new Map<string, number>();
  const dependents = new Map<string, string[]>();
  for (const d of descriptors) {
    inDegree.set(d.id, d.dependencies?.length ?? 0);
    for (const dep of d.dependencies ?? []) {
      const list = dependents.get(dep.id) ?? [];
      list.push(d.id);
      dependents.set(dep.id, list);
    }
  }
  const ready = descriptors
    .map((d) => d.id)
    .filter((id) => (inDegree.get(id) ?? 0) === 0)
    .sort();
  const order: string[] = [];
  const queue = [...ready];
  while (queue.length > 0) {
    // 取字典序最小的就绪节点，保证确定性
    queue.sort();
    const id = queue.shift()!;
    order.push(id);
    for (const next of dependents.get(id) ?? []) {
      const remaining = (inDegree.get(next) ?? 0) - 1;
      inDegree.set(next, remaining);
      if (remaining === 0) {
        queue.push(next);
      }
    }
  }
  if (order.length !== descriptors.length) {
    const remaining = descriptors.map((d) => d.id).filter((id) => !order.includes(id));
    throw new PluginError({
      pluginId: remaining[0] ?? 'registry',
      phase: 'registered',
      code: 'DEPENDENCY_CYCLE',
      message: `dependency cycle detected among: ${remaining.join(', ')}`,
    });
  }
  return order;
}

/** 找出直接依赖某插件的活跃插件（用于停用阻止）。 */
export function findActiveDependents(
  targetId: string,
  activeIds: readonly string[],
  descriptors: readonly PluginDescriptor[],
): string[] {
  const byId = new Map(descriptors.map((d) => [d.id, d]));
  return activeIds
    .filter((id) => id !== targetId)
    .filter((id) => byId.get(id)?.dependencies?.some((dep) => dep.id === targetId))
    .sort();
}
