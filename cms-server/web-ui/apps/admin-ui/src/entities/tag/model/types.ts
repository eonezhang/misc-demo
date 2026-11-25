export interface TagItem {
  id: number;
  name: string;
  normalizedName: string;
  active: boolean;
  referencedCount: number;
  version: number;
}

export interface TagVocabulary {
  items: TagItem[];
  maxTagsPerArticle: number;
}
