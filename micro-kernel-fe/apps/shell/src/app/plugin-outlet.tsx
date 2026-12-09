/**
 * PluginOutlet：根据当前 active 插件贡献渲染内部相对路由。
 * 每个插件独立 ErrorBoundary/Suspense；路径变化重置边界。
 * 未知插件（未注册/已停用）显示不可用页；无权限显示 403。
 */

import React, { Suspense, useMemo, useSyncExternalStore } from 'react';
import { useLocation, useParams, useRoutes, Navigate, type RouteObject } from 'react-router';
import type { MicroKernel } from '@micro-kernel-fe/kernel';
import type { ResolvedRoute } from '@micro-kernel-fe/contracts';
import { PluginErrorBoundary, PluginLoadingState } from '@micro-kernel-fe/ui';
import { PluginUnavailablePage, ForbiddenPage, PluginNotFoundPage } from '../pages/shell-pages.js';

export interface PluginOutletProps {
  kernel: MicroKernel;
  /** 会话权限检查。 */
  hasPermission: (permission: string) => boolean;
}

export function PluginOutlet(props: PluginOutletProps): React.ReactNode {
  // Hooks 无条件调用（顺序固定）
  const params = useParams();
  const pluginId = params['pluginId'] ?? '';
  const kernel = props.kernel;
  useSyncExternalStore(
    (listener) => kernel.subscribe(listener),
    () => kernel.snapshot(),
    () => kernel.snapshot(),
  );

  const view = kernel.view(pluginId);
  if (!view) {
    // 未注册、加载失败或已停用
    return <PluginUnavailablePage pluginId={pluginId} />;
  }
  return <PluginRoutes pluginId={pluginId} kernel={kernel} hasPermission={props.hasPermission} />;
}

function PluginRoutes(props: PluginOutletProps & { pluginId: string }): React.ReactNode {
  const location = useLocation();
  const view = props.kernel.view(props.pluginId)!;

  // view 引用由 kernel 在激活时固定（viewRoutes 数组不变），作为稳定依赖
  const routes = useMemo<RouteObject[]>(() => {
    const objects: RouteObject[] = [];
    let firstPath: string | null = null;
    for (const route of view.routes) {
      const component = route.component as React.ComponentType | null;
      if (component === null || component === undefined) continue;
      // 权限检查在 element 内执行（而非路由匹配前过滤），区分 403 与 404
      const element =
        route.permission !== undefined && !props.hasPermission(route.permission)
          ? React.createElement(ForbiddenPage)
          : React.createElement(component);
      if (firstPath === null && route.permission === undefined) {
        firstPath = route.path;
      }
      objects.push({ path: route.path, element });
    }
    if (objects.length > 0 && firstPath !== null) {
      // index 重定向到插件第一个可访问路由（相对路径，保持在插件命名空间内）
      objects.unshift({ index: true, element: <Navigate to={firstPath} replace /> });
    }
    return objects;
  }, [view, props.hasPermission]);

  // useRoutes 必须无条件调用（空数组返回 null）
  const rendered = useRoutes(routes);

  if (rendered === null) {
    // 路径不存在（路由未匹配），而非无权限
    return <PluginNotFoundPage pluginId={props.pluginId} />;
  }

  return (
    <PluginErrorBoundary pluginId={props.pluginId} resetToken={location.pathname}>
      <Suspense fallback={<PluginLoadingState pluginId={props.pluginId} />}>
        {rendered}
      </Suspense>
    </PluginErrorBoundary>
  );
}
