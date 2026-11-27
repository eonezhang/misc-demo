import { createMswServer } from '@cms/test-utils/msw-node';
import { adminHandlers } from '../../src/shared/mocks';

export const server = createMswServer(...adminHandlers);
