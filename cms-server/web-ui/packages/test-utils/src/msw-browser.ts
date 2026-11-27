import type { RequestHandler } from 'msw';
import { setupWorker, type SetupWorker, type StartOptions } from 'msw/browser';

export { delay, http, HttpResponse } from 'msw';
export type { RequestHandler } from 'msw';
export type { SetupWorker, StartOptions } from 'msw/browser';

export function createMswWorker(...handlers: RequestHandler[]): SetupWorker {
  return setupWorker(...handlers);
}

export async function startMswWorker(
  worker: SetupWorker,
  options: StartOptions = {}
): Promise<ServiceWorkerRegistration | undefined> {
  return worker.start({
    onUnhandledRequest: 'bypass',
    ...options,
  });
}
