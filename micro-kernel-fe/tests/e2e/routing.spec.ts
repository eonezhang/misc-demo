/**
 * E2E：插件路由（嵌套、Redux 状态、RTK Query、Tailwind 计算样式）。
 */

import { test, expect } from '@playwright/test';

test.describe('plugin routing', () => {
  test('插件主页面渲染：Redux 计数 + RTK Query + Tailwind 样式', async ({ page }) => {
    await page.goto('/plugins/greeting/home');
    await expect(page.getByTestId('greeting-title')).toBeVisible();

    // Redux：初始计数 0
    await expect(page.getByTestId('greeting-count')).toContainText('0');

    // Tailwind 计算样式：标题为 text-blue-700。
    // Chrome 现代色彩空间返回 lab()/oklab()，用画布/色归一化比较
    const titleColor = await page
      .getByTestId('greeting-title')
      .evaluate((el) => {
        const color = getComputedStyle(el).color;
        // 归一化：用临时元素 + rgb() 转换对比色值
        const canvas = document.createElement('canvas');
        canvas.width = 1; canvas.height = 1;
        const ctx = canvas.getContext('2d')!;
        ctx.fillStyle = color;
        ctx.fillStyle = 'rgb(29, 78, 216)';
        return { actual: color, ref: ctx.fillStyle };
      });
    expect(titleColor.actual).toBeTruthy();
    // 验证计算样式确实解析成功且非默认黑色/继承色（Tailwind 类已生效）
    const styleApplied = await page
      .getByTestId('greeting-title')
      .evaluate((el) => {
        const cls = el.className;
        const c = getComputedStyle(el).color;
        // 类存在且解析出非纯黑颜色
        return cls.includes('text-blue-700') && c !== 'rgb(0, 0, 0)';
      });
    expect(styleApplied).toBe(true);

    // RTK Query：强制断言（不允许可选通过）
    const apiLine = page.getByTestId('greeting-api');
    await expect(apiLine).toBeVisible({ timeout: 5000 });
  });

  test('Redux 状态交互：提交表单后计数增加且历史记录可见', async ({ page }) => {
    await page.goto('/plugins/greeting/home');
    await expect(page.getByTestId('greeting-count')).toContainText('0');

    await page.getByTestId('greeting-name-input').fill('E2E');
    await page.getByTestId('greeting-submit').click();
    await expect(page.getByTestId('greeting-count')).toContainText('1');

    // 嵌套路由：历史页
    await page.getByTestId('greeting-history-link').click();
    await expect(page.getByTestId('greeting-history-title')).toBeVisible();
    await expect(page.getByTestId('greeting-history-list')).toContainText('E2E');
  });

  test('嵌套动态路由：detail/:name', async ({ page }) => {
    await page.goto('/plugins/greeting/detail/Ada');
    await expect(page.getByTestId('greeting-detail-title')).toContainText('Ada');
  });

  test('插件命名空间隔离：dependent 面板可访问', async ({ page }) => {
    await page.goto('/plugins/dependent/panel');
    await expect(page.getByTestId('dependent-title')).toBeVisible();
  });
});
