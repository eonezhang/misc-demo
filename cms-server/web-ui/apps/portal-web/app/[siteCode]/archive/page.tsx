import { PlannedPage } from "@/components/PlannedPage";

export default function ArchivePage() {
  // TODO: 接入公开文章归档 API，并按年月组织文章列表。
  return (
    <PlannedPage
      eyebrow="Archive"
      title="归档"
      description="文章归档正在整理中，后续将在这里按发布时间回看内容。"
    />
  );
}
