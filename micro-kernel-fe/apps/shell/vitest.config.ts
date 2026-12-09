import { defineConfig } from 'vitest/config';
import { vitestJsdom } from '../../tooling/testing/vitest.shared.js';

export default defineConfig({
  ...vitestJsdom,
  test: {
    ...vitestJsdom.test,
    setupFiles: ['./test/setup.ts'],
    exclude: [...(Array.isArray(vitestJsdom.test.exclude) ? vitestJsdom.test.exclude : []), '**/test/setup.ts'],
  },
});
