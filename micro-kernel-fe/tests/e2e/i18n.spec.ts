/**
 * E2E：i18n 语言切换与 Intl 格式。
 */

import { test, expect } from '@playwright/test';

test.describe('i18n', () => {
  test('默认英文渲染 + 中文切换 + 插件资源跟随', async ({ page }) => {
    await page.goto('/plugins/greeting/home');
    await expect(page.getByTestId('greeting-title')).toContainText('Hello, World!');

    // 切换语言为 zh-CN
    await page.getByLabel('Language').selectOption('zh-CN');

    await expect(page.getByTestId('greeting-title')).toContainText('你好，World！');
    await expect(page.getByTestId('greeting-submit')).toContainText('打个招呼');

    // 导航菜单同步切换
    await expect(page.getByTestId('nav-plugin-greeting-root')).toContainText('问候');

    // Intl 日期格式：zh-CN 的年月日格式
    const dateText = await page.getByTestId('greeting-date').textContent();
    expect(dateText).toMatch(/年|月|日/);
  });

  test('英文 Intl 日期格式', async ({ page }) => {
    await page.goto('/plugins/greeting/home');
    const dateText = await page.getByTestId('greeting-date').textContent();
    expect(dateText).toMatch(/(January|February|March|April|May|June|July|August|September|October|November|December)/);
  });
});
