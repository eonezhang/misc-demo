/**
 * plugin-sdk 单测：命名映射、definePluginApi 校验、definePluginRoute、
 * createPluginSlice、endpoint hooks 注册表、definePlugin。
 */

import { describe, it, expect } from 'vitest';
import {
  definePlugin,
  globalEndpointName,
  globalTag,
  pluginApiBasePath,
  definePluginApi,
  registerEndpointHooks,
  getEndpointHooks,
  unregisterEndpointHooks,
  definePluginRoute,
  createPluginSlice,
  pluginStateKey,
  pluginNamespace,
  formatPluginDate,
  formatPluginNumber,
} from './index.js';

describe('api 命名映射', () => {
  it('globalEndpointName：mk<Pascal>_<local>，非法字符转下划线', () => {
    expect(globalEndpointName('greeting', 'greeting')).toBe('mkGreeting_greeting');
    expect(globalEndpointName('dependent-fixture', 'panel-data')).toBe('mkDependentFixture_panel_data');
  });

  it('globalTag / pluginApiBasePath 命名空间', () => {
    expect(globalTag('greeting', 'Greeting')).toBe('plugin:greeting:Greeting');
    expect(pluginApiBasePath('greeting')).toBe('/plugins/greeting');
  });

  it('definePluginApi 接受合法 bundle 并透传', () => {
    const bundle = definePluginApi({
      id: 'greeting-api',
      endpoints: [{ name: 'greeting', path: 'greeting', providesTag: 'Greeting' }],
    });
    expect(bundle.endpoints).toHaveLength(1);
    expect(bundle.endpoints[0]!.name).toBe('greeting');
  });

  it('definePluginApi 拒绝非法 id/名称/路径/TTL', () => {
    expect(() => definePluginApi({ id: 'Bad', endpoints: [] })).toThrow(/invalid plugin api bundle id/);
    expect(() =>
      definePluginApi({ id: 'ok', endpoints: [{ name: 'no-hyphen', path: 'x' }] }),
    ).toThrow(/invalid endpoint name/);
    expect(() =>
      definePluginApi({ id: 'ok', endpoints: [{ name: 'ok', path: '/abs' }] }),
    ).toThrow(/relative to plugin namespace/);
    expect(() =>
      definePluginApi({ id: 'ok', endpoints: [{ name: 'ok', path: 'a/../b' }] }),
    ).toThrow(/relative to plugin namespace/);
    expect(() =>
      definePluginApi({ id: 'ok', endpoints: [{ name: 'ok', path: 'x', keepUnusedDataFor: 600 }] }),
    ).toThrow(/keepUnusedDataFor too large/);
  });
});

describe('endpoint hooks 注册表', () => {
  it('注册、读取、未注册返回 null、撤销', () => {
    expect(getEndpointHooks('mkGreeting_greeting')).toBeNull();
    const hooks = {
      useQuery: () => ({ isLoading: false }),
      initiate: () => undefined,
    };
    registerEndpointHooks('mkGreeting_greeting', hooks);
    expect(getEndpointHooks('mkGreeting_greeting')).toBe(hooks);
    unregisterEndpointHooks('mkGreeting_greeting');
    expect(getEndpointHooks('mkGreeting_greeting')).toBeNull();
  });
});

describe('route/slice/i18n 辅助', () => {
  it('definePluginRoute 返回贡献对象', () => {
    const Component = () => null;
    const route = definePluginRoute({ id: 'home', path: 'home', component: Component });
    expect(route.id).toBe('home');
    expect(route.component).toBe(Component);
  });

  it('createPluginSlice：action type 带 plugin/ 前缀', () => {
    const slice = createPluginSlice<{ count: number }>({
      sliceName: 'counter',
      initialState: { count: 0 },
      reducers: {
        increment: (state) => {
          state.count += 1;
        },
      },
    });
    const increment = slice.actions.increment!;
    const next = slice.reducer({ count: 0 }, increment(undefined));
    expect(next.count).toBe(1);
    expect(increment(undefined).type).toBe('plugin/counter/increment');
    expect(slice.reducer(undefined, { type: '@@INIT' } as never)).toEqual({ count: 0 });
  });

  it('pluginStateKey / pluginNamespace', () => {
    expect(pluginStateKey('greeting', 'greetings')).toBe('greeting/greetings');
    expect(pluginNamespace('greeting')).toBe('plugin:greeting');
  });

  it('Intl 格式化：zh-CN 日期含年，en-US 数字分组', () => {
    const date = formatPluginDate(new Date('2026-01-05T00:00:00Z'), 'zh-CN', {
      year: 'numeric',
      month: 'long',
      day: 'numeric',
    });
    expect(date).toMatch(/年/);
    expect(formatPluginNumber(1234567.89, 'en-US')).toMatch(/1,234,567/);
  });
});

describe('definePlugin', () => {
  it('返回契约满足的 PluginDefinition', async () => {
    const definition = definePlugin({
      id: 'demo',
      version: '1.0.0',
      kernelApi: '^1.0.0',
      activate: () => {
        /* noop */
      },
    });
    expect(definition.id).toBe('demo');
    expect(typeof definition.activate).toBe('function');
    const cleanup = await definition.activate({
      pluginId: 'demo',
      kernelApi: '^1.0.0',
      signal: new AbortController().signal,
      session: { userId: null, displayName: null, permissions: [], hasPermission: () => false },
      logger: { debug: () => {}, info: () => {}, warn: () => {}, error: () => {} },
      routes: { register: () => {} },
      navigation: { register: () => {} },
      state: { register: () => {} },
      api: { register: () => {} },
      i18n: { register: () => {} },
    });
    expect(cleanup).toBeUndefined();
  });
});
