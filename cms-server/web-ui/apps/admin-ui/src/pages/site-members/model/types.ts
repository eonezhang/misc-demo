export type SiteMemberRole = 'EDITOR' | 'AUDITOR' | 'ADMIN';

export interface SiteMemberItem {
  staffAccountId: number;
  username: string;
  role: string;
  joinedAt: string;
}

export interface AddSiteMemberPayload {
  staffAccountId: number;
  role: SiteMemberRole;
}
