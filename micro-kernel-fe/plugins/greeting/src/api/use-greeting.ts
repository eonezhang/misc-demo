/**
 * useGreetingQuery：插件内使用宿主注入的 RTK Query endpoint。
 * 全局名 mkGreeting_greeting 由 plugin-sdk/api 的命名规则派生；
 * 经 SDK 的 endpoint hooks 注册表获取（plugin-sdk 为 MF singleton）。
 */

import { globalEndpointName, getEndpointHooks } from '@micro-kernel-fe/plugin-sdk';
import type { GreetingResult } from './greeting-api.js';

export const GREETING_ENDPOINT = globalEndpointName('greeting', 'greeting');

/** 调用宿主注入的 greeting endpoint（无参数 query）。 */
export function useGreetingQuery(): { data?: GreetingResult; isLoading: boolean; error?: unknown } {
  const hooks = getEndpointHooks(GREETING_ENDPOINT);
  if (!hooks) {
    return { isLoading: false };
  }
  const result = hooks.useQuery(undefined);
  return {
    data: result.data as GreetingResult | undefined,
    isLoading: result.isLoading,
    error: result.error,
  };
}
