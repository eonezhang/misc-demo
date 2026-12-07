import type { StaffIdentity } from '../../../entities/session';

export function createMockStaffIdentity(overrides: Partial<StaffIdentity> = {}): StaffIdentity {
  const sites = overrides.sites ?? [
    {
      siteCode: 'huatian',
      siteName: '花田',
      role: 'EDITOR',
      roles: ['EDITOR'],
      permissions: ['article:create', 'article:update', 'article:submit'],
    },
  ];
  return {
    staffAccountId: 7,
    username: 'demo-editor',
    platformRole: null,
    permissions: [],
    sites,
    siteMemberships: sites,
    ...overrides,
  };
}
