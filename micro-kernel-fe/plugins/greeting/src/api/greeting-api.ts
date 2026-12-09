/**
 * Greeting 插件 RTK Query endpoints。
 * 宿主注入全局名：mkGreeting_greeting（= globalEndpointName('greeting', 'greeting')）。
 */

import { definePluginApi } from '@micro-kernel-fe/plugin-sdk';

export interface GreetingResult {
  message: string;
  locale: string;
}

export const greetingApi = definePluginApi({
  id: 'greeting-api',
  endpoints: [
    {
      name: 'greeting',
      path: 'greeting',
      providesTag: 'greeting',
      keepUnusedDataFor: 60,
    },
  ],
});
