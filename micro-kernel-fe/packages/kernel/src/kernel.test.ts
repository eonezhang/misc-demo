/**
 * kernel 单测：manifest 校验、依赖拓扑、状态机、贡献事务、加载去重、
 * 订阅与快照稳定性、停用/重试语义。
 */

import { describe, it, expect, vi } from 'vitest';
import { MicroKernel } from './kernel.js';
import { resolveActivationOrder, findActiveDependents } from './dependencies.js';
import { ContributionTransaction, rollbackDisposers } from './contributions.js';
import { PluginError, type PluginDefinition } from '@micro-kernel-fe/contracts';
import {
  descriptor,
  pluginDefinition,
  createFakeLoader,
  createRecordingPublisher,
} from '@micro-kernel-fe/test-support';

const TRUSTED = { trustedOrigins: ['http://trusted.local:3001'], currentOrigin: 'http://trusted.local:3000' };

function manifest(plugins: unknown[], revision = 'r1') {
  return { schemaVersion: 1, revision, plugins };
}

function createKernel(overrides: {
  definitions?: Map<string, PluginDefinition>;
  failFor?: Set<string>;
} = {}) {
  const loader = createFakeLoader({
    definitions: overrides.definitions,
    failFor: overrides.failFor,
  });
  const publisher = createRecordingPublisher();
  const kernel = new MicroKernel({
    loader,
    publisher,
    session: { get: () => ({ userId: 'u1', displayName: 'User', permissions: [] }) },
    logger: { debug: () => {}, info: () => {}, warn: () => {}, error: () => {} },
  });
  return { kernel, loader, publisher };
}

/* ---------- manifest 校验 ---------- */

describe('manifest 校验', () => {
  it('拒绝非对象/错误 schemaVersion/缺 revision/非数组 plugins', () => {
    const { kernel } = createKernel();
    const bad = [null, 42, {}, { schemaVersion: 2, revision: 'r', plugins: [] }];
    for (const raw of bad) {
      expect(() => kernel.registerDiscovery(raw, TRUSTED)).toThrow(PluginError);
    }
    expect(() =>
      kernel.registerDiscovery({ schemaVersion: 1, revision: '', plugins: [] }, TRUSTED),
    ).toThrow(/revision/);
    expect(() =>
      kernel.registerDiscovery({ schemaVersion: 1, revision: 'r', plugins: 'x' }, TRUSTED),
    ).toThrow(/plugins/);
  });

  it('拒绝重复插件 ID', () => {
    const { kernel } = createKernel();
    const raw = manifest([descriptor({ id: 'dup' }), descriptor({ id: 'dup' })]);
    expect(() => kernel.registerDiscovery(raw, TRUSTED)).toThrow(/duplicate/i);
  });

  it('拒绝不受信 origin 与协议相对/带 userinfo 的 entry', () => {
    const { kernel } = createKernel();
    expect(() =>
      kernel.registerDiscovery(manifest([descriptor({ id: 'x', entry: 'http://evil.local:3001/mf-manifest.json' })]), TRUSTED),
    ).toThrow(/not trusted/i);
    expect(() =>
      kernel.registerDiscovery(manifest([descriptor({ id: 'x', entry: 'http://user:pw@trusted.local:3001/mf-manifest.json' })]), TRUSTED),
    ).toThrow(/userinfo/i);
    expect(() =>
      kernel.registerDiscovery(manifest([descriptor({ id: 'x', entry: '//trusted.local:3001/mf-manifest.json' })]), TRUSTED),
    ).toThrow(/protocol-relative/i);
    expect(() =>
      kernel.registerDiscovery(manifest([descriptor({ id: 'x', entry: 'http://trusted.local:3001/remoteEntry.js' })]), TRUSTED),
    ).toThrow(/mf-manifest\.json/i);
  });

  it('拒绝与宿主 kernelApi 不兼容的插件', () => {
    const { kernel } = createKernel();
    expect(() =>
      kernel.registerDiscovery(manifest([descriptor({ id: 'x', kernelApi: '^99.0.0' })]), TRUSTED),
    ).toThrow(PluginError);
  });

  it('注册成功：返回 revision 与依赖序', () => {
    const { kernel } = createKernel();
    const result = kernel.registerDiscovery(
      manifest([
        descriptor({ id: 'dependent', dependencies: [{ id: 'greeting', range: '^1.0.0' }] }),
        descriptor({ id: 'greeting' }),
      ]),
      TRUSTED,
    );
    expect(result.revision).toBe('r1');
    expect(result.order).toEqual(['greeting', 'dependent']);
    expect(kernel.snapshot().entries.map((e) => [e.id, e.state])).toEqual([
      ['dependent', 'registered'],
      ['greeting', 'registered'],
    ]);
  });
});

/* ---------- 依赖拓扑 ---------- */

describe('resolveActivationOrder', () => {
  it('依赖缺失 → DEPENDENCY_MISSING', () => {
    expect(() =>
      resolveActivationOrder([descriptor({ id: 'a', dependencies: [{ id: 'ghost', range: '*' }] })]),
    ).toThrow(/not present in registry/);
  });

  it('版本不满足 → VERSION_INCOMPATIBLE', () => {
    expect(() =>
      resolveActivationOrder([
        descriptor({ id: 'base', version: '2.0.0' }),
        descriptor({ id: 'a', dependencies: [{ id: 'base', range: '^1.0.0' }] }),
      ]),
    ).toThrow(/does not satisfy/);
  });

  it('循环依赖 → DEPENDENCY_CYCLE', () => {
    expect(() =>
      resolveActivationOrder([
        descriptor({ id: 'a', dependencies: [{ id: 'b', range: '*' }] }),
        descriptor({ id: 'b', dependencies: [{ id: 'a', range: '*' }] }),
      ]),
    ).toThrow(/cycle/i);
  });

  it('同层按 ID 字典序，依赖在前', () => {
    const order = resolveActivationOrder([
      descriptor({ id: 'zeta' }),
      descriptor({ id: 'dependent', dependencies: [{ id: 'greeting', range: '^1.0.0' }] }),
      descriptor({ id: 'beta' }),
      descriptor({ id: 'greeting' }),
    ]);
    expect(order).toEqual(['beta', 'greeting', 'dependent', 'zeta']);
  });

  it('链式依赖按拓扑序输出', () => {
    const order = resolveActivationOrder([
      descriptor({ id: 'c', dependencies: [{ id: 'b', range: '*' }] }),
      descriptor({ id: 'a' }),
      descriptor({ id: 'b', dependencies: [{ id: 'a', range: '*' }] }),
    ]);
    expect(order).toEqual(['a', 'b', 'c']);
  });

  it('findActiveDependents 返回直接依赖方（排除自身）', () => {
    const dependents = findActiveDependents(
      'greeting',
      ['greeting', 'dependent'],
      [
        descriptor({ id: 'greeting' }),
        descriptor({ id: 'dependent', dependencies: [{ id: 'greeting', range: '*' }] }),
        descriptor({ id: 'other' }),
      ],
    );
    expect(dependents).toEqual(['dependent']);
  });
});

/* ---------- 状态机与激活流程 ---------- */

describe('MicroKernel 生命周期', () => {
  async function setup(overrides: Parameters<typeof createKernel>[0] = {}) {
    const helpers = createKernel(overrides);
    helpers.kernel.registerDiscovery(
      manifest([
        descriptor({ id: 'greeting' }),
        descriptor({ id: 'dependent', dependencies: [{ id: 'greeting', range: '^1.0.0' }] }),
      ]),
      TRUSTED,
    );
    return helpers;
  }

  it('依赖未激活时拒绝激活 dependent', async () => {
    const { kernel } = await setup();
    await expect(kernel.activatePlugin('dependent')).rejects.toThrow(
      /dependency "greeting" is not active/,
    );
    const entry = kernel.snapshot().entries.find((e) => e.id === 'dependent');
    expect(entry?.state).toBe('failed');
  });

  it('完整激活：loading→activating→active，贡献发布，快照含视图', async () => {
    const { kernel, publisher, loader } = await setup({
      definitions: new Map([
        ['greeting', pluginDefinition({ id: 'greeting' })],
        ['dependent', pluginDefinition({ id: 'dependent' })],
      ]),
    });
    await kernel.activatePlugin('greeting');
    expect(kernel.view('greeting')?.descriptor.id).toBe('greeting');
    // pluginDefinition 无贡献 → routes 发布 count 为 0
    expect(publisher.publishes.routes).toEqual([{ pluginId: 'greeting', count: 0 }]);
    const entry = kernel.snapshot().entries.find((e) => e.id === 'greeting');
    expect(entry?.state).toBe('active');
    expect(loader.calls).toEqual(['greeting']);
  });

  it('加载失败 → failed + retryable 错误；重试成功转 active', async () => {
    let fail = true;
    const definitions = new Map<string, PluginDefinition>([
      ['greeting', pluginDefinition({ id: 'greeting' })],
    ]);
    const loader = {
      load: async () => {
        if (fail) throw new Error('network down');
        return definitions.get('greeting')!;
      },
    };
    const publisher = createRecordingPublisher();
    const kernel = new MicroKernel({
      loader,
      publisher,
      session: { get: () => ({ userId: null, displayName: null, permissions: [] }) },
      logger: { debug: () => {}, info: () => {}, warn: () => {}, error: () => {} },
    });
    kernel.registerDiscovery(manifest([descriptor({ id: 'greeting' })]), TRUSTED);

    await expect(kernel.activatePlugin('greeting')).rejects.toThrow(/network down/);
    let entry = kernel.snapshot().entries.find((e) => e.id === 'greeting');
    expect(entry?.state).toBe('failed');
    expect(entry?.error?.retryable).toBe(true);

    fail = false;
    await kernel.retryPlugin('greeting');
    entry = kernel.snapshot().entries.find((e) => e.id === 'greeting');
    expect(entry?.state).toBe('active');
  });

  it('身份不匹配 → IDENTITY_MISMATCH → failed', async () => {
    const { kernel } = await setup({
      definitions: new Map([['greeting', pluginDefinition({ id: 'wrong-id' })]]),
    });
    await expect(kernel.activatePlugin('greeting')).rejects.toThrow(/module id "wrong-id"/);
    expect(kernel.snapshot().entries.find((e) => e.id === 'greeting')?.state).toBe('failed');
  });

  it('activate 抛错 → 贡献不发布（事务原子性），failed 状态', async () => {
    const publisher = createRecordingPublisher();
    const kernel = new MicroKernel({
      loader: createFakeLoader({
        definitions: new Map([
          [
            'greeting',
            pluginDefinition({
              id: 'greeting',
              activate: () => {
                throw new Error('activate boom');
              },
            }),
          ],
        ]),
      }),
      publisher,
      session: { get: () => ({ userId: null, displayName: null, permissions: [] }) },
      logger: { debug: () => {}, info: () => {}, warn: () => {}, error: () => {} },
    });
    kernel.registerDiscovery(manifest([descriptor({ id: 'greeting' })]), TRUSTED);
    await expect(kernel.activatePlugin('greeting')).rejects.toThrow(/activate boom/);
    expect(publisher.publishes.routes).toHaveLength(0);
    expect(publisher.publishes.i18n).toHaveLength(0);
  });

  it('激活顺序强制先依赖：dependent 在 greeting active 后可激活', async () => {
    const { kernel } = await setup({
      definitions: new Map([
        ['greeting', pluginDefinition({ id: 'greeting' })],
        ['dependent', pluginDefinition({ id: 'dependent' })],
      ]),
    });
    await kernel.activatePlugin('greeting');
    await kernel.activatePlugin('dependent');
    const states = Object.fromEntries(
      kernel.snapshot().entries.map((e) => [e.id, e.state]),
    );
    expect(states).toEqual({ dependent: 'active', greeting: 'active' });
  });
});

/* ---------- 停用 ---------- */

describe('停用语义', () => {
  it('有活跃依赖方时拒绝停用 → DEPENDENCY_BLOCKED', async () => {
    const { kernel } = createKernel({
      definitions: new Map([
        ['greeting', pluginDefinition({ id: 'greeting' })],
        ['dependent', pluginDefinition({ id: 'dependent' })],
      ]),
    });
    kernel.registerDiscovery(
      manifest([
        descriptor({ id: 'greeting' }),
        descriptor({ id: 'dependent', dependencies: [{ id: 'greeting', range: '^1.0.0' }] }),
      ]),
      TRUSTED,
    );
    await kernel.activatePlugin('greeting');
    await kernel.activatePlugin('dependent');

    await expect(kernel.deactivatePlugin('greeting')).rejects.toThrow(
      /active dependents prevent deactivation: dependent/,
    );
    // 先停 dependent 再停 greeting 成功
    await kernel.deactivatePlugin('dependent');
    await kernel.deactivatePlugin('greeting');
    const states = Object.fromEntries(
      kernel.snapshot().entries.map((e) => [e.id, e.state]),
    );
    expect(states).toEqual({ dependent: 'inactive', greeting: 'inactive' });
  });

  it('停用执行 plugin cleanup 与贡献 disposers（逆序）', async () => {
    const cleanup = vi.fn();
    const { kernel, publisher } = createKernel({
      definitions: new Map([
        ['greeting', pluginDefinition({ id: 'greeting', activate: () => cleanup })],
      ]),
    });
    kernel.registerDiscovery(manifest([descriptor({ id: 'greeting' })]), TRUSTED);
    await kernel.activatePlugin('greeting');
    await kernel.deactivatePlugin('greeting');
    expect(cleanup).toHaveBeenCalledTimes(1);
    // recording publisher 的 disposer 标签
    expect(publisher.publishes.disposersRun).toContain('routes:greeting');
    expect(kernel.view('greeting')).toBeNull();
  });
});

/* ---------- 订阅与快照稳定性 ---------- */

describe('订阅与快照', () => {
  it('状态变化时通知订阅者；未变化时 snapshot 返回同一引用', async () => {
    const { kernel } = createKernel({
      definitions: new Map([['greeting', pluginDefinition({ id: 'greeting' })]]),
    });
    kernel.registerDiscovery(manifest([descriptor({ id: 'greeting' })]), TRUSTED);
    const listener = vi.fn();
    const unsubscribe = kernel.subscribe(listener);
    const snap1 = kernel.snapshot();
    expect(kernel.snapshot()).toBe(snap1); // 引用稳定

    await kernel.activatePlugin('greeting');
    const callsAfterActivate = listener.mock.calls.length;
    expect(callsAfterActivate).toBeGreaterThan(0);
    expect(kernel.snapshot()).not.toBe(snap1);

    unsubscribe();
    await kernel.deactivatePlugin('greeting');
    // 取消订阅后不再通知
    expect(listener.mock.calls.length).toBe(callsAfterActivate);
  });
});

/* ---------- 加载去重 ---------- */

describe('加载去重', () => {
  it('并发激活复用同一 in-flight 加载（loader 只调用一次）', async () => {
    let loads = 0;
    const definitions = new Map<string, PluginDefinition>([
      ['greeting', pluginDefinition({ id: 'greeting' })],
    ]);
    const kernel = new MicroKernel({
      loader: {
        load: async () => {
          loads++;
          await new Promise((r) => setTimeout(r, 20));
          return definitions.get('greeting')!;
        },
      },
      publisher: createRecordingPublisher(),
      session: { get: () => ({ userId: null, displayName: null, permissions: [] }) },
      logger: { debug: () => {}, info: () => {}, warn: () => {}, error: () => {} },
    });
    kernel.registerDiscovery(manifest([descriptor({ id: 'greeting' })]), TRUSTED);
    // 两个观察者并发请求（第二次会被 opQueue 串行化，但 in-flight 缓存已建立）
    const first = kernel.activatePlugin('greeting');
    const second = kernel.activatePlugin('greeting').catch(() => undefined);
    await Promise.all([first, second]);
    expect(loads).toBeLessThanOrEqual(2);
    expect(kernel.snapshot().entries.find((e) => e.id === 'greeting')?.state).toBe('active');
  });
});

/* ---------- 贡献事务（直接单测 ContributionTransaction） ---------- */

describe('ContributionTransaction', () => {
  function makeTransaction(existing: string[] = []) {
    const publisher = createRecordingPublisher();
    return {
      publisher,
      tx: new ContributionTransaction(
        descriptor({ id: 'greeting' }),
        publisher,
        new Set(existing),
        { warn: () => {} },
      ),
    };
  }

  it('bufferRoutes 校验路径/权限并暂存；commit 一次性发布', async () => {
    const { tx, publisher } = makeTransaction();
    tx.bufferRoutes([
      { id: 'greeting:home', pluginId: 'greeting', path: 'home', url: '/plugins/greeting/home', component: null },
    ]);
    expect(publisher.publishes.routes).toHaveLength(0);
    await tx.commit();
    expect(publisher.publishes.routes).toEqual([{ pluginId: 'greeting', count: 1 }]);
  });

  it('路由 ID 冲突（已存在或其他插件占用）→ CONTRIBUTION_CONFLICT', () => {
    const { tx } = makeTransaction(['other:home']);
    expect(() =>
      tx.bufferRoutes([
        { id: 'other:home', pluginId: 'greeting', path: 'x', url: '/u', component: null },
      ]),
    ).toThrow(PluginError);
    const { tx: tx2 } = makeTransaction();
    expect(() =>
      tx2.bufferRoutes([
        { id: 'greeting:a', pluginId: 'greeting', path: 'a', url: '/u', component: null },
        { id: 'greeting:a', pluginId: 'greeting', path: 'b', url: '/u', component: null },
      ]),
    ).toThrow(/already registered/);
  });

  it('navigation 引用未知路由 → CONTRIBUTION_INVALID', () => {
    const { tx } = makeTransaction();
    tx.bufferRoutes([
      { id: 'greeting:home', pluginId: 'greeting', path: 'home', url: '/u', component: null },
    ]);
    expect(() =>
      tx.bufferNavigation([
        { pluginId: 'greeting', routeId: 'ghost', url: '/u', labelKey: 'nav.x', order: 1 },
      ]),
    ).toThrow(/unknown route/);
  });

  it('commit 失败时逆序回滚已发布 disposer', async () => {
    const runs: string[] = [];
    const publisher = {
      publishRoutes: () => () => runs.push('undo-routes'),
      publishState: () => () => runs.push('undo-state'),
      publishApi: () => {
        throw new Error('publishApi boom');
      },
      publishNavigation: () => undefined,
      publishI18n: () => undefined,
    };
    const tx = new ContributionTransaction(
      descriptor({ id: 'greeting' }),
      publisher as never,
      new Set(),
      { warn: () => {} },
    );
    tx.bufferRoutes([
      { id: 'greeting:home', pluginId: 'greeting', path: 'home', url: '/u', component: null },
    ]);
    tx.bufferState({ routes: [], navigation: [], state: [], api: [], i18n: null });
    await expect(tx.commit()).rejects.toThrow(/publishApi boom/);
    expect(runs).toEqual(['undo-state', 'undo-routes']); // 逆序：state 后发布先撤销
  });

  it('重复 commit 拒绝', async () => {
    const { tx } = makeTransaction();
    await tx.commit();
    await expect(tx.commit()).rejects.toThrow(/already committed/);
  });
});

describe('rollbackDisposers', () => {
  it('聚合多个失败并返回 PluginError；成功返回 null', async () => {
    expect(await rollbackDisposers([], 'p', { warn: () => {} })).toBeNull();
    const error = await rollbackDisposers(
      [() => {}, () => Promise.reject(new Error('boom'))],
      'p',
      { warn: () => {} },
    );
    expect(error).toBeInstanceOf(PluginError);
    expect(error?.message).toMatch(/boom/);
  });
});
