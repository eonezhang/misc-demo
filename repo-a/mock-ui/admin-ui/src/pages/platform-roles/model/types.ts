export type SiteRoleName = 'ADMIN' | 'AUDITOR' | 'EDITOR';

export interface RolePermissions {
  role: string;
  permissions: string[];
}
