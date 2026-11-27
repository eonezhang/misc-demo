import { articleHandlers } from './articles';
import { sessionHandlers } from './session';

export const adminHandlers = [...sessionHandlers, ...articleHandlers];
export { articleHandlers, sessionHandlers };
