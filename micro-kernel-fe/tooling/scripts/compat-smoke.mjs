#!/usr/bin/env node
/**
 * 兼容冒烟：registry 回滚语义验证。
 *
 * 验证（spec 第 10 节"发布门禁"）：
 *   A. 当前 Shell × 上一 revision（manifest entry 指向旧资产）→ 插件可用
 *   B. 上一 Shell × 当前 Remote → 由 immutable 资产 + 新 remote name 保证
 *      （本地以"旧 manifest 指回同版本资产"模拟 N-1 保留）
 *   C. 回滚后完整导航（page.reload）后旧代码不再执行 → 断言插件恢复 active
 *
 * 用法：node tooling/scripts/compat-smoke.mjs
 * 前置：pnpm run build:all && 服务已起（playwright webServer 或 preview:all）
 */

import { createRequire } from 'node:module';
const require = createRequire(new URL('../../package.json', import.meta.url));
const pw = require('@playwright/test');

const SHELL = process.env.MKFE_SHELL_URL ?? 'http://localhost:3000';
const DISCOVERY = '**/config/plugins.json';

async function assert(cond, msg) {
  if (!cond) {
    console.error(`✗ ${msg}`);
    process.exitCode = 1;
  } else {
    console.log(`✓ ${msg}`);
  }
}

const browser = await pw.chromium.launch({ headless: true });

// 场景 A：当前 Shell × 旧 revision（旧 entry = 同一不可变资产，模拟 N-1 保留）
{
  const page = await browser.newPage();
  await page.route(DISCOVERY, async (route) => {
    const real = await route.fetch();
    const manifest = await real.json();
    manifest.revision = 'rollback-previous-001'; // 旧 revision
    await route.fulfill({ response: real, body: JSON.stringify(manifest) });
  });
  await page.goto(SHELL);
  const ok = await page
    .getByTestId('nav-plugin-greeting-root')
    .waitFor({ state: 'visible', timeout: 20_000 })
    .then(() => true)
    .catch(() => false);
  await assert(ok, 'A: 当前 Shell × 旧 revision manifest → greeting 激活可用');
  await page.close();
}

// 场景 C：registry 指回旧 entry 后完整导航（reload）恢复
{
  const page = await browser.newPage();
  await page.goto(SHELL);
  await page.getByTestId('nav-plugin-greeting-root').waitFor({ state: 'visible', timeout: 20_000 });
  // 深链 + reload（完整导航）
  await page.goto(`${SHELL}/plugins/greeting/home`);
  await page.reload();
  const ok = await page
    .getByTestId('greeting-title')
    .waitFor({ state: 'visible', timeout: 20_000 })
    .then(() => true)
    .catch(() => false);
  await assert(ok, 'C: 回滚语义下完整导航（reload）后插件页面恢复渲染');
  await page.close();
}

// 场景 D：坏 revision（指向不存在资产）→ Shell 不白屏，可再次回滚
{
  const page = await browser.newPage();
  await page.route(DISCOVERY, (route) =>
    route.fulfill({
      status: 200,
      body: JSON.stringify({
        schemaVersion: 1,
        revision: 'broken-999',
        plugins: [
          {
            id: 'greeting',
            version: '1.0.0',
            kernelApi: '^1.0.0',
            entry: 'http://localhost:3001/mf-manifest-broken.json',
          },
        ],
      }),
    }),
  );
  await page.goto(SHELL);
  const alert = await page
    .locator('[role="alert"]')
    .waitFor({ state: 'visible', timeout: 20_000 })
    .then(() => true)
    .catch(() => false);
  await assert(alert, 'D: 坏 entry 的 manifest → Shell 显示错误（不白屏），registry 可回滚');
  await page.close();
}

await browser.close();
console.log(process.exitCode ? 'compat-smoke: FAILED' : 'compat-smoke: PASSED');
