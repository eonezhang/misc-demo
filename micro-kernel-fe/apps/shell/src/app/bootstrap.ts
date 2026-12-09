/**
 * 组合根：bootstrap 顺序为
 * 部署配置 → session → 清单校验 → MF/shared → Kernel → Store → i18n → Router → UI。
 */

import { createShellStore, shellActions } from './store.js';
import { initShellI18n, detectLocale, changeLanguage, currentLanguage } from './i18n.js';
import { createShellFederationRuntime } from '../federation/runtime.js';
import { createFederationModuleLoader } from '@micro-kernel-fe/kernel/module-federation';
import { MicroKernel, type KernelLogger, type KernelSessionProvider } from '@micro-kernel-fe/kernel';
import { createShellPublisher, createPublishedRoutesState, type PublishedRoutesState } from './plugin-context.js';
import type { KernelSnapshot } from '@micro-kernel-fe/contracts';

export interface ShellRuntimeOptions {
  /** 发现清单 URL（部署配置注入）。 */
  discoveryUrl: string;
  /** 可信 origin 列表。 */
  trustedOrigins: readonly string[];
  /** 会话提供者。 */
  session: KernelSessionProvider;
  logger: KernelLogger;
}

export interface ShellRuntime {
  kernel: MicroKernel;
  store: ReturnType<typeof createShellStore>;
  published: PublishedRoutesState;
  snapshot: KernelSnapshot;
  changeLanguage(locale: string): void;
  currentLanguage(): string;
  retryPlugin(pluginId: string): Promise<void>;
  deactivatePlugin(pluginId: string): Promise<void>;
}

export async function bootstrapShell(options: ShellRuntimeOptions): Promise<ShellRuntime> {
  // 1. 部署配置 + session
  const store = createShellStore();
  const locale = detectLocale();

  // 2. i18n 初始化
  await initShellI18n(locale);

  // 3. MF runtime + shared
  const federationRuntime = createShellFederationRuntime();
  const loader = createFederationModuleLoader(federationRuntime, {
    hostName: 'mkfe-shell',
    trustedOrigins: options.trustedOrigins,
    currentOrigin: typeof window !== 'undefined' ? window.location.origin : 'http://localhost:3000',
  });

  // 4. Kernel + Publisher
  const published = createPublishedRoutesState();
  const publisher = createShellPublisher(published, store);
  const kernel = new MicroKernel({
    loader,
    publisher,
    session: options.session,
    logger: options.logger,
  });

  // 5. 获取并注册清单
  const rawManifest = await fetchDiscovery(options.discoveryUrl, options.logger);
  const manifestOptions = {
    trustedOrigins: options.trustedOrigins,
    currentOrigin:
      typeof window !== 'undefined' ? window.location.origin : 'http://localhost:3000',
  };
  const { order } = kernel.registerDiscovery(rawManifest, manifestOptions);

  // 6. 按序激活（有限并发；依赖顺序已由 kernel 校验）
  await activateAll(kernel, order);

  store.dispatch(shellActions.setInitialized(true));

  return {
    kernel,
    store,
    published,
    snapshot: kernel.snapshot(),
    changeLanguage,
    currentLanguage,
    retryPlugin: (pluginId) => kernel.retryPlugin(pluginId),
    deactivatePlugin: (pluginId) => kernel.deactivatePlugin(pluginId),
  };
}

async function fetchDiscovery(
  url: string,
  logger: KernelLogger,
): Promise<unknown> {
  try {
    const response = await fetch(url, { cache: 'no-store' });
    if (!response.ok) {
      throw new Error(`discovery fetch failed: ${response.status}`);
    }
    return await response.json();
  } catch (error) {
    logger.error('discovery fetch failed', { error: String(error) });
    throw error;
  }
}

async function activateAll(kernel: MicroKernel, order: string[]): Promise<void> {
  const failures: unknown[] = [];
  for (const pluginId of order) {
    try {
      await kernel.activatePlugin(pluginId);
    } catch (error) {
      failures.push(error);
      // 单插件失败不阻断 Shell；其余插件继续
    }
  }
  if (failures.length > 0) {
    // 已记录在 kernel snapshot；不抛出以保护 Shell
  }
}

export { shellActions };
