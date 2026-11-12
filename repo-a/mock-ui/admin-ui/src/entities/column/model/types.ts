export interface ColumnItem {
  id: number;
  code: string;
  name: string;
  parentId: number | null;
  parentCode: string | null;
  sortOrder: number;
  enabled: boolean;
  version: number;
  seo?: {
    title?: string;
    description?: string;
    keywords?: string[];
  };
}

export interface ColumnPayload {
  code: string;
  name: string;
  parentCode?: string;
  sortOrder?: number;
  enabled?: boolean;
  seo?: { title?: string; description?: string; keywords?: string[] };
}
