import type { NavigationNode, PublicSiteConfig } from '../../../entities/site';

export function createMockSiteConfig(siteCode: string = 'huatian', overrides: Partial<PublicSiteConfig> = {}): PublicSiteConfig {
  return {
    siteCode,
    siteName: siteCode === 'huatian' ? '花田' : siteCode,
    tagline: '记录美好生活',
    icpNumber: '粤ICP备12345678号',
    contactEmail: `contact@${siteCode}.example.com`,
    configured: { siteName: true, tagline: true },
    ...overrides,
  };
}

export function createMockNavigation(overrides: Partial<NavigationNode>[] = []): NavigationNode[] {
  const defaults: NavigationNode[] = [
    { code: 'garden', name: '花园生活', sortOrder: 1, children: [{ code: 'plants', name: '植物观察', sortOrder: 1, children: [] }] },
    { code: 'city', name: '城市漫游', sortOrder: 2, children: [] },
    { code: 'culture', name: '文化思考', sortOrder: 3, children: [] },
  ];
  return defaults.map((node, i) => ({ ...node, ...(overrides[i] ?? {}) }));
}
