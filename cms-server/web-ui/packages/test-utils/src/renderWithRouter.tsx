import { render, type RenderOptions, type RenderResult } from '@testing-library/react';
import userEvent, { type UserEvent } from '@testing-library/user-event';
import { type ComponentType, type PropsWithChildren, type ReactElement, type ReactNode } from 'react';
import {
  createMemoryRouter,
  MemoryRouter,
  Route,
  RouterProvider,
  Routes,
  type ActionFunction,
  type InitialEntry,
  type LoaderFunction,
  type RouteObject,
} from 'react-router-dom';

export type RouterMode = 'declarative' | 'data';
export type MemoryDataRouter = ReturnType<typeof createMemoryRouter>;
export type RouterHydrationData = NonNullable<Parameters<typeof createMemoryRouter>[1]>['hydrationData'];

export interface RouterRenderConfig {
  /** 路由模式：'declarative' 使用 MemoryRouter；'data' 使用 createMemoryRouter + RouterProvider */
  routerMode?: RouterMode;
  /** 初始路径（当未传 initialEntries 时生效，默认 '/'） */
  route?: string;
  /** 初始历史栈，优先级高于 route */
  initialEntries?: InitialEntry[];
  /** 初始历史栈索引 */
  initialIndex?: number;
  /** 路由模式路径匹配规则，如 '/articles/:id/edit'，用于测试 useParams() */
  routePath?: string;
  /** declarative 模式下同级额外 <Route> 节点 */
  extraRoutes?: ReactNode;
  /** data 模式下完整路由表（用于嵌套布局、多路由跳转、父子 ErrorBoundary 等场景） */
  routes?: RouteObject[];
  /** data 模式下单路由快捷 loader */
  loader?: LoaderFunction;
  /** data 模式下单路由快捷 action */
  action?: ActionFunction;
  /** data 模式下单路由快捷 ErrorBoundary 组件 */
  ErrorBoundary?: ComponentType | null;
  /** data 模式下单路由快捷 errorElement */
  errorElement?: ReactNode;
  /** data 模式下单路由快捷 hydrateFallbackElement */
  hydrateFallbackElement?: ReactNode;
  /** data 模式下附加兄弟路由对象 */
  extraDataRoutes?: RouteObject[];
  /** data 模式下初始 hydrationData */
  hydrationData?: RouterHydrationData;
}

export interface RenderWithRouterOptions extends RouterRenderConfig, Omit<RenderOptions, 'wrapper'> {
  wrapper?: ComponentType<PropsWithChildren>;
}

export interface RenderWithRouterResult extends RenderResult {
  user: UserEvent;
  router?: MemoryDataRouter;
}

export function resolveInitialEntries(route?: string, initialEntries?: InitialEntry[]): InitialEntry[] {
  if (initialEntries && initialEntries.length > 0) {
    return initialEntries;
  }
  return [route ?? '/'];
}

export function isDataRouterConfig(config: RouterRenderConfig): boolean {
  return (
    config.routerMode === 'data' ||
    config.routes !== undefined ||
    config.loader !== undefined ||
    config.action !== undefined ||
    config.ErrorBoundary !== undefined ||
    config.errorElement !== undefined ||
    config.hydrateFallbackElement !== undefined ||
    config.extraDataRoutes !== undefined ||
    config.hydrationData !== undefined
  );
}

export function buildMemoryDataRouter(
  element: ReactNode,
  config: RouterRenderConfig,
  overrideRoutes?: RouteObject[]
): MemoryDataRouter {
  const entries = resolveInitialEntries(config.route, config.initialEntries);
  const routes =
    overrideRoutes ??
    config.routes ?? [
      {
        path: config.routePath ?? config.route ?? '/',
        element,
        loader: config.loader,
        action: config.action,
        ...(config.ErrorBoundary !== undefined ? { ErrorBoundary: config.ErrorBoundary } : {}),
        ...(config.errorElement !== undefined ? { errorElement: config.errorElement } : {}),
        ...(config.hydrateFallbackElement !== undefined
          ? { hydrateFallbackElement: config.hydrateFallbackElement }
          : {}),
      },
      ...(config.extraDataRoutes ?? []),
    ];

  return createMemoryRouter(routes, {
    initialEntries: entries,
    initialIndex: config.initialIndex,
    hydrationData: config.hydrationData,
  });
}

export function renderDeclarativeRouter(element: ReactNode, config: RouterRenderConfig): ReactElement {
  const entries = resolveInitialEntries(config.route, config.initialEntries);
  const content = config.routePath ? (
    <Routes>
      <Route path={config.routePath} element={element} />
      {config.extraRoutes}
    </Routes>
  ) : (
    element
  );

  return (
    <MemoryRouter initialEntries={entries} initialIndex={config.initialIndex}>
      {content}
    </MemoryRouter>
  );
}

export function composeWrappers(
  ...wrappers: Array<ComponentType<PropsWithChildren> | undefined>
): ComponentType<PropsWithChildren> {
  const active = wrappers.filter((w): w is ComponentType<PropsWithChildren> => Boolean(w));
  function ComposedWrapper({ children }: PropsWithChildren) {
    return active.reduceRight<ReactNode>((acc, Wrapper) => <Wrapper>{acc}</Wrapper>, children);
  }
  return ComposedWrapper;
}

/**
 * 仅包含 React Router 的独立 render 封装（不依赖 Redux），
 * 支持 Declarative（MemoryRouter）与 Data Router（createMemoryRouter）双模式。
 */
export function renderWithRouter(
  ui: ReactElement | null,
  options: RenderWithRouterOptions = {}
): RenderWithRouterResult {
  const {
    routerMode,
    route,
    initialEntries,
    initialIndex,
    routePath,
    extraRoutes,
    routes,
    loader,
    action,
    ErrorBoundary,
    errorElement,
    hydrateFallbackElement,
    extraDataRoutes,
    hydrationData,
    wrapper: UserWrapper,
    ...renderOptions
  } = options;

  const routerConfig: RouterRenderConfig = {
    routerMode,
    route,
    initialEntries,
    initialIndex,
    routePath,
    extraRoutes,
    routes,
    loader,
    action,
    ErrorBoundary,
    errorElement,
    hydrateFallbackElement,
    extraDataRoutes,
    hydrationData,
  };

  const user = userEvent.setup();

  if (isDataRouterConfig(routerConfig)) {
    const router = buildMemoryDataRouter(ui, routerConfig);
    const Wrapper = composeWrappers(UserWrapper);
    const result = render(<RouterProvider router={router} />, {
      wrapper: Wrapper,
      ...renderOptions,
    });
    return { ...result, user, router };
  }

  const Wrapper = composeWrappers(UserWrapper);
  const result = render(renderDeclarativeRouter(ui, routerConfig), {
    wrapper: Wrapper,
    ...renderOptions,
  });
  return { ...result, user };
}
