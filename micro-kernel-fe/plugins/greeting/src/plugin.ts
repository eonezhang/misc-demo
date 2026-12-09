/**
 * Greeting 插件定义：完整演示五类贡献。
 * 路由（含嵌套）、导航、Redux slice、RTK Query endpoint、中英文 i18n 资源。
 */

import { definePlugin } from '@micro-kernel-fe/plugin-sdk';
import { createGreetingSlice } from './state/greeting-slice.js';
import { greetingApi } from './api/greeting-api.js';
import { locales } from './locales/index.js';
import { GreetingPage } from './pages/greeting-page.js';
import { GreetingHistoryPage } from './pages/history-page.js';
import { GreetingDetailPage } from './pages/detail-page.js';
import './styles.css';

const PLUGIN_ID = 'greeting';
const PLUGIN_VERSION = '1.0.0';

export default definePlugin({
  id: PLUGIN_ID,
  version: PLUGIN_VERSION,
  kernelApi: '^1.0.0',
  async activate(context) {
    const slice = createGreetingSlice();
    context.state.register({ sliceName: 'greetings', slice });
    context.api.register({ id: 'greeting-api', factory: greetingApi });
    context.i18n.register({ resources: locales });

    context.routes.register({
      id: 'root',
      path: 'home',
      component: GreetingPage,
    });
    context.routes.register({
      id: 'history',
      path: 'history',
      component: GreetingHistoryPage,
    });
    context.routes.register({
      id: 'detail',
      path: 'detail/:name',
      component: GreetingDetailPage,
    });

    context.navigation.register({ routeId: 'root', labelKey: 'nav.greeting', order: 10 });
    context.navigation.register({ routeId: 'history', labelKey: 'nav.history', order: 20 });

    context.logger.info('greeting plugin activated');
    return () => {
      context.logger.info('greeting plugin deactivated');
    };
  },
});
