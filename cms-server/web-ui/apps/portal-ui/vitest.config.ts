import { defineConfig, mergeConfig } from 'vitest/config'
import viteConfig from './vite.config'
import { sharedVitestConfig } from '../../vitest.shared'

export default mergeConfig(
  viteConfig,
  mergeConfig(
    sharedVitestConfig,
    defineConfig({
      test: {
        name: 'portal-ui',
        include: ['tests/**/*.{test,spec}.{ts,tsx}'],
        setupFiles: ['../../vitest.setup.ts', './tests/setup.ts'],
      }
    })
  )
)