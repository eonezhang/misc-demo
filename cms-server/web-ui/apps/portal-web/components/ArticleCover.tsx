"use client";

import { useState } from "react";

import { articleFallbackImage } from "../lib/imageFallback";

type ArticleCoverProps = {
  src: string | null;
  columnCode: string | null;
};

/**
 * 详情页封面：始终占住 16:9 版位，缺失或裂图时退回栏目占位图。
 *
 * 只对"当前这张图"记一次失败，换文章后新地址仍会正常尝试；
 * 回退图自身再失败也不会触发循环。
 */
export function ArticleCover({ src, columnCode }: ArticleCoverProps) {
  const fallback = articleFallbackImage(columnCode);
  const source = src?.trim() || null;
  const [brokenSource, setBrokenSource] = useState<string | null>(null);
  const resolved = source && brokenSource !== source ? source : fallback;

  return (
    <div className="aspect-[16/9] w-full overflow-hidden rounded-[calc(var(--spacing)*18)] border border-thumb-border bg-sunken">
      {/* 标题由相邻的 h1 承担，封面只作视觉辅助，因此 alt 留空 */}
      <img
        src={resolved}
        alt=""
        loading="eager"
        decoding="async"
        onError={() => setBrokenSource(source ?? fallback)}
        className="h-full w-full object-cover"
      />
    </div>
  );
}
