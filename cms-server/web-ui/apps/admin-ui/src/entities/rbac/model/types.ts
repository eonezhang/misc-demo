export interface SiteRole {
  id: number;
  code: string;
  name: string;
  builtIn: boolean;
  version: number;
  permissions: string[];
}

export interface PermissionEntry {
  code: string;
  group: string;
  label: string;
}

export interface RoleAssignments {
  membershipId: number;
  version: number;
  roleIds: number[];
}

export interface GovernanceSite {
  siteCode: string;
  name: string;
  enabled: boolean;
}