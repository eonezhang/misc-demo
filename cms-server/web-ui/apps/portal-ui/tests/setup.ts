import { installMswServer } from '@cms/test-utils/msw-node';
import { server } from './mocks/server';

installMswServer(server);
