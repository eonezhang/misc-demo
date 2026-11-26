"use client";

import { ArticleImage } from "@/components/ArticleImage";

type ArticleCoverProps = {
  src: string | null;
  columnCode: string | null;
};

/** 详情页封面与首页共用“默认图先渲染、远程图成功后覆盖”的行为。 */
export function ArticleCover({ src, columnCode }: ArticleCoverProps) {
  return (
    <div className="aspect-[16/9] w-full overflow-hidden rounded-[var(--spacing-18)] border border-thumb-border bg-sunken">
      <ArticleImage
        src={src}
        columnCode={columnCode}
        alt=""
        loading="eager"
        decoding="async"
        className="h-full w-full"
      />
    </div>
  );
}
