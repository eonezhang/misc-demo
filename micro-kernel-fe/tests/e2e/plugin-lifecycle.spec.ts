/**
 * E2E：真实生产 Remote 运行时加载 + 生命周期贡献。
 * 前置：build:all 完成；webServer 启动三个 preview 服务。
 */

import { test, expect } from '@playwright/test';

test.describe('plugin lifecycle', () => {
  test('Shell 启动后加载两个真实 Remote 并贡献导航菜单', async ({ page }) => {
    await page.goto('/');

    // Shell 可用（未被插件失败阻断）
    await expect(page.getByTestId('shell-home')).toBeVisible();

    // greeting 与 dependent 的导航均出现（i18n 资源已生效）
    await expect(page.getByTestId('nav-plugin-greeting-root')).toBeVisible();
    await expect(page.getByTestId('nav-plugin-dependent-panel')).toBeVisible();
  });

  test('深链直接进入插件路由（刷新场景）', async ({ page }) => {
    await page.goto('/plugins/greeting/home');
    await expect(page.getByTestId('greeting-title')).toBeVisible();
  });

  test('未知插件路由显示不可用页', async ({ page }) => {
    await page.goto('/plugins/unknown-plugin/anything');
    await expect(page.getByTestId('plugin-unavailable-unknown-plugin')).toBeVisible();
  });

  test('未知路径显示 404', async ({ page }) => {
    await page.goto('/no-such-path');
    await expect(page.getByTestId('not-found')).toBeVisible();
  });
});
