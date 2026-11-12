export type HomepageModuleType = 'LATEST' | 'COLUMN' | 'FEATURED';

export interface ModuleItemCommand {
  type: HomepageModuleType;
  size?: number;
  columnCode?: string;
  includeChildren?: boolean;
  articles?: Array<{ articleId: number; banner?: boolean }>;
}

export interface HomepageLayoutData {
  version: number;
  updatedAt: string;
  modules: ModuleItemCommand[];
}

export interface UpdateHomepageLayoutArgs {
  siteCode: string;
  expectedVersion: number;
  modules: ModuleItemCommand[];
}
