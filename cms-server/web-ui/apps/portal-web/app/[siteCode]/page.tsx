import { siteCodes, siteMap } from "../../lib/site";

export const dynamicParams = false;

// oxlint-disable-next-line react/only-export-components -- Next.js 要求页面同时导出 generateStaticParams。
export function generateStaticParams() {
  return siteCodes(siteMap).map(siteCode => ({ siteCode }));
}

type SitePageProps = {
  params: Promise<{ siteCode: string }>;
};

export default async function SitePage({ params }: SitePageProps) {
  const { siteCode } = await params;

  return (
    <main>
      <h1>{siteCode}</h1>
      <p>静态 SEO 前台脚手架已就绪。</p>
    </main>
  );
}
