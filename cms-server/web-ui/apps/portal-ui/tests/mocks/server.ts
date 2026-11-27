import { createMswServer } from '@cms/test-utils/msw-node';
import { portalHandlers } from '../../src/shared/mocks';

export const server = createMswServer(...portalHandlers);
