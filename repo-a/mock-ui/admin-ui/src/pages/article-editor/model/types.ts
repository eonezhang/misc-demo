export type MediaPickerTarget = 'cover' | 'body';

export interface ArticleEditorPermissions {
  isAuthor: boolean;
  isPublishedArticle: boolean;
  isSlugImmutable: boolean;
  isEditable: boolean;
  canSubmitReview: boolean;
}
