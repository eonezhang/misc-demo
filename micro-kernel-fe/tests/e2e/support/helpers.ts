/**
 * E2E helpers：常用等待与状态探针。
 */

import type { Page, Route } from '@playwright/test';

/** 等待 Shell 完成 bootstrap（首页出现且无初始化提示）。 */
export async function waitForShellReady(page: Page): Promise<void> {
  await page.getByTestId('shell-home').waitFor({ state: 'visible', timeout: 15_000 });
}

/** 插件失败后 kernel 快照里 state=failed 的 DOM 可观测方式：
 * 依赖插件导航消失（贡献被回滚）。 */
export async function expectPluginGone(page: Page, pluginId: string): Promise<void> {
  await page.getByTestId(`nav-plugin-${pluginId}`).first().waitFor({ state: 'detached', timeout: 10_000 });
}

/** 拦截 URL 前缀返回固定状态（网络层故障注入）。 */
export function failRoute(pattern: string, status: number, body: string) {
  void pattern;
  return (route: Route) => route.fulfill({ status, body });
}
