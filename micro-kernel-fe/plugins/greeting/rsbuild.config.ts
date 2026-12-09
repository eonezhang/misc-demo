/**
 * Greeting Remote 构建配置。
 * name 固定为 mkfe-greeting-1.0.0（= remoteNameOf(descriptor)）；
 * 唯一暴露 ./plugin；shared 从 plugin-sdk/federation SSOT 生成。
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
const DEPLOY_URL = process.env.MKFE_DEPLOY_URL ?? 'http://localhost:3001';

export default defineConfig({
  source: {
    entry: { index: './src/plugin.ts' },
  },
  server: {
    port: 3001,
    strictPort: true,
  },
  dev: {
    assetPrefix: true,
  },
  output: {
    // 完整 URL：MF runtime 从 manifest 解析资源地址时指向 remote 自身，
    // 而非错误地用 Shell 页面 origin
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
      name: 'mkfe-greeting-1.0.0',
      // remote name 含连字符/点：assign 类型（globalThis['name'] = container）
      library: { type: 'this', name: 'mkfe-greeting-1.0.0' },
      exposes: {
        './plugin': './src/plugin.ts',
      },
      shared: toSharedConfig(),
    }),
  ],
});
