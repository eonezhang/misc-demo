export interface SiteConfigItem {
  key: string;
  value: unknown;
  updatedAt: string;
  updatedBy: string;
}

export type SiteConfigMap = Record<string, SiteConfigItem>;

export interface SiteConfigChange {
  key: string;
  oldValue: string | null;
  newValue: string;
  changedBy: string;
  changedAt: string;
}
