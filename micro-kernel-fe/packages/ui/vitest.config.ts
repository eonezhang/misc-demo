import { defineConfig, mergeConfig } from 'vitest/config';
import { vitestJsdom } from '../../tooling/testing/vitest.shared.js';

export default mergeConfig(
  vitestJsdom,
  defineConfig({
    test: {
      setupFiles: ['./test/setup.ts'],
      include: ['src/**/*.test.{ts,tsx}'],
    },
  }),
);
