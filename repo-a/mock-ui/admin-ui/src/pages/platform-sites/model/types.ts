export interface PlatformSite {
  code: string;
  name: string;
  enabled: boolean;
  createdAt: string;
}

export interface CreateSiteInput {
  code: string;
  name: string;
}
