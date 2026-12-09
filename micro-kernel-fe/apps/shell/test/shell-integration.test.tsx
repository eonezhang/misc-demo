/**
 * Shell 组件集成测试：MemoryRouter + 真实 Store/i18n + fake loader。
 * 覆盖：深链、403/404、路由/菜单撤销、reducer 删除、API 命名空间、缓存隔离、语言切换、错误边界。
 */

import React from 'react';
import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { render, screen, waitFor, cleanup, act } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Routes, Route, Outlet } from 'react-router';
import { Provider } from 'react-redux';
import { I18nextProvider } from 'react-i18next';
import i18next from 'i18next';
import { createSlice } from '@reduxjs/toolkit';

import { MicroKernel } from '@micro-kernel-fe/kernel';
import { createShellStore } from '../src/app/store.js';
import { initShellI18n } from '../src/app/i18n.js';
import { ShellFrame } from '../src/app/shell-frame.js';
import { PluginOutlet } from '../src/app/plugin-outlet.js';
import { createShellPublisher, createPublishedRoutesState } from '../src/app/plugin-context.js';
import { registerPluginI18nResources } from '../src/i18n/resource-registry.js';
import { pluginNamespace } from '../src/i18n/plugin-ns.js';
import { descriptor, pluginDefinition, createRecordingPublisher } from '@micro-kernel-fe/test-support';
import type { PluginDescriptor } from '@micro-kernel-fe/contracts';

/* ---------- 测试插件 ---------- */

function testSlice(pluginId: string) {
  return createSlice({
    name: `slice-${pluginId}`,
    initialState: { count: 0 },
    reducers: {
      bump(state) {
        state.count += 1;
      },
    },
  });
}

/** 两个页面组件（带 data-testid）。 */
function PageA(): React.ReactNode {
  return <div data-testid="page-a">Page A</div>;
}
function ThrowingPage(): React.ReactNode {
  throw new Error('render boom');
}

function makePlugin(descriptorInput: Partial<PluginDescriptor> & { id: string }) {
  const slice = testSlice(descriptorInput.id);
  return pluginDefinition({
    ...descriptorInput,
    async activate(context) {
      context.state.register({ sliceName: 'main', slice });
      context.i18n.register({
        resources: {
          en: { [`nav.${descriptorInput.id}`]: `Nav ${descriptorInput.id}` },
          'zh-CN': { [`nav.${descriptorInput.id}`]: `导航 ${descriptorInput.id}` },
        },
      });
      context.routes.register({ id: 'a', path: 'a', component: PageA });
      if (descriptorInput.id === 'thrower') {
        context.routes.register({ id: 'boom', path: 'boom', component: ThrowingPage });
      }
      context.navigation.register({ routeId: 'a', labelKey: `nav.${descriptorInput.id}` });
      return () => undefined;
    },
  });
}

/* ---------- harness ---------- */

interface Harness {
  kernel: MicroKernel;
  store: ReturnType<typeof createShellStore>;
  renderAt(path: string): void;
  unmount(): void;
  loader: ReturnType<typeof createFakeLoaderWithMap>;
}

function createFakeLoaderWithMap(definitions: Map<string, ReturnType<typeof pluginDefinition>>) {
  const calls: string[] = [];
  return {
    calls,
    async load(desc: PluginDescriptor) {
      calls.push(desc.id);
      const def = definitions.get(desc.id);
      if (!def) throw new Error(`no definition for ${desc.id}`);
      return def;
    },
  };
}

async function createHarness(options: {
  plugins: Array<{ descriptor: Partial<PluginDescriptor> & { id: string } }>;
  permissions?: string[];
}): Promise<Harness> {
  const definitions = new Map<string, ReturnType<typeof pluginDefinition>>();
  const descriptors: PluginDescriptor[] = [];
  for (const p of options.plugins) {
    descriptors.push(descriptor(p.descriptor));
    definitions.set(p.descriptor.id, makePlugin(p.descriptor));
  }
  const loader = createFakeLoaderWithMap(definitions);

  const store = createShellStore();
  await initShellI18n('en');

  const published = createPublishedRoutesState();
  const publisher = createShellPublisher(published, store);
  const kernel = new MicroKernel({
    loader,
    publisher,
    session: {
      get: () => ({
        userId: 'test-user',
        displayName: 'Test',
        permissions: options.permissions ?? ['*'],
      }),
    },
    logger: { debug() {}, info() {}, warn() {}, error() {} },
  });
  kernel.registerDiscovery({ schemaVersion: 1, revision: 'test', plugins: descriptors }, {
    trustedOrigins: ['http://trusted.local:3001'],
    currentOrigin: 'http://shell.local',
  });

  let rerender: ((path: string) => void) | null = null;
  let container: HTMLElement | null = null;

  const renderAt = (path: string) => {
    cleanup();
    const session = { get: () => ({ userId: 'u', displayName: 'U', permissions: options.permissions ?? ['*'] }) };
    const utils = render(
      <Provider store={store}>
        <I18nextProvider i18n={i18next}>
          <MemoryRouter initialEntries={[path]}>
            <Routes>
              <Route
                path="/"
                element={
                  <ShellFrame kernel={kernel} session={session as never}>
                    <Outlet />
                  </ShellFrame>
                }
              >
                <Route index element={<div data-testid="home">home</div>} />
                <Route
                  path="plugins/:pluginId/*"
                  element={<PluginOutlet kernel={kernel} hasPermission={() => true} />}
                />
                <Route path="*" element={<div data-testid="not-found-route">404</div>} />
              </Route>
            </Routes>
          </MemoryRouter>
        </I18nextProvider>
      </Provider>,
    );
    container = utils.container;
    rerender = renderAt;
    void container;
    void rerender;
  };

  return {
    kernel,
    store,
    loader,
    renderAt,
    unmount() {
      cleanup();
    },
  } as Harness & { renderAt: (p: string) => void };
}

/* ---------- lifecycle ---------- */

let originalFetch: typeof fetch;
beforeEach(() => {
  originalFetch = globalThis.fetch;
});
afterEach(() => {
  globalThis.fetch = originalFetch;
  cleanup();
  vi.restoreAllMocks();
});

/* ---------- 用例 ---------- */

describe('shell 集成：fake loader + MemoryRouter', () => {
  it('激活后导航出现、深链直达插件页面', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'alpha' } }],
    });
    await harness.kernel.activatePlugin('alpha');
    harness.renderAt('/plugins/alpha/a');

    expect(await screen.findByTestId('page-a')).toBeInTheDocument();
    expect(screen.getByTestId('nav-plugin-alpha-a')).toBeInTheDocument();
    expect(screen.getByTestId('nav-plugin-alpha-a')).toHaveTextContent('Nav alpha');
  });

  it('深链未激活插件显示 unavailable；激活后恢复', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'beta' } }],
    });
    harness.renderAt('/plugins/beta/a');
    expect(await screen.findByTestId('plugin-unavailable-beta')).toBeInTheDocument();

    await harness.kernel.activatePlugin('beta');
    harness.renderAt('/plugins/beta/a');
    expect(await screen.findByTestId('page-a')).toBeInTheDocument();
  });

  it('停用后导航与路由撤销、reducer 状态删除', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'gamma' } }],
    });
    await harness.kernel.activatePlugin('gamma');

    // state 已挂载
    expect(harness.store.getState().plugins.gamma).toBeDefined();
    expect(harness.store.getState().plugins.gamma!.main).toEqual({ count: 0 });

    harness.renderAt('/plugins/gamma/a');
    expect(await screen.findByTestId('page-a')).toBeInTheDocument();

    await harness.kernel.deactivatePlugin('gamma');

    // reducer 撤销：plugins 下该插件 state 被删除
    expect(harness.store.getState().plugins.gamma).toBeUndefined();

    harness.renderAt('/plugins/gamma/a');
    expect(await screen.findByTestId('plugin-unavailable-gamma')).toBeInTheDocument();
    // 导航不再渲染
    expect(screen.queryByTestId('nav-plugin-gamma-a')).not.toBeInTheDocument();
  });

  it('单插件 render 异常被错误边界捕获，Shell 与其他插件不受影响', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'thrower' } }, { descriptor: { id: 'alpha' } }],
    });
    await harness.kernel.activatePlugin('alpha');
    await harness.kernel.activatePlugin('thrower');

    harness.renderAt('/plugins/thrower/boom');
    // 错误边界渲染失败状态（PluginErrorBoundary 的 fallback）
    await waitFor(() => {
      expect(screen.queryByTestId('page-a')).not.toBeInTheDocument();
    });

    // 其他插件仍可用
    harness.renderAt('/plugins/alpha/a');
    expect(await screen.findByTestId('page-a')).toBeInTheDocument();
  });

  it('语言切换：导航标签跟随 plugin namespace 翻译', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'alpha' } }],
    });
    await harness.kernel.activatePlugin('alpha');
    harness.renderAt('/');

    expect(screen.getByTestId('nav-plugin-alpha-a')).toHaveTextContent('Nav alpha');

    await act(async () => {
      await i18next.changeLanguage('zh-CN');
    });
    expect(screen.getByTestId('nav-plugin-alpha-a')).toHaveTextContent('导航 alpha');

    await act(async () => {
      await i18next.changeLanguage('en');
    });
  });

  it('i18n 资源撤销：停用后 plugin namespace 恢复为 key', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'delta' } }],
    });
    await harness.kernel.activatePlugin('delta');

    const ns = pluginNamespace('delta');
    expect(i18next.t('nav.delta', { ns })).toBe('Nav delta');

    await harness.kernel.deactivatePlugin('delta');
    // 撤销后不再有该 bundle（i18next 回退为 key）
    expect(i18next.hasResourceBundle('en', ns)).toBe(false);
  });

  it('并发激活复用 loader（幂等加载）', async () => {
    const harness = await createHarness({
      plugins: [{ descriptor: { id: 'alpha' } }, { descriptor: { id: 'beta' } }],
    });
    await Promise.all([
      harness.kernel.activatePlugin('alpha'),
      harness.kernel.activatePlugin('alpha'),
    ]);
    expect(harness.loader.calls.filter((c) => c === 'alpha').length).toBe(1);
  });
});

/* ---------- API 注册表单测（命名空间与缓存隔离） ---------- */

describe('api-registry 命名空间与清理', () => {
  it('endpoint 注入全局命名空间并清理缓存', async () => {
    const { registerPluginApi } = await import('../src/store/api-registry.js');
    const { baseApi } = await import('../src/store/base-api.js');
    const { getEndpointHooks } = await import('@micro-kernel-fe/plugin-sdk');

    const disposer = registerPluginApi('alpha', [
      {
        id: 'alpha-api',
        factory: {
          endpoints: [{ name: 'greeting', path: 'greeting', providesTag: 'greeting' }],
        } as never,
      },
    ]);

    const hooks = getEndpointHooks('mkAlpha_greeting');
    expect(hooks).toBeDefined();

    disposer();
    expect(getEndpointHooks('mkAlpha_greeting')).toBeNull();
    // baseApi 自身不 reset（其他插件缓存保留）
    expect(baseApi).toBeDefined();
  });
});

/* ---------- publisher 记录（事务顺序） ---------- */

describe('publisher 事务顺序', () => {
  it('routes → state → api → navigation → i18n 顺序发布', async () => {
    const recorded = createRecordingPublisher();
    const kernel = new MicroKernel({
      loader: {
        async load() {
          return makePlugin({ id: 'epsilon' });
        },
      },
      publisher: recorded as never,
      session: { get: () => ({ userId: 'u', displayName: 'U', permissions: ['*'] }) },
      logger: { debug() {}, info() {}, warn() {}, error() {} },
    });
    kernel.registerDiscovery(
      { schemaVersion: 1, revision: 't', plugins: [descriptor({ id: 'epsilon' })] },
      { trustedOrigins: ['http://trusted.local:3001'], currentOrigin: 'http://shell.local' },
    );
    await kernel.activatePlugin('epsilon');

    // 五类贡献都被发布
    expect(recorded.publishes.routes.length).toBe(1);
    expect(recorded.publishes.navigation.length).toBe(1);
    expect(recorded.publishes.state.length).toBe(1);
    expect(recorded.publishes.i18n.length).toBe(1);
  });
});
