import { createMswWorker, startMswWorker } from '@cms/test-utils/msw-browser';
import { portalHandlers } from './handlers';

export const worker = createMswWorker(...portalHandlers);

export function startPortalMockWorker() {
  return startMswWorker(worker);
}
