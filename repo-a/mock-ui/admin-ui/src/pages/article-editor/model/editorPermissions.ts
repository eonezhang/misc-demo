import type { AdminArticle } from '../../../entities/article';
import type { StaffIdentity } from '../../../entities/session';
import type { ArticleEditorPermissions } from './types';

export function deriveEditorPermissions(
  article: AdminArticle | null,
  isNew: boolean,
  identity: StaffIdentity | null
): ArticleEditorPermissions {
  const isAuthor = isNew || (identity != null && identity.staffAccountId === article?.authorId);
  const isPublishedArticle = article?.publicationState === 'PUBLISHED' || Boolean(article?.publishedVersion);
  const isSlugImmutable = Boolean(article?.slugImmutable || isPublishedArticle);
  const isEditable = isNew
    || article?.reviewState === 'DRAFT'
    || article?.reviewState === 'REJECTED'
    || (isPublishedArticle && !article?.activeRevision);
  const canSubmitReview = !isNew
    && isAuthor
    && isEditable
    && (article?.publicationState !== 'PUBLISHED' || Boolean(article?.activeRevision));
  return { isAuthor, isPublishedArticle, isSlugImmutable, isEditable, canSubmitReview };
}
