/**
 * Module Federation 共享依赖策略：SSOT。
 * Shell 与所有 Remote 的 bundler shared 配置必须从这里导入同一份定义。
 * Remote 使用 `import { SHARED_DEPENDENCIES } from '@micro-kernel-fe/plugin-sdk/federation'`。
 */

import type { ModuleFederationSharedEntry } from './federation-types.js';

export interface ModuleFederationSharedConfig {
  [name: string]: ModuleFederationSharedEntry;
}

/**
 * 共享依赖 SSOT：对上下文敏感的库均使用同一 `default` share scope、
 * singleton、严格版本。Remote 不得为关键 shared 保留私有 fallback。
 */
export const SHARED_DEPENDENCIES: ModuleFederationSharedConfig = {
  react: { singleton: true, requiredVersion: '^19.3.1', strictVersion: false },
  'react/jsx-runtime': { singleton: true, requiredVersion: '^19.3.1', strictVersion: false },
  'react/compiler-runtime': { singleton: true, requiredVersion: '^19.3.1', strictVersion: false },
  'react-dom': { singleton: true, requiredVersion: '^19.3.1', strictVersion: false },
  'react-dom/client': { singleton: true, requiredVersion: '^19.3.1', strictVersion: false },
  'react-router': { singleton: true, requiredVersion: '^7.18.0', strictVersion: false },
  redux: { singleton: true, requiredVersion: '^5.0.0', strictVersion: false },
  'react-redux': { singleton: true, requiredVersion: '^9.3.0', strictVersion: false },
  '@reduxjs/toolkit': { singleton: true, requiredVersion: '^2.15.0', strictVersion: false },
  '@reduxjs/toolkit/query/react': { singleton: true, requiredVersion: '^2.15.0', strictVersion: false },
  i18next: { singleton: true, requiredVersion: '^25.0.0', strictVersion: false },
  'react-i18next': { singleton: true, requiredVersion: '^16.0.0', strictVersion: false },
  '@micro-kernel-fe/contracts': { singleton: true, requiredVersion: '*' },
  '@micro-kernel-fe/plugin-sdk': { singleton: true, requiredVersion: '*' },
  '@micro-kernel-fe/ui': { singleton: true, requiredVersion: '*' },
};
