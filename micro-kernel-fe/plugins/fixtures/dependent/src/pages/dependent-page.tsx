/**
 * Dependent 插件页面：展示依赖关系与 greeting 插件状态。
 */

import React from 'react';
import { usePluginTranslation } from '@micro-kernel-fe/plugin-sdk';
import { AppFrame } from '@micro-kernel-fe/ui';

export function DependentPage(): React.ReactNode {
  const { t } = usePluginTranslation('dependent');

  return (
    <AppFrame pluginId="dependent">
      <div data-testid="dependent-root" className="space-y-3">
        <h1 data-testid="dependent-title" className="text-xl font-bold">
          {t('dependent.title')}
        </h1>
        <p data-testid="dependent-description" className="text-sm text-gray-600">
          {t('dependent.description')}
        </p>
      </div>
    </AppFrame>
  );
}
