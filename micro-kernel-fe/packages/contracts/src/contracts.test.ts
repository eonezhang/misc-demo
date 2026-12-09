/**
 * contracts 单测：发现协议校验、插件 ID/版本、贡献校验、错误语义。
 */

import { describe, it, expect } from 'vitest';
import {
  DISCOVERY_SCHEMA_VERSION,
  KERNEL_API_VERSION,
  isValidPluginId,
  isSemverVersion,
  isValidRouteId,
  isValidRelativePath,
  isValidNavigation,
  isValidI18nResources,
  emptyContributionBatch,
  PluginError,
  toPluginError,
} from './index.js';

describe('discovery 契约', () => {
  it('导出 schema 与 kernel API 版本常量', () => {
    expect(DISCOVERY_SCHEMA_VERSION).toBe(1);
    expect(KERNEL_API_VERSION).toBe('1.0.0');
  });

  it('isValidPluginId 接受小写字母/数字/连字符', () => {
    expect(isValidPluginId('greeting')).toBe(true);
    expect(isValidPluginId('a')).toBe(true);
    expect(isValidPluginId('a-1')).toBe(true);
    expect(isValidPluginId('a'.repeat(64))).toBe(true);
  });

  it('isValidPluginId 拒绝非法 ID', () => {
    expect(isValidPluginId('')).toBe(false);
    expect(isValidPluginId('Greeting')).toBe(false);
    expect(isValidPluginId('1greeting')).toBe(false);
    expect(isValidPluginId('greeting_x')).toBe(false);
    expect(isValidPluginId('greeting x')).toBe(false);
    expect(isValidPluginId('a'.repeat(65))).toBe(false);
  });

  it('isSemverVersion 校验 semver', () => {
    expect(isSemverVersion('1.0.0')).toBe(true);
    expect(isSemverVersion('1.2.3-beta.1')).toBe(true);
    expect(isSemverVersion('1.0')).toBe(false);
    expect(isSemverVersion('v1.0.0')).toBe(false);
    expect(isSemverVersion('')).toBe(false);
  });
});

describe('贡献校验', () => {
  it('isValidRouteId', () => {
    expect(isValidRouteId('root')).toBe(true);
    expect(isValidRouteId('Root')).toBe(false);
    expect(isValidRouteId('')).toBe(false);
    expect(isValidRouteId('1root')).toBe(false);
  });

  it('isValidRelativePath 拒绝绝对路径、..、反斜杠、空白', () => {
    expect(isValidRelativePath('home')).toBe(true);
    expect(isValidRelativePath('detail/:id')).toBe(true);
    expect(isValidRelativePath('a/b/c')).toBe(true);
    expect(isValidRelativePath('/home')).toBe(false);
    expect(isValidRelativePath('')).toBe(false);
    expect(isValidRelativePath('/')).toBe(false);
    expect(isValidRelativePath('..')).toBe(false);
    expect(isValidRelativePath('a/../b')).toBe(false);
    expect(isValidRelativePath('a\\b')).toBe(false);
    expect(isValidRelativePath('a b')).toBe(false);
    expect(isValidRelativePath('a//b')).toBe(false);
  });

  it('isValidNavigation', () => {
    expect(isValidNavigation({ routeId: 'root', labelKey: 'nav.title' })).toBe(true);
    expect(isValidNavigation({ routeId: 'Bad', labelKey: 'nav.title' })).toBe(false);
    expect(isValidNavigation({ routeId: 'root', labelKey: '' })).toBe(false);
  });

  it('isValidI18nResources', () => {
    expect(isValidI18nResources({ en: { 'a.b': 'x' }, 'zh-CN': {} })).toBe(true);
    expect(isValidI18nResources(null)).toBe(false);
    expect(isValidI18nResources({ en: 'not-object' })).toBe(false);
    expect(isValidI18nResources({ en: ['array'] })).toBe(false);
  });

  it('emptyContributionBatch 返回空批次', () => {
    const batch = emptyContributionBatch();
    expect(batch.routes).toEqual([]);
    expect(batch.navigation).toEqual([]);
    expect(batch.state).toEqual([]);
    expect(batch.api).toEqual([]);
    expect(batch.i18n).toBeNull();
  });
});

describe('PluginError 契约', () => {
  it('携带 pluginId/phase/code/retryable/diagnostic', () => {
    const error = new PluginError({
      pluginId: 'greeting',
      phase: 'loading',
      code: 'NETWORK',
      message: 'boom',
    });
    expect(error.pluginId).toBe('greeting');
    expect(error.phase).toBe('loading');
    expect(error.code).toBe('NETWORK');
    expect(error.retryable).toBe(true); // NETWORK 默认可重试
    expect(error.diagnostic).toMatch(/^MKFE-NETWORK-/);
    expect(error.message).toContain('NETWORK');
    expect(error.toSafeSummary()).toContain('greeting');
    expect(error.toSafeSummary()).not.toContain('boom'); // 安全摘要不含原始消息
  });

  it('非重试 code 默认 retryable=false', () => {
    const error = new PluginError({
      pluginId: 'p',
      phase: 'activating',
      code: 'CONTRIBUTION_CONFLICT',
      message: 'x',
    });
    expect(error.retryable).toBe(false);
  });

  it('toPluginError 归一化未知错误', () => {
    const normalized = toPluginError(new Error('raw'), 'p', 'loading');
    expect(normalized).toBeInstanceOf(PluginError);
    expect(normalized.code).toBe('UNKNOWN');
    expect(normalized.message).toContain('raw');
  });

  it('toPluginError 透传 PluginError', () => {
    const original = new PluginError({
      pluginId: 'p',
      phase: 'loading',
      code: 'NETWORK',
      message: 'x',
    });
    expect(toPluginError(original, 'other', 'active')).toBe(original);
  });
});
