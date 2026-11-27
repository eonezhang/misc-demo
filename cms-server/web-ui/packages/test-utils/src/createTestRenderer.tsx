import type { EnhancedStore } from '@reduxjs/toolkit';
import {
  cleanup,
  render,
  renderHook,
  type RenderHookOptions,
  type RenderHookResult,
  type RenderOptions,
  type RenderResult,
} from '@testing-library/react';
import userEvent, { type UserEvent } from '@testing-library/user-event';
import {
  createContext,
  useContext,
  type ComponentType,
  type PropsWithChildren,
  type ReactElement,
  type ReactNode,
} from 'react';
import { Provider } from 'react-redux';
import {
  RouterProvider,
  type ActionFunction,
  type LoaderFunction,
  type RouteObject,
} from 'react-router-dom';
import { afterEach } from 'vitest';
import {
  buildMemoryDataRouter,
  composeWrappers,
  isDataRouterConfig,
  renderDeclarativeRouter,
  type MemoryDataRouter,
  type RouterRenderConfig,
} from './renderWithRouter';

export interface TestRendererConfig<State, Store extends EnhancedStore<State>> {
  /** 每个测试用例创建隔离 Store 实例的工厂函数 */
  makeStore: (preloadedState?: Partial<State>) => Store;
  /** 可选的应用级默认 Wrapper（例如全局 ThemeProvider 或 ErrorBoundary） */
  defaultWrapper?: ComponentType<PropsWithChildren>;
  /** 每个测试结束时清理 Store（例如重置 RTK Query 缓存与订阅定时器） */
  onStoreCleanup?: (store: Store) => void;
}

export interface ProviderRouterOptions<State, Store extends EnhancedStore<State>>
  extends Omit<RouterRenderConfig, 'routes'> {
  /** 预加载 Redux 状态 */
  preloadedState?: Partial<State>;
  /** 显式传入已创建的 store（不传则自动调用 makeStore(preloadedState)） */
  store?: Store;
  /** 是否包裹 Router，默认 true */
  withRouter?: boolean;
  /** Data Router 路由表，支持传入接收当前测试 store 的工厂函数 */
  routes?: RouteObject[] | ((store: Store) => RouteObject[]);
  /** Data Router 单路由工厂型 loader，可访问当前测试 store */
  createLoader?: (store: Store) => LoaderFunction;
  /** Data Router 单路由工厂型 action，可访问当前测试 store */
  createAction?: (store: Store) => ActionFunction;
  wrapper?: ComponentType<PropsWithChildren>;
}

export type RenderWithProvidersOptions<State, Store extends EnhancedStore<State>> =
  ProviderRouterOptions<State, Store> & Omit<RenderOptions, 'wrapper'>;

export interface RenderWithProvidersResult<Store> extends RenderResult {
  store: Store;
  user: UserEvent;
  router?: MemoryDataRouter;
}

export type RenderHookWithProvidersOptions<State, Store extends EnhancedStore<State>, Props> =
  ProviderRouterOptions<State, Store> & Omit<RenderHookOptions<Props>, 'wrapper'>;

export interface RenderHookWithProvidersResult<Result, Props, Store>
  extends RenderHookResult<Result, Props> {
  store: Store;
  router?: MemoryDataRouter;
}

const HookSlotContext = createContext<ReactNode>(null);

function HookSlotElement() {
  return useContext(HookSlotContext);
}

/**
 * 为具有独立 Redux Store 的子包创建强类型的 `renderWithProviders` 与 `renderHookWithProviders`。
 * 支持 Declarative Router、Data Router（loader/action/ErrorBoundary）及 RTK Query。
 */
export function createTestRenderer<State, Store extends EnhancedStore<State>>(
  config: TestRendererConfig<State, Store>
) {
  const { makeStore, defaultWrapper: DefaultWrapper, onStoreCleanup } = config;
  const activeStores = new Set<Store>();

  if (onStoreCleanup && typeof afterEach === 'function') {
    afterEach(() => {
      // 先卸载组件树，再重置 RTK Query 缓存，避免已挂载组件在清理后重拉
      cleanup();
      for (const activeStore of activeStores) {
        onStoreCleanup(activeStore);
      }
      activeStores.clear();
    });
  }

  function resolveRouterOptions(
    store: Store,
    options: ProviderRouterOptions<State, Store>
  ): { routerConfig: RouterRenderConfig; overrideRoutes?: RouteObject[] } {
    const resolvedLoader = options.createLoader ? options.createLoader(store) : options.loader;
    const resolvedAction = options.createAction ? options.createAction(store) : options.action;
    const resolvedRoutes =
      typeof options.routes === 'function' ? options.routes(store) : options.routes;

    const routerConfig: RouterRenderConfig = {
      routerMode: options.routerMode,
      route: options.route,
      initialEntries: options.initialEntries,
      initialIndex: options.initialIndex,
      routePath: options.routePath,
      extraRoutes: options.extraRoutes,
      routes: resolvedRoutes,
      loader: resolvedLoader,
      action: resolvedAction,
      ErrorBoundary: options.ErrorBoundary,
      errorElement: options.errorElement,
      hydrateFallbackElement: options.hydrateFallbackElement,
      extraDataRoutes: options.extraDataRoutes,
      hydrationData: options.hydrationData,
    };

    return { routerConfig, overrideRoutes: resolvedRoutes };
  }

  function renderWithProviders(
    ui: ReactElement | null,
    options: RenderWithProvidersOptions<State, Store> = {}
  ): RenderWithProvidersResult<Store> {
    const {
      preloadedState,
      store: providedStore,
      withRouter = true,
      routerMode,
      route,
      initialEntries,
      initialIndex,
      routePath,
      extraRoutes,
      routes,
      loader,
      action,
      createLoader,
      createAction,
      ErrorBoundary,
      errorElement,
      hydrateFallbackElement,
      extraDataRoutes,
      hydrationData,
      wrapper: UserWrapper,
      ...renderOptions
    } = options;

    const store = providedStore ?? makeStore(preloadedState);
    activeStores.add(store);

    const user = userEvent.setup();
    const { routerConfig, overrideRoutes } = resolveRouterOptions(store, {
      routerMode,
      route,
      initialEntries,
      initialIndex,
      routePath,
      extraRoutes,
      routes,
      loader,
      action,
      createLoader,
      createAction,
      ErrorBoundary,
      errorElement,
      hydrateFallbackElement,
      extraDataRoutes,
      hydrationData,
    });

    function ReduxProviderWrapper({ children }: PropsWithChildren) {
      return <Provider store={store}>{children}</Provider>;
    }

    const Wrapper = composeWrappers(ReduxProviderWrapper, DefaultWrapper, UserWrapper);

    if (withRouter && (isDataRouterConfig(routerConfig) || overrideRoutes !== undefined)) {
      const router = buildMemoryDataRouter(ui, routerConfig, overrideRoutes);
      const result = render(<RouterProvider router={router} />, {
        wrapper: Wrapper,
        ...renderOptions,
      });
      return { ...result, store, user, router };
    }

    const target = withRouter ? renderDeclarativeRouter(ui, routerConfig) : ui;
    const result = render(target, {
      wrapper: Wrapper,
      ...renderOptions,
    });
    return { ...result, store, user };
  }

  function renderHookWithProviders<Result, Props = undefined>(
    hook: (initialProps: Props) => Result,
    options: RenderHookWithProvidersOptions<State, Store, Props> = {}
  ): RenderHookWithProvidersResult<Result, Props, Store> {
    const {
      preloadedState,
      store: providedStore,
      withRouter = true,
      routerMode,
      route,
      initialEntries,
      initialIndex,
      routePath,
      extraRoutes,
      routes,
      loader,
      action,
      createLoader,
      createAction,
      ErrorBoundary,
      errorElement,
      hydrateFallbackElement,
      extraDataRoutes,
      hydrationData,
      wrapper: UserWrapper,
      ...renderHookOptions
    } = options;

    const store = providedStore ?? makeStore(preloadedState);
    activeStores.add(store);

    const { routerConfig, overrideRoutes } = resolveRouterOptions(store, {
      routerMode,
      route,
      initialEntries,
      initialIndex,
      routePath,
      extraRoutes,
      routes,
      loader,
      action,
      createLoader,
      createAction,
      ErrorBoundary,
      errorElement,
      hydrateFallbackElement,
      extraDataRoutes,
      hydrationData,
    });

    const useDataRouter =
      withRouter && (isDataRouterConfig(routerConfig) || overrideRoutes !== undefined);
    const router = useDataRouter
      ? buildMemoryDataRouter(<HookSlotElement />, routerConfig, overrideRoutes)
      : undefined;

    function HookWrapper({ children }: PropsWithChildren) {
      const inner = UserWrapper ? <UserWrapper>{children}</UserWrapper> : children;
      const withDefaults = DefaultWrapper ? <DefaultWrapper>{inner}</DefaultWrapper> : inner;

      let content: ReactNode = withDefaults;
      if (router) {
        content = (
          <HookSlotContext.Provider value={withDefaults}>
            <RouterProvider router={router} />
          </HookSlotContext.Provider>
        );
      } else if (withRouter) {
        content = renderDeclarativeRouter(withDefaults, routerConfig);
      }

      return <Provider store={store}>{content}</Provider>;
    }

    const result = renderHook(hook, {
      wrapper: HookWrapper,
      ...renderHookOptions,
    });

    return router ? { ...result, store, router } : { ...result, store };
  }

  return {
    renderWithProviders,
    renderHookWithProviders,
  };
}
