const FALLBACK_IMAGES: ReadonlyArray<readonly [RegExp, string]> = [
  [/科技|tech/i, "/assets/images/thumb-tech-1794800697.svg"],
  [/文化|culture/i, "/assets/images/thumb-culture-1794800697.svg"],
  [/生活|life/i, "/assets/images/thumb-life-1794800697.svg"],
  [/城市|漫游|travel/i, "/assets/images/thumb-travel-1794800697.svg"],
];

const DEFAULT_FALLBACK_IMAGE = "/assets/images/thumb-culture-1794800697.svg";

export function articleFallbackImage(category?: string | null): string {
  const value = category || "";
  return FALLBACK_IMAGES.find(([pattern]) => pattern.test(value))?.[1] || DEFAULT_FALLBACK_IMAGE;
}

export function resolveArticleCoverSource(
  source: string | null | undefined,
  category?: string | null,
): string {
  return source?.trim() || articleFallbackImage(category);
}

export function applyImageFallback(image: HTMLImageElement, fallbackSrc: string): void {
  if (image.dataset.fallbackApplied) return;
  image.dataset.fallbackApplied = "true";
  image.src = fallbackSrc;
}
