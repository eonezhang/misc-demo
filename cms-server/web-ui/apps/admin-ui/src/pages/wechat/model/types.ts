export type WechatTab = 'account' | 'import' | 'jobs';

export interface WechatAccountForm {
  enabled: boolean;
  defaultAuthor: string;
  commentEnabled: boolean;
  onlyFansCanComment: boolean;
  expectedVersion: number;
}
