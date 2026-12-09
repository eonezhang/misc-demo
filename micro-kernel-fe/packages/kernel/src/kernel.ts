/**
 * 插件生命周期内核：注册、加载、激活、停用、快照与订阅。
 * 与 UI 完全解耦：仅依赖 contracts 与注入的 ModuleLoader/ContributionPublisher。
 */

import {
  PluginError,
  isPluginDefinition,
  toPluginError,
  type ActivePluginView,
  type ContributionBatch,
  type KernelSnapshot,
  type ModuleLoader,
  type PluginCleanup,
  type PluginContext,
  type PluginDefinition,
  type PluginDescriptor,
  type PluginSnapshotEntry,
  type PluginState,
  type ResolvedNavigationItem,
  type ResolvedRoute,
} from '@micro-kernel-fe/contracts';
import { validateDiscovery, type ManifestValidationOptions, type ValidatedManifest } from './manifest.js';
import { findActiveDependents, resolveActivationOrder } from './dependencies.js';
import { ContributionTransaction, rollbackDisposers, type ContributionPublisher, type Disposer } from './contributions.js';

export interface KernelOptions {
  loader: ModuleLoader;
  publisher: ContributionPublisher;
  session: KernelSessionProvider;
  logger: KernelLogger;
  /** 并发加载上限。 */
  loadConcurrency?: number;
  /** 加载超时（毫秒）。 */
  loadTimeoutMs?: number;
  /** 激活超时（毫秒）。 */
  activateTimeoutMs?: number;
}

export interface KernelSessionProvider {
  get(): {
    userId: string | null;
    displayName: string | null;
    permissions: readonly string[];
  };
}

export interface KernelLogger {
  debug(message: string, meta?: Record<string, unknown>): void;
  info(message: string, meta?: Record<string, unknown>): void;
  warn(message: string, meta?: Record<string, unknown>): void;
  error(message: string, meta?: Record<string, unknown>): void;
}

interface PluginRecord {
  descriptor: PluginDescriptor;
  state: PluginState;
  definition: PluginDefinition | null;
  cleanup: PluginCleanup | null;
  disposers: Disposer[];
  error: PluginError | null;
  /** 每次状态转换递增；用于丢弃迟到的异步结果。 */
  generation: number;
  /** 激活时创建的 AbortController；停用/dispose 时 abort，重新激活时新建。 */
  abortController: AbortController | null;
}

type Listener = () => void;

export class MicroKernel {
  private readonly records = new Map<string, PluginRecord>();
  private readonly listeners = new Set<Listener>();
  private opQueue: Promise<void> = Promise.resolve();
  private revision: string | null = null;
  private manifestOptions: ManifestValidationOptions | null = null;
  private inFlightLoads = new Map<string, Promise<PluginDefinition>>();
  private disposed = false;
  /** 快照缓存：确保 snapshot() 在未变化时返回同一引用（useSyncExternalStore 要求）。 */
  private snapshotCache: KernelSnapshot | null = null;

  constructor(private readonly options: KernelOptions) {}

  /* ---------- 清单 ---------- */

  /** 校验并注册一份发现清单；返回启用插件的 ID 顺序。
   *  对已有插件执行 reconcile：不在新清单中或被禁用的 active 插件按依赖逆序停用。 */
  registerDiscovery(
    raw: unknown,
    manifestOptions: ManifestValidationOptions,
  ): { revision: string; order: string[] } {
    const manifest: ValidatedManifest = validateDiscovery(raw, manifestOptions);
    this.manifestOptions = manifestOptions;
    this.revision = manifest.revision;

    const enabled = manifest.plugins.filter((p) => p.enabled !== false);
    const newIds = new Set(enabled.map((p) => p.id));
    const disabledIds = new Set(
      manifest.plugins.filter((p) => p.enabled === false).map((p) => p.id),
    );

    // 1. reconcile：停用已移除或被禁用的 active 插件（按依赖逆序）
    const toDeactivate: string[] = [];
    for (const [id, record] of this.records) {
      if (record.state === 'active' && (!newIds.has(id) || disabledIds.has(id))) {
        toDeactivate.push(id);
      }
    }
    if (toDeactivate.length > 0) {
      // 按依赖逆序：先停用依赖方，再停用被依赖方
      const allDescriptors = [...this.records.values()].map((r) => r.descriptor);
      const activeIds = [...this.records.values()]
        .filter((r) => r.state === 'active')
        .map((r) => r.descriptor.id);
      // 逆序遍历拓扑序（先停用叶子节点）
      // 注意：active 子集的依赖可能不完整（如 active 插件依赖已停用的插件），
      // resolveActivationOrder 会抛 DEPENDENCY_MISSING。reconcile 是尽力而为的清理，
      // 不应阻断清单注册——拓扑失败时退化为无序停用。
      let topoOrder: string[];
      try {
        topoOrder = resolveActivationOrder(
          allDescriptors.filter((d) => activeIds.includes(d.id)),
        ).reverse();
      } catch {
        // 拓扑排序失败：退化为无序停用（DEPENDENCY_BLOCKED 检查自然处理顺序）
        topoOrder = [...toDeactivate];
      }
      for (const id of topoOrder) {
        if (toDeactivate.includes(id)) {
          // 异步停用（不阻塞 registerDiscovery 同步返回）
          void this.deactivatePlugin(id).catch((error) => {
            this.options.logger.warn(
              `reconcile deactivate failed for ${id}: ${String(error)}`,
            );
          });
        }
      }
    }

    // 2. 注册或更新新清单中的插件
    for (const descriptor of enabled) {
      if (!this.records.has(descriptor.id)) {
        this.records.set(descriptor.id, {
          descriptor,
          state: 'registered',
          definition: null,
          cleanup: null,
          disposers: [],
          error: null,
          generation: 0,
          abortController: null,
        });
      } else {
        // 更新描述符（版本升级路径）
        const record = this.records.get(descriptor.id)!;
        record.descriptor = descriptor;
      }
    }

    // 3. 移除不再存在的插件记录（非 active 的才删除）
    for (const [id, record] of this.records) {
      if (!newIds.has(id) && !disabledIds.has(id) && record.state !== 'active') {
        this.records.delete(id);
      }
    }

    const order = resolveActivationOrder(enabled);
    this.emit();
    return { revision: manifest.revision, order };
  }

  /* ---------- 激活/停用 ---------- */

  /** 按依赖顺序激活一个插件（依赖必须已激活）。 */
  async activatePlugin(pluginId: string): Promise<void> {
    return this.enqueue(async () => {
      const record = this.requireRecord(pluginId);
      const generation = ++record.generation;
      if (record.state === 'active') {
        return;
      }
      if (record.state === 'activating' || record.state === 'loading') {
        throw new PluginError({
          pluginId,
          phase: record.state,
          code: 'CONTRIBUTION_CONFLICT',
          message: `plugin is ${record.state}; concurrent operation rejected`,
        });
      }
      record.error = null;
      this.emit();

      try {
        // 依赖必须已 active
        for (const dep of record.descriptor.dependencies ?? []) {
          const depRecord = this.records.get(dep.id);
          if (!depRecord || depRecord.state !== 'active') {
            throw new PluginError({
              pluginId,
              phase: 'registered',
              code: 'DEPENDENCY_MISSING',
              message: `dependency "${dep.id}" is not active`,
            });
          }
        }

        // 加载
        record.state = 'loading';
        this.emit();
        const definition = await this.loadWithDedup(record, generation);
        if (this.disposed || record.generation !== generation) {
          return; // 迟到结果丢弃
        }
        record.definition = definition;
        record.state = 'loaded';
        this.emit();

        // 身份校验
        this.assertIdentity(record, definition);

        // 激活事务
        record.state = 'activating';
        this.emit();
        const applied = await this.runActivation(record, generation);
        if (this.disposed || record.generation !== generation) {
          // 激活期间被并发操作取代：回滚本次
          await rollbackDisposers(applied.disposers, pluginId, this.options.logger);
          return;
        }
        record.disposers = applied.disposers;
        record.state = 'active';
        this.emit();
      } catch (error) {
        const pluginError = toPluginError(error, pluginId, record.state as never, 'ACTIVATION_FAILED');
        // 加载阶段失败（幂等操作）与网络/超时类错误一律可重试
        if (
          record.state === 'loading' ||
          pluginError.code === 'LOAD_TIMEOUT' ||
          pluginError.code === 'NETWORK'
        ) {
          pluginError.retryable = true;
        }
        record.error = pluginError;
        record.state = 'failed';
        this.emit();
        throw pluginError;
      }
    });
  }

  /** 停用一个插件；有活跃依赖方时拒绝。 */
  async deactivatePlugin(pluginId: string): Promise<void> {
    return this.enqueue(async () => {
      const record = this.requireRecord(pluginId);
      const generation = ++record.generation;
      if (record.state !== 'active' && record.state !== 'failed') {
        if (record.state === 'inactive') {
          return;
        }
        throw new PluginError({
          pluginId,
          phase: 'deactivating',
          code: 'CONTRIBUTION_CONFLICT',
          message: `cannot deactivate plugin in state ${record.state}`,
        });
      }
      // 依赖阻止
      const activeIds = [...this.records.values()]
        .filter((r) => r.state === 'active')
        .map((r) => r.descriptor.id);
      const dependents = findActiveDependents(
        pluginId,
        activeIds,
        [...this.records.values()].map((r) => r.descriptor),
      );
      if (dependents.length > 0) {
        throw new PluginError({
          pluginId,
          phase: 'deactivating',
          code: 'DEPENDENCY_BLOCKED',
          message: `active dependents prevent deactivation: ${dependents.join(', ')}`,
        });
      }

      record.state = 'deactivating';
      this.emit();

      // 中止插件所有未完成操作（fetch、定时器、订阅等）
      record.abortController?.abort();

      const rollbackError = await rollbackDisposers(record.disposers, pluginId, this.options.logger);
      const cleanup = record.cleanup;
      try {
        if (cleanup) {
          await cleanup();
        }
      } catch (error) {
        this.options.logger.warn(`plugin ${pluginId} cleanup failed: ${String(error)}`);
        record.error = toPluginError(error, pluginId, 'deactivating', 'DEACTIVATION_FAILED');
        record.error.retryable = true;
      }
      if (rollbackError) {
        record.error = rollbackError;
        record.error.retryable = true;
        record.state = 'failed';
        this.emit();
        throw rollbackError;
      }
      if (record.generation !== generation || this.disposed) {
        return;
      }
      record.disposers = [];
      record.cleanup = null;
      // failed → inactive 也允许（重试成功语义）
      record.state = 'inactive';
      this.emit();
    });
  }

  /** 失败插件重试（停用后重新激活）。 */
  async retryPlugin(pluginId: string): Promise<void> {
    const record = this.records.get(pluginId);
    if (!record || record.state !== 'failed') {
      throw new PluginError({
        pluginId,
        phase: 'inactive',
        code: 'CONTRIBUTION_CONFLICT',
        message: 'retry requires failed state',
      });
    }
    record.error = null;
    record.state = 'inactive';
    this.emit();
    await this.activatePlugin(pluginId);
  }

  /* ---------- 视图 ---------- */

  snapshot(): KernelSnapshot {
    if (this.snapshotCache) {
      return this.snapshotCache;
    }
    const entries: PluginSnapshotEntry[] = [...this.records.values()]
      .map((record) => ({
        id: record.descriptor.id,
        state: record.state,
        version: record.descriptor.version,
        ...(record.error
          ? {
              error: {
                code: record.error.code,
                phase: record.error.phase,
                message: record.error.message,
                diagnostic: record.error.diagnostic,
                retryable: record.error.retryable,
              },
            }
          : {}),
      }))
      .sort((a, b) => a.id.localeCompare(b.id));
    const snapshot: KernelSnapshot = { revision: this.revision, entries };
    this.snapshotCache = snapshot;
    return snapshot;
  }

  activeViews(): ActivePluginView[] {
    return [...this.records.values()]
      .filter((r) => r.state === 'active')
      .map((record) => ({
        descriptor: record.descriptor,
        routes: (record as PluginRecord & { viewRoutes: ResolvedRoute[] }).viewRoutes ?? [],
        navigation:
          (record as PluginRecord & { viewNavigation: ResolvedNavigationItem[] }).viewNavigation ??
          [],
      }))
      .sort((a, b) => a.descriptor.id.localeCompare(b.descriptor.id));
  }

  view(pluginId: string): ActivePluginView | null {
    const record = this.records.get(pluginId);
    if (!record || record.state !== 'active') return null;
    const extended = record as PluginRecord & {
      viewRoutes?: ResolvedRoute[];
      viewNavigation?: ResolvedNavigationItem[];
    };
    return {
      descriptor: record.descriptor,
      routes: extended.viewRoutes ?? [],
      navigation: extended.viewNavigation ?? [],
    };
  }

  subscribe(listener: Listener): () => void {
    this.listeners.add(listener);
    return () => this.listeners.delete(listener);
  }

  dispose(): void {
    this.disposed = true;
    for (const record of this.records.values()) {
      record.generation++;
      record.abortController?.abort();
    }
  }

  /* ---------- 内部 ---------- */

  private requireRecord(pluginId: string): PluginRecord {
    const record = this.records.get(pluginId);
    if (!record) {
      throw new PluginError({
        pluginId,
        phase: 'registered',
        code: 'DEPENDENCY_MISSING',
        message: `plugin "${pluginId}" not registered`,
      });
    }
    return record;
  }

  private assertIdentity(record: PluginRecord, definition: PluginDefinition): void {
    if (definition.id !== record.descriptor.id) {
      throw new PluginError({
        pluginId: record.descriptor.id,
        phase: 'loaded',
        code: 'IDENTITY_MISMATCH',
        message: `module id "${definition.id}" does not match registry "${record.descriptor.id}"`,
      });
    }
    if (definition.version !== record.descriptor.version) {
      throw new PluginError({
        pluginId: record.descriptor.id,
        phase: 'loaded',
        code: 'IDENTITY_MISMATCH',
        message: `module version "${definition.version}" does not match registry "${record.descriptor.version}"`,
      });
    }
  }

  private async loadWithDedup(record: PluginRecord, generation: number): Promise<PluginDefinition> {
    const descriptor = record.descriptor;
    const inFlight = this.inFlightLoads.get(descriptor.id);
    if (inFlight) {
      return inFlight;
    }
    const loadPromise = (async () => {
      const timeoutMs = this.options.loadTimeoutMs ?? 10_000;
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), timeoutMs);
      try {
        const definition = await this.options.loader.load(descriptor, {
          signal: controller.signal,
        });
        if (!isPluginDefinition(definition)) {
          throw new PluginError({
            pluginId: descriptor.id,
            phase: 'loading',
            code: 'MODULE_INVALID',
            message: 'module does not satisfy PluginDefinition contract',
          });
        }
        return definition;
      } finally {
        clearTimeout(timer);
      }
    })();
    // 失败的 Promise 不进入长期缓存：完成后即移除
    loadPromise.finally(() => this.inFlightLoads.delete(descriptor.id)).catch(() => {});
    this.inFlightLoads.set(descriptor.id, loadPromise);
    return loadPromise;
  }

  private async runActivation(record: PluginRecord, generation: number): Promise<{ disposers: Disposer[] }> {
    const definition = record.definition!;
    const transaction = new ContributionTransaction(
      record.descriptor,
      this.options.publisher,
      this.collectRouteIds(record.descriptor.id),
      { warn: (m) => this.options.logger.warn(m) },
    );
    const resolvedRoutes: ResolvedRoute[] = [];
    const resolvedNavigation: ResolvedNavigationItem[] = [];
    const stateBuffer: PluginStateBuffer = {
      batch: { routes: [], navigation: [], state: [], api: [], i18n: null },
    };
    const context: PluginContext = this.createContext(
      record,
      resolvedRoutes,
      resolvedNavigation,
      stateBuffer,
    );

    const activateTimeoutMs = this.options.activateTimeoutMs ?? 15_000;
    // timer handle 提到外层：executor 内不能引用未初始化的 timeout 变量（TDZ）
    let cancelTimer: (() => void) | undefined;
    const timeout = new Promise<never>((_, reject) => {
      const timer = setTimeout(() => {
        reject(new PluginError({
          pluginId: record.descriptor.id,
          phase: 'activating',
          code: 'LOAD_TIMEOUT',
          message: 'activation timed out',
        }));
      }, activateTimeoutMs);
      // 允许清理 timer
      cancelTimer = () => clearTimeout(timer);
    });

    const cleanupResult = await Promise.race([
      Promise.resolve(definition.activate(context)),
      timeout,
    ]);
    cancelTimer?.();

    // buffer → commit（原子发布）
    transaction.bufferRoutes(resolvedRoutes);
    transaction.bufferNavigation(resolvedNavigation);
    transaction.bufferState(stateBuffer.batch);
    if (stateBuffer.batch.i18n) {
      transaction.bufferI18n(stateBuffer.batch.i18n.resources);
    }
    const applied = await transaction.commit();

    // 记录插件自身清理函数
    record.cleanup =
      typeof cleanupResult === 'function' ? (cleanupResult as PluginCleanup) : null;

    // 视图缓存
    const extended = record as PluginRecord & {
      viewRoutes?: ResolvedRoute[];
      viewNavigation?: ResolvedNavigationItem[];
    };
    extended.viewRoutes = resolvedRoutes;
    extended.viewNavigation = resolvedNavigation;

    return { disposers: applied.disposers };
  }

  private createContext(
    record: PluginRecord,
    resolvedRoutes: ResolvedRoute[],
    resolvedNavigation: ResolvedNavigationItem[],
    stateBuffer: PluginStateBuffer,
  ): PluginContext {
    const pluginId = record.descriptor.id;
    const batch = stateBuffer.batch;
    const logger = {
      debug: (m: string, meta?: Record<string, unknown>) => this.options.logger.debug(`[${pluginId}] ${m}`, meta),
      info: (m: string, meta?: Record<string, unknown>) => this.options.logger.info(`[${pluginId}] ${m}`, meta),
      warn: (m: string, meta?: Record<string, unknown>) => this.options.logger.warn(`[${pluginId}] ${m}`, meta),
      error: (m: string, meta?: Record<string, unknown>) => this.options.logger.error(`[${pluginId}] ${m}`, meta),
    };
    const session = this.options.session.get();
    const sessionView = {
      userId: session.userId,
      displayName: session.displayName,
      permissions: session.permissions,
      hasPermission: (permission: string) => session.permissions.includes(permission),
    };
    return {
      pluginId,
      kernelApi: record.descriptor.kernelApi,
      signal: (() => {
        // 创建或复用 AbortController：重新激活时旧 controller 已 aborted，需新建
        if (!record.abortController || record.abortController.signal.aborted) {
          record.abortController = new AbortController();
        }
        return record.abortController.signal;
      })(),
      session: sessionView,
      logger,
      routes: {
        register: (route) => {
          resolvedRoutes.push({
            id: `${pluginId}:${route.id}`,
            pluginId,
            path: route.path,
            url: `/plugins/${pluginId}/${route.path}`,
            component: route.component,
            permission: route.permission,
          });
        },
      },
      navigation: {
        register: (item) => {
          resolvedNavigation.push({
            pluginId,
            routeId: item.routeId,
            // url 从同批已注册路由的 path 派生（而非 routeId）：
            // 导航指向真实路由地址（如 /plugins/greeting/home）
            url: navigationUrlFor(pluginId, item.routeId, resolvedRoutes),
            labelKey: item.labelKey,
            order: item.order ?? 100,
            permission: item.permission,
          });
        },
      },
      state: {
        register: (slice) => {
          batch.state.push(slice);
        },
      },
      api: {
        register: (endpoints) => {
          batch.api.push(endpoints);
        },
      },
      i18n: {
        register: (resources) => {
          batch.i18n = resources;
        },
      },
    };
  }

  private collectRouteIds(excludePluginId: string): ReadonlySet<string> {
    const ids = new Set<string>();
    for (const record of this.records.values()) {
      if (record.descriptor.id === excludePluginId) continue;
      const extended = record as PluginRecord & { viewRoutes?: ResolvedRoute[] };
      for (const route of extended.viewRoutes ?? []) {
        ids.add(route.id);
      }
    }
    return ids;
  }

  private enqueue<T>(operation: () => Promise<T>): Promise<T> {
    const run = this.opQueue.then(operation, operation);
    this.opQueue = run.then(
      () => undefined,
      () => undefined,
    );
    return run;
  }

  private emit(): void {
    this.snapshotCache = null;
    for (const listener of this.listeners) {
      listener();
    }
  }
}

interface PluginStateBuffer {
  batch: ContributionBatch;
}

/** 导航项 url：从同批已注册路由取真实 path；找不到时回退 routeId。 */
function navigationUrlFor(
  pluginId: string,
  routeId: string,
  routes: ResolvedRoute[],
): string {
  const route = routes.find((r) => r.id === `${pluginId}:${routeId}`);
  return `/plugins/${pluginId}/${route ? route.path : routeId}`;
}
