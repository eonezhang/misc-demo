/**
 * Shell 页面：首页、404、403、插件不可用。
 */

import React from 'react';
import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import { AppFrame } from '@micro-kernel-fe/ui';

export function HomePage(): React.ReactNode {
  const { t } = useTranslation();
  return (
    <AppFrame pluginId="shell-home">
      <h1 data-testid="shell-home" className="text-2xl font-bold mb-2">
        {t('shell.brand')}
      </h1>
      <p className="text-sm text-neutral-600">
        {t('shell.home')}
      </p>
    </AppFrame>
  );
}

export function NotFoundPage(): React.ReactNode {
  const { t } = useTranslation();
  return (
    <AppFrame pluginId="shell-404">
      <h1 data-testid="not-found" className="text-xl font-bold">
        404 — {t('shell.notFound')}
      </h1>
      <Link to="/" className="text-blue-600 underline">
        {t('shell.home')}
      </Link>
    </AppFrame>
  );
}

export function ForbiddenPage(): React.ReactNode {
  const { t } = useTranslation();
  return (
    <AppFrame pluginId="shell-403">
      <h1 data-testid="forbidden" className="text-xl font-bold">
        403 — {t('shell.forbidden')}
      </h1>
    </AppFrame>
  );
}

export function PluginUnavailablePage(props: { pluginId: string }): React.ReactNode {
  const { t } = useTranslation();
  return (
    <AppFrame pluginId={`unavailable-${props.pluginId}`}>
      <h1 data-testid={`plugin-unavailable-${props.pluginId}`} className="text-xl font-bold">
        {t('shell.pluginUnavailable')}
      </h1>
      <p className="text-sm text-neutral-600 font-mono">plugin: {props.pluginId}</p>
    </AppFrame>
  );
}

/** 插件内路径不存在（路由未匹配到任何插件贡献的路由）。 */
export function PluginNotFoundPage(props: { pluginId: string }): React.ReactNode {
  const { t } = useTranslation();
  return (
    <AppFrame pluginId={`not-found-${props.pluginId}`}>
      <h1 data-testid={`plugin-not-found-${props.pluginId}`} className="text-xl font-bold">
        404 — {t('shell.notFound')}
      </h1>
      <p className="text-sm text-neutral-600 font-mono">plugin: {props.pluginId}</p>
    </AppFrame>
  );
}
