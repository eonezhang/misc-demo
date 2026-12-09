/**
 * 根 Vitest 配置：projects 统一调度各包测试。
 */

import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    projects: [
      'packages/contracts/vitest.config.ts',
      'packages/kernel/vitest.config.ts',
      'packages/plugin-sdk/vitest.config.ts',
      'packages/ui/vitest.config.ts',
      'packages/test-support/vitest.config.ts',
      'apps/shell/vitest.config.ts',
      'plugins/greeting/vitest.config.ts',
    ],
  },
});
