import { defineConfig, mergeConfig } from 'vitest/config'
import { sharedVitestConfig } from '../../vitest.shared'

export default mergeConfig(
  sharedVitestConfig,
  defineConfig({
    test: {
      name: 'utils',
      include: ['tests/**/*.{test,spec}.{ts,tsx}'],
    },
  })
)
