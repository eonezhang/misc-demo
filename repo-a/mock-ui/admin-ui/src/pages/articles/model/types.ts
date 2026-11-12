export type ArticleTab = 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';

export interface ArticlePermissions {
  canCreate: boolean;
  canWithdraw: boolean;
  canCancelScheduledPublication: boolean;
  canDelete: boolean;
}
