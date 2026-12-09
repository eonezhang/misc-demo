/**
 * Dependent fixture Remote 构建配置：依赖 greeting 插件。
 * name = mkfe-dependent-0.1.0（remoteNameOf 规则）。
 */

import { defineConfig } from '@rsbuild/core';
import { pluginReact } from '@rsbuild/plugin-react';
import { pluginModuleFederation } from '@module-federation/rsbuild-plugin';
import { SHARED_DEPENDENCIES } from '@micro-kernel-fe/plugin-sdk/federation';
import tailwindcss from '@tailwindcss/postcss';

/** SSOT → rsbuild plugin shared 配置。 */
function toSharedConfig() {
  const shared: Record<string, { singleton: boolean; requiredVersion: string; strictVersion?: boolean }> = {};
  for (const [name, entry] of Object.entries(SHARED_DEPENDENCIES)) {
    shared[name] = {
      singleton: entry.singleton,
      requiredVersion: entry.requiredVersion,
      ...(entry.strictVersion !== undefined ? { strictVersion: entry.strictVersion } : {}),
    };
  }
  return shared;
}

/** 部署地址（生产远程入口 origin）。 */
const DEPLOY_URL = process.env.MKFE_DEPLOY_URL ?? 'http://localhost:3002';

export default defineConfig({
  source: {
    entry: { index: './src/plugin.ts' },
  },
  server: {
    port: 3002,
    strictPort: true,
  },
  dev: {
    assetPrefix: true,
  },
  output: {
    // 完整 URL：MF runtime 解析资源地址时指向 remote 自身
    assetPrefix: DEPLOY_URL,
    distPath: {
      root: 'dist',
    },
  },
  tools: {
    postcss(_, utils) {
      utils.addPlugins([tailwindcss]);
    },
  },
  plugins: [
    pluginReact({
      reactCompiler: true,
    }),
    pluginModuleFederation({
      name: 'mkfe-dependent-0.1.0',
      // remote name 含连字符/点：在 script 的 this（= window）上挂载 container
      library: { type: 'this', name: 'mkfe-dependent-0.1.0' },
      exposes: {
        './plugin': './src/plugin.ts',
      },
      shared: toSharedConfig(),
    }),
  ],
});
