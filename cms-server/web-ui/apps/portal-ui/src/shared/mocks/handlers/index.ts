import { articleHandlers } from './articles';
import { homepageHandlers } from './homepage';
import { siteHandlers } from './site';

export const portalHandlers = [...siteHandlers, ...articleHandlers, ...homepageHandlers];
export { articleHandlers, homepageHandlers, siteHandlers };
