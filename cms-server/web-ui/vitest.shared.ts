import { resolve } from 'node:path'
import { defineConfig } from 'vitest/config'

export const sharedVitestConfig = defineConfig({
  test: {
    globals: true,
    environment: 'jsdom',
    // 使用绝对路径，避免子包运行 vitest 时相对路径错位
    setupFiles: [resolve(import.meta.dirname, 'vitest.setup.ts')],
  },
})