import { createMswWorker, startMswWorker } from '@cms/test-utils/msw-browser';
import { adminHandlers } from './handlers';

export const worker = createMswWorker(...adminHandlers);

export function startAdminMockWorker() {
  return startMswWorker(worker);
}
