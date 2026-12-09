/**
 * 共享 Vitest 配置（各包引用）。
 * node 环境测纯内核；jsdom 测 React（各包 vitest.config.ts 显式设置）。
 */

import { defineConfig } from 'vitest/config';

export const vitestShared = defineConfig({
  test: {
    globals: true,
    environment: 'node',
    include: ['src/**/*.test.{ts,tsx}', 'test/**/*.{ts,tsx}'],
    exclude: ['**/test/setup.ts', '**/node_modules/**', '**/dist/**'],
    restoreMocks: true,
  },
});

export const vitestJsdom = defineConfig({
  test: {
    globals: true,
    environment: 'jsdom',
    include: ['src/**/*.test.{ts,tsx}', 'test/**/*.{ts,tsx}'],
    exclude: ['**/test/setup.ts', '**/node_modules/**', '**/dist/**'],
    restoreMocks: true,
  },
});
