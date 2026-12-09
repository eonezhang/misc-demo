/**
 * 应用入口：组装 bootstrap 与 Router。
 */

import React from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router';
import { bootstrapShell, type ShellRuntime } from './app/bootstrap.js';
import { createShellRouter } from './app/router.js';
import type { KernelLogger, KernelSessionProvider } from '@micro-kernel-fe/kernel';
import './styles.css';

const logger: KernelLogger = {
  debug: (...args) => console.debug('[mkfe]', ...args),
  info: (...args) => console.info('[mkfe]', ...args),
  warn: (...args) => console.warn('[mkfe]', ...args),
  error: (...args) => console.error('[mkfe]', ...args),
};

/** 会话提供者（占位实现；生产接认证服务）。 */
const session: KernelSessionProvider = {
  get: () => ({
    userId: 'demo-user',
    displayName: 'Demo User',
    permissions: ['*'] as string[],
  }),
};

const DISCOVERY_URL = '/config/plugins.json';
const TRUSTED_ORIGINS = ['http://localhost:3001', 'http://localhost:3002'];

async function main(): Promise<void> {
  const runtime: ShellRuntime = await bootstrapShell({
    discoveryUrl: DISCOVERY_URL,
    trustedOrigins: TRUSTED_ORIGINS,
    session,
    logger,
  });

  const router = createShellRouter({ kernel: runtime.kernel, store: runtime.store, session });

  const container = document.getElementById('root');
  if (!container) {
    throw new Error('missing #root container');
  }
  createRoot(container).render(
    <React.StrictMode>
      <RouterProvider router={router} />
    </React.StrictMode>,
  );
}

void main().catch((error) => {
  const container = document.getElementById('root');
  if (container) {
    container.innerHTML = `<div role="alert">Shell failed to initialize: ${
      error instanceof Error ? error.message : String(error)
    }</div>`;
  }
  console.error('[mkfe] shell bootstrap failed', error);
});
