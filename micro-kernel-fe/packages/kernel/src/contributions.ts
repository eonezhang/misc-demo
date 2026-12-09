/**
 * 贡献事务：插件先注册到私有 buffer，校验后原子发布；
 * 失败时逆序执行 disposer 并聚合错误。
 */

import {
  PluginError,
  emptyContributionBatch,
  isValidLabelKey,
  isValidNavigation,
  isValidRelativePath,
  isValidRouteId,
  isValidI18nResources,
  type ContributionBatch,
  type PluginDescriptor,
  type ResolvedNavigationItem,
  type ResolvedRoute,
} from '@micro-kernel-fe/contracts';

export type Disposer = () => void | PromiseLike<void>;

/** 贡献发布器：宿主注册中心实现该接口以接收已验证的贡献。 */
export interface ContributionPublisher {
  publishRoutes(pluginId: string, routes: readonly ResolvedRoute[]): Disposer | void;
  publishNavigation(
    pluginId: string,
    navigation: readonly ResolvedNavigationItem[],
  ): Disposer | void;
  publishState(
    pluginId: string,
    batch: ContributionBatch,
    onStateActivated: () => void,
  ): Disposer | void;
  publishApi(
    pluginId: string,
    batch: ContributionBatch,
    onApiActivated: () => void,
  ): Disposer | void;
  publishI18n(
    pluginId: string,
    resources: Record<string, Record<string, unknown>>,
    onI18nActivated: () => void,
  ): Disposer | void;
}

export interface AppliedContributions {
  disposers: Disposer[];
}

/**
 * 激活事务。所有 publish 在 begin 后进入 buffer，commit 时按
 * routes → state → api → navigation → i18n 顺序发布；任一步失败则
 * 逆序执行已发布 disposer 并抛出聚合错误。
 */
export class ContributionTransaction {
  private readonly routes: ResolvedRoute[] = [];
  private readonly navigation: ResolvedNavigationItem[] = [];
  private batch: ContributionBatch = emptyContributionBatch();
  private disposers: Disposer[] = [];
  private committed = false;

  constructor(
    private readonly descriptor: PluginDescriptor,
    private readonly publisher: ContributionPublisher,
    private readonly existingRouteIds: ReadonlySet<string>,
    private readonly logger: { warn(message: string): void },
  ) {}

  /** 校验并暂存一批贡献（不做副作用）。 */
  bufferRoutes(contributions: ResolvedRoute[]): void {
    for (const route of contributions) {
      if (!this.isRouteIdFree(route.id)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_CONFLICT',
          message: `route id "${route.id}" already registered`,
        });
      }
      if (!isValidRelativePath(route.path)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_INVALID',
          message: `invalid route path "${route.path}"`,
        });
      }
      if (route.permission !== undefined && !isValidLabelKey(route.permission)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_INVALID',
          message: `invalid route permission "${route.permission}"`,
        });
      }
      this.routes.push(route);
    }
  }

  bufferNavigation(items: ResolvedNavigationItem[]): void {
    for (const item of items) {
      if (!isValidNavigation({ routeId: item.routeId, labelKey: item.labelKey })) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_INVALID',
          message: 'invalid navigation contribution',
        });
      }
      const route = this.routes.find((r) => r.id === `${item.pluginId}:${item.routeId}`);
      if (!route) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_INVALID',
          message: `navigation references unknown route "${item.routeId}"`,
        });
      }
      if (item.permission !== undefined && !isValidLabelKey(item.permission)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_INVALID',
          message: `invalid navigation permission "${item.permission}"`,
        });
      }
      this.navigation.push(item);
    }
  }

  bufferState(batch: ContributionBatch): void {
    // 1. 检测新批次内部重复（validateBatch 只检查旧批次，此处补全新批次内部检测）
    const newNames = new Set<string>();
    for (const slice of batch.state) {
      if (!/^[a-z][a-z0-9-]*$/.test(slice.sliceName)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_INVALID',
          message: `invalid slice name "${slice.sliceName}"`,
        });
      }
      if (newNames.has(slice.sliceName)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_CONFLICT',
          message: `duplicate slice name "${slice.sliceName}" in batch`,
        });
      }
      newNames.add(slice.sliceName);
    }
    // 2. 检测与已有批次的冲突
    for (const slice of batch.state) {
      if (this.batch.state.some((s) => s.sliceName === slice.sliceName)) {
        throw new PluginError({
          pluginId: this.descriptor.id,
          phase: 'activating',
          code: 'CONTRIBUTION_CONFLICT',
          message: `duplicate slice name "${slice.sliceName}"`,
        });
      }
    }
    this.batch = {
      ...this.batch,
      state: [...this.batch.state, ...batch.state],
      api: [...this.batch.api, ...batch.api],
    };
  }

  bufferI18n(resources: unknown): void {
    if (!isValidI18nResources(resources)) {
      throw new PluginError({
        pluginId: this.descriptor.id,
        phase: 'activating',
        code: 'CONTRIBUTION_INVALID',
        message: 'invalid i18n resources',
      });
    }
    this.batch = { ...this.batch, i18n: { resources: resources as Record<string, Record<string, unknown>> } };
  }

  /** 原子发布所有暂存贡献。 */
  async commit(onStage?: (stage: string) => void): Promise<AppliedContributions> {
    if (this.committed) {
      throw new PluginError({
        pluginId: this.descriptor.id,
        phase: 'activating',
        code: 'CONTRIBUTION_CONFLICT',
        message: 'transaction already committed',
      });
    }
    const published: Disposer[] = [];
    const publish = (disposer: Disposer | void) => {
      if (disposer) {
        published.push(disposer); // push 而非 unshift：rollbackDisposers 逆序遍历即得正确撤销顺序
      }
    };
    try {
      onStage?.('routes');
      publish(this.publisher.publishRoutes(this.descriptor.id, this.routes));
      onStage?.('state');
      publish(this.publisher.publishState(this.descriptor.id, this.batch, () => {}));
      onStage?.('api');
      publish(this.publisher.publishApi(this.descriptor.id, this.batch, () => {}));
      onStage?.('navigation');
      publish(this.publisher.publishNavigation(this.descriptor.id, this.navigation));
      onStage?.('i18n');
      if (this.batch.i18n) {
        publish(this.publisher.publishI18n(this.descriptor.id, this.batch.i18n.resources, () => {}));
      }
      this.committed = true;
      this.disposers = published;
      return { disposers: published };
    } catch (error) {
      // 逆序回滚已发布贡献
      await rollbackDisposers(published, this.descriptor.id, this.logger);
      throw toActivationError(error, this.descriptor.id);
    }
  }

  private isRouteIdFree(routeId: string): boolean {
    if (this.existingRouteIds.has(routeId)) return false;
    return !this.routes.some((r) => r.id === routeId);
  }
}

export async function rollbackDisposers(
  disposers: readonly Disposer[],
  pluginId: string,
  logger: { warn(message: string): void },
): Promise<PluginError | null> {
  let failure: unknown = null;
  for (let index = disposers.length - 1; index >= 0; index--) {
    try {
      await disposers[index]!();
    } catch (error) {
      if (failure === null) {
        failure = error;
      } else if (failure instanceof Error && error instanceof Error) {
        failure = new AggregateError([failure, error], 'multiple rollback failures');
      }
      logger.warn(`rollback disposer failed for plugin ${pluginId}: ${String(error)}`);
    }
  }
  if (failure === null) {
    return null;
  }
  return toActivationError(failure, pluginId, 'DEACTIVATION_FAILED');
}

function toActivationError(
  error: unknown,
  pluginId: string,
  code: 'ACTIVATION_FAILED' | 'DEACTIVATION_FAILED' = 'ACTIVATION_FAILED',
): PluginError {
  if (error instanceof PluginError) return error;
  const message = error instanceof Error ? error.message : String(error);
  return new PluginError({ pluginId, phase: 'activating', code, message, cause: error });
}
