/**
 * E2E：故障隔离。manifest 失败、Remote 失败时 Shell 与其他插件保持可用。
 * 使用 Playwright 网络拦截控制响应。
 */

import { test, expect } from '@playwright/test';

test.describe('resilience', () => {
  test('discovery manifest 500：Shell 显示初始化错误（不白屏）', async ({ page }) => {
    await page.route('**/config/plugins.json', (route) =>
      route.fulfill({ status: 500, body: 'server error' }),
    );
    const response = await page.goto('/');
    // main.tsx catch 显示错误信息
    await expect(page.locator('[role="alert"]')).toBeVisible({ timeout: 15_000 });
    expect(response).not.toBeNull();
  });

  test('单 Remote 加载失败：Shell 与另一插件仍可用（故障隔离）', async ({ page }) => {
    // dependent 的 manifest 返回 404（真实网络层故障）
    await page.route('**/localhost:3002/**', (route) => route.fulfill({ status: 404, body: 'not found' }));
    await page.goto('/');

    // Shell 仍可用
    await expect(page.getByTestId('shell-home')).toBeVisible();

    // greeting（未被拦截）正常贡献导航
    await expect(page.getByTestId('nav-plugin-greeting-root')).toBeVisible();

    // dependent 导航不出现
    await expect(page.getByTestId('nav-plugin-dependent-panel')).toHaveCount(0);

    // greeting 页面可正常访问
    await page.getByTestId('nav-plugin-greeting-root').click();
    await expect(page.getByTestId('greeting-title')).toBeVisible();
  });

  test('控制台无未处理 Promise rejection', async ({ page }) => {
    const unhandled: string[] = [];
    page.on('unhandledrejection', (event) => unhandled.push(String(event.reason)));
    await page.goto('/');
    await expect(page.getByTestId('shell-home')).toBeVisible();
    await page.waitForTimeout(1000);
    expect(unhandled).toEqual([]);
  });

  test('discovery manifest 格式非法：Shell 显示初始化错误', async ({ page }) => {
    await page.route('**/config/plugins.json', (route) =>
      route.fulfill({ status: 200, body: JSON.stringify({ not: 'a valid manifest' }) }),
    );
    await page.goto('/');
    await expect(page.locator('[role="alert"]')).toBeVisible({ timeout: 15_000 });
  });

  test('清单引用缺失依赖：拒绝整个清单（不白屏）', async ({ page }) => {
    // dependent 声明依赖 greeting；移除 greeting 后整份清单被拒绝
    await page.route('**/config/plugins.json', (route) =>
      route.fulfill({
        status: 200,
        body: JSON.stringify({
          schemaVersion: 1,
          revision: 'broken-001',
          plugins: [
            {
              id: 'dependent',
              version: '0.1.0',
              kernelApi: '^1.0.0',
              entry: 'http://localhost:3002/mf-manifest.json',
              dependencies: [{ id: 'greeting', range: '^1.0.0' }],
            },
          ],
        }),
      }),
    );
    await page.goto('/');
    // 坏清单被拒绝：Shell 显示初始化错误（不白屏），无插件导航
    await expect(page.locator('[role="alert"]')).toBeVisible({ timeout: 15_000 });
    await expect(page.getByTestId('nav-plugin-dependent-panel')).toHaveCount(0);
  });

  test('版本不兼容：kernelApi 要求不满足时拒绝清单（不白屏）', async ({ page }) => {
    await page.route('**/config/plugins.json', (route) =>
      route.fulfill({
        status: 200,
        body: JSON.stringify({
          schemaVersion: 1,
          revision: 'incompat-001',
          plugins: [
            {
              id: 'greeting',
              version: '1.0.0',
              kernelApi: '^999.0.0',
              entry: 'http://localhost:3001/mf-manifest.json',
            },
          ],
        }),
      }),
    );
    await page.goto('/');
    // kernelApi 版本不满足：整份清单被拒绝，Shell 不白屏
    await expect(page.locator('[role="alert"]')).toBeVisible({ timeout: 15_000 });
    await expect(page.getByTestId('nav-plugin-greeting-root')).toHaveCount(0);
  });

  test('remoteEntry chunk 加载失败：插件失败但 Shell 与其他插件可用', async ({ page }) => {
    // 拦截 greeting 的实体 remoteEntry JS（manifest 可用，chunk 404）
    await page.route('**/localhost:3001/static/js/mkfe-greeting-1.0.0.*.js', (route) =>
      route.fulfill({ status: 404, body: 'chunk gone' }),
    );
    await page.goto('/');
    await expect(page.getByTestId('shell-home')).toBeVisible();
    // greeting 导航不出现
    await expect(page.getByTestId('nav-plugin-greeting-root')).toHaveCount(0);
    // dependent 依赖 greeting 也失败 → 不出现；但 Shell 首页可用
    await expect(page.getByTestId('nav-plugin-dependent-panel')).toHaveCount(0);
  });
});
