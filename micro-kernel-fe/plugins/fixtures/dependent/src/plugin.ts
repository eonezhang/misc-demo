/**
 * Dependent fixture 插件：依赖 greeting（清单声明 dependencies）。
 * 用于 E2E 验证多插件顺序、依赖阻止停用与故障隔离。
 */

import { definePlugin } from '@micro-kernel-fe/plugin-sdk';
import { DependentPage } from './pages/dependent-page.js';

const PLUGIN_ID = 'dependent';
const PLUGIN_VERSION = '0.1.0';

export default definePlugin({
  id: PLUGIN_ID,
  version: PLUGIN_VERSION,
  kernelApi: '^1.0.0',
  async activate(context) {
    context.routes.register({
      id: 'panel',
      path: 'panel',
      component: DependentPage,
    });
    context.navigation.register({ routeId: 'panel', labelKey: 'nav.dependent', order: 30 });

    context.i18n.register({
      resources: {
        en: {
          'nav.dependent': 'Dependent Panel',
          'dependent.title': 'Dependent Plugin Panel',
          'dependent.description': 'This plugin depends on the greeting plugin.',
          'dependent.greetingDep': 'Greeting plugin state: {{state}}',
        },
        'zh-CN': {
          'nav.dependent': '依赖面板',
          'dependent.title': '依赖插件面板',
          'dependent.description': '本插件依赖 greeting 插件。',
          'dependent.greetingDep': 'greeting 插件状态：{{state}}',
        },
      },
    });

    context.logger.info('dependent plugin activated');
    return () => {
      context.logger.info('dependent plugin deactivated');
    };
  },
});
