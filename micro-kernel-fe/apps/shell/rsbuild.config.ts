import { defineConfig } from '@rsbuild/core';
import { pluginReact } from '@rsbuild/plugin-react';
import { pluginModuleFederation } from '@module-federation/rsbuild-plugin';
import tailwindcss from '@tailwindcss/postcss';

export default defineConfig({
  source: {
    entry: { index: './src/main.tsx' },
  },
  server: {
    port: 3000,
    strictPort: true,
  },
  dev: {
    assetPrefix: true,
  },
  output: {
    assetPrefix: '/',
    distPath: {
      root: 'dist',
    },
  },
  html: {
    title: 'Micro Kernel Frontend',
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
    // Shell 只创建 runtime host；不配置任何业务 remotes（运行时动态注册）
    pluginModuleFederation({
      name: 'mkfe-shell',
      // 无 remotes：动态 registerRemotes 由 src/federation/runtime.ts 完成
      shared: [],
    }),
  ],
});
