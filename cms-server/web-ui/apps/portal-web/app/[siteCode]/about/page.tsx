import { PlannedPage } from "@/components/PlannedPage";

export default function AboutPage() {
  // TODO: 从 SiteConfig 扩展或独立内容源加载关于站点信息。
  return (
    <PlannedPage
      eyebrow="About"
      title="关于知间"
      description="站点介绍正在整理中，后续将在这里展示编辑理念、团队与内容方向。"
    />
  );
}
