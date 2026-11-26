"use client";

import { useState, type ImgHTMLAttributes } from "react";

import { cn } from "@/lib/cn";
import { articleFallbackImage } from "@/lib/imageFallback";

type ArticleImageProps = Omit<ImgHTMLAttributes<HTMLImageElement>, "src" | "onError"> & {
  src: string | null;
  columnCode: string | null;
};

/**
 * 始终先显示本地默认图；远程封面成功加载后再覆盖，失败时保留默认图。
 * 默认图存在于首屏 HTML 中，不依赖客户端 hydration 才能恢复版位。
 */
export function ArticleImage({
  src,
  columnCode,
  alt = "",
  className,
  style,
  onLoad,
  ...imageProps
}: ArticleImageProps) {
  const source = src?.trim() || null;
  const fallback = articleFallbackImage(columnCode);
  const [brokenSource, setBrokenSource] = useState<string | null>(null);
  const [loadedSource, setLoadedSource] = useState<string | null>(null);
  const canRenderRemote = source !== null && brokenSource !== source;

  return (
    <span className={cn("relative block h-full w-full overflow-hidden bg-sunken", className)} style={style}>
      <img
        src={fallback}
        alt=""
        aria-hidden="true"
        decoding="async"
        className="absolute inset-0 h-full w-full object-cover"
      />
      {canRenderRemote ? (
        <img
          {...imageProps}
          src={source}
          alt={alt}
          onLoad={(event) => {
            setLoadedSource(source);
            onLoad?.(event);
          }}
          onError={() => setBrokenSource(source)}
          className={cn(
            "absolute inset-0 h-full w-full object-cover opacity-0 transition-opacity duration-base",
            loadedSource === source && "opacity-100",
          )}
        />
      ) : null}
    </span>
  );
}
