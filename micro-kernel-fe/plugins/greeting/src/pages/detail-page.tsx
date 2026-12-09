/**
 * Greeting 详情页（嵌套路由演示：detail/:name）。
 */

import React from 'react';
import { Link, useParams } from 'react-router';
import { usePluginTranslation } from '@micro-kernel-fe/plugin-sdk';
import { AppFrame } from '@micro-kernel-fe/ui';

export function GreetingDetailPage(): React.ReactNode {
  const { t } = usePluginTranslation('greeting');
  const params = useParams();
  const name = params['name'] ?? 'World';

  return (
    <AppFrame pluginId="greeting">
      <div data-testid="greeting-detail-root" className="space-y-3">
        <h1 data-testid="greeting-detail-title" className="text-xl font-bold">
          {t('greeting.detail.title', { name })}
        </h1>
        <Link to="../home" data-testid="greeting-detail-back" className="text-blue-600 underline">
          {t('greeting.detail.back')}
        </Link>
      </div>
    </AppFrame>
  );
}
