export interface SiteRoleIdentity {
  siteCode: string;
  role: string | null;
  roles: string[];
  permissions: string[];
  siteName?: string;
}

export interface StaffIdentity {
  staffAccountId: number;
  username: string;
  platformRole: string | null;
  permissions: string[];
  sites: SiteRoleIdentity[];
  siteMemberships?: SiteRoleIdentity[];
}

export interface LoginCredentials {
  username: string;
  password: string;
}
