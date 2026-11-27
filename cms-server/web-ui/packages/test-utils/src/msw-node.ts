import type { RequestHandler } from 'msw';
import { setupServer, type SetupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll } from 'vitest';

export { delay, http, HttpResponse } from 'msw';
export type { RequestHandler } from 'msw';
export type { SetupServer } from 'msw/node';

const RELATIVE_URL_SHIM_SYMBOL = Symbol.for('cms.testUtils.relativeUrlShimInstalled');

function resolveRelativeUrl(input: string): string {
  if (!input.startsWith('/')) {
    return input;
  }
  const origin =
    typeof window !== 'undefined' && window.location?.origin && window.location.origin !== 'null'
      ? window.location.origin
      : 'http://localhost';
  return new URL(input, origin).toString();
}

/**
 * Node 24 原生 Request 构造函数不接受以 `/` 开头的相对路径（如 RTK Query fetchBaseQuery 的 baseUrl: '/api/admin'）。
 * 在 jsdom 测试环境中为 Request 与 fetch 补全相对路径解析，确保 MSW 正常拦截。
 */
export function installRelativeUrlFetchShim(): void {
  const target = globalThis as Record<PropertyKey, unknown>;
  if (target[RELATIVE_URL_SHIM_SYMBOL]) {
    return;
  }

  const NativeRequest = globalThis.Request;
  const nativeFetch = globalThis.fetch;

  class RelativeUrlRequest extends NativeRequest {
    constructor(input: RequestInfo | URL, init?: RequestInit) {
      const normalized = typeof input === 'string' ? resolveRelativeUrl(input) : input;
      super(normalized, init);
    }
  }

  globalThis.Request = RelativeUrlRequest as typeof Request;
  globalThis.fetch = (input: RequestInfo | URL, init?: RequestInit) => {
    const normalized = typeof input === 'string' ? resolveRelativeUrl(input) : input;
    return nativeFetch(normalized, init);
  };

  target[RELATIVE_URL_SHIM_SYMBOL] = true;
}

export function createMswServer(...handlers: RequestHandler[]): SetupServer {
  return setupServer(...handlers);
}

export interface InstallMswServerOptions {
  onUnhandledRequest?: 'error' | 'warn' | 'bypass';
}

export function installMswServer(
  server: SetupServer,
  options: InstallMswServerOptions = {}
): void {
  const { onUnhandledRequest = 'error' } = options;

  installRelativeUrlFetchShim();

  beforeAll(() => {
    server.listen({ onUnhandledRequest });
  });

  afterEach(() => {
    server.resetHandlers();
  });

  afterAll(() => {
    server.close();
  });
}
