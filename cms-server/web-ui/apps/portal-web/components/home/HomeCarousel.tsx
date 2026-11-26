"use client";

import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from "react";
import { ChevronLeft, ChevronRight, Pause, Play } from "lucide-react";
import Link from "next/link";

import { ArticleImage } from "@/components/ArticleImage";
import { Eyebrow } from "@/components/ui/Eyebrow";
import { Tag, categoryToTagTone } from "@/components/ui/Tag";
import { cn } from "@/lib/cn";
import { articlePath, formatPublishedAt } from "@/lib/format";
import type { HomepageFeedArticle } from "@/lib/homepage";

type HomeCarouselProps = {
  slides: HomepageFeedArticle[];
};

const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

function subscribeToReducedMotion(onChange: () => void) {
  const media = window.matchMedia(REDUCED_MOTION_QUERY);
  media.addEventListener("change", onChange);
  return () => media.removeEventListener("change", onChange);
}

function getReducedMotionSnapshot() {
  return window.matchMedia(REDUCED_MOTION_QUERY).matches;
}

export function HomeCarousel({ slides }: HomeCarouselProps) {
  const [currentIndex, setCurrentIndex] = useState(0);
  const [playbackOverride, setPlaybackOverride] = useState<boolean | null>(null);
  const prefersReducedMotion = useSyncExternalStore(
    subscribeToReducedMotion,
    getReducedMotionSnapshot,
    () => false,
  );
  const isPlaying = playbackOverride ?? !prefersReducedMotion;
  const isHoveredRef = useRef(false);
  const isFocusedRef = useRef(false);
  const total = slides.length;

  const nextSlide = useCallback(() => {
    if (total > 0) setCurrentIndex((current) => (current + 1) % total);
  }, [total]);

  const previousSlide = useCallback(() => {
    if (total > 0) setCurrentIndex((current) => (current - 1 + total) % total);
  }, [total]);

  useEffect(() => {
    if (!isPlaying || total === 0) return;
    const interval = window.setInterval(() => {
      if (!isHoveredRef.current && !isFocusedRef.current) nextSlide();
    }, 5000);
    return () => window.clearInterval(interval);
  }, [isPlaying, nextSlide, total]);

  if (total === 0) return null;

  const currentSlide = slides[currentIndex];
  const category = currentSlide.columnLabel || currentSlide.columnCode || "精选";
  const href = articlePath(currentSlide.slug);

  return (
    <section className="pt-[var(--spacing-8)] pb-[var(--spacing-56)]" aria-labelledby="carousel-title">
      <div className="mb-[var(--spacing-28)] flex items-end justify-between gap-[var(--spacing-24)]">
        <div>
          <Eyebrow>Featured stories</Eyebrow>
          <h2 id="carousel-title" className="text-section font-bold text-ink">
            轮播精选
          </h2>
        </div>
        <span className="text-xs text-ink-tertiary tabular-nums" aria-live={isPlaying ? "off" : "polite"}>
          {currentIndex + 1} / {total}
        </span>
      </div>

      <div
        className="relative overflow-hidden rounded-[calc(var(--spacing)*22)] border border-border-subtle bg-surface shadow-e3"
        role="region"
        aria-label="精选图文轮播"
        tabIndex={0}
        onKeyDown={(event) => {
          if (event.key === "ArrowLeft") {
            event.preventDefault();
            previousSlide();
          } else if (event.key === "ArrowRight") {
            event.preventDefault();
            nextSlide();
          }
        }}
        onMouseEnter={() => {
          isHoveredRef.current = true;
        }}
        onMouseLeave={() => {
          isHoveredRef.current = false;
        }}
        onFocus={() => {
          isFocusedRef.current = true;
        }}
        onBlur={() => {
          isFocusedRef.current = false;
        }}
      >
        <div
          className="relative min-h-[calc(var(--spacing)*340)] sm:min-h-[calc(var(--spacing)*360)]"
          aria-live={isPlaying ? "off" : "polite"}
          aria-atomic="true"
        >
          <article
            key={currentSlide.slug}
            aria-label={`第 ${currentIndex + 1} 张，共 ${total} 张`}
            className="grid grid-cols-1 items-stretch md:h-[calc(var(--spacing)*360)] md:grid-cols-[1.15fr_0.85fr]"
          >
            <div className="h-[calc(var(--spacing)*190)] overflow-hidden bg-sunken sm:h-[calc(var(--spacing)*240)] md:h-full md:min-h-[calc(var(--spacing)*360)]">
              <ArticleImage
                src={currentSlide.coverMediaUrl}
                columnCode={currentSlide.columnCode}
                alt=""
                loading="lazy"
                decoding="async"
                className="h-full w-full object-cover"
              />
            </div>

            <div className="flex flex-col items-start justify-center gap-[calc(var(--spacing)*10)] p-[var(--spacing-20)] pb-[calc(var(--spacing)*58)] sm:px-[calc(var(--spacing)*26)] sm:pt-[var(--spacing-24)] sm:pb-[calc(var(--spacing)*62)] md:p-[calc(var(--spacing)*38)] md:px-[var(--spacing-40)]">
              <Tag tone={categoryToTagTone(category)}>{category}</Tag>
              <h3 className="text-[clamp(calc(var(--spacing)*21),2.2vw,calc(var(--spacing)*27))] leading-snug font-bold text-ink">
                <Link href={href} className="transition-colors hover:text-accent">
                  {currentSlide.title}
                </Link>
              </h3>
              {currentSlide.summary ? (
                <p className="line-clamp-3 text-sm leading-relaxed text-ink-secondary">
                  {currentSlide.summary}
                </p>
              ) : null}
              <span className="mt-[calc(var(--spacing)*4)] text-xs text-ink-tertiary tabular-nums">
                {category} · {formatPublishedAt(currentSlide.publishedAt, "short")}
              </span>
            </div>
          </article>
        </div>

        <button
          type="button"
          onClick={previousSlide}
          aria-label="上一张幻灯片"
          className="absolute top-1/2 left-[calc(var(--spacing)*14)] z-10 grid size-[var(--button-size-icon)] -translate-y-1/2 cursor-pointer place-items-center rounded-full border border-border-subtle bg-surface/90 text-ink shadow-e2 backdrop-blur-sm transition-colors hover:border-accent hover:text-accent"
        >
          <ChevronLeft className="size-[var(--icon-size-md)]" aria-hidden="true" />
        </button>
        <button
          type="button"
          onClick={nextSlide}
          aria-label="下一张幻灯片"
          className="absolute top-1/2 right-[calc(var(--spacing)*14)] z-10 grid size-[var(--button-size-icon)] -translate-y-1/2 cursor-pointer place-items-center rounded-full border border-border-subtle bg-surface/90 text-ink shadow-e2 backdrop-blur-sm transition-colors hover:border-accent hover:text-accent"
        >
          <ChevronRight className="size-[var(--icon-size-md)]" aria-hidden="true" />
        </button>

        <div className="absolute right-0 bottom-0 left-0 z-10 flex items-center justify-between gap-[var(--spacing-16)] bg-gradient-to-t from-bg-surface/90 via-bg-surface/60 to-transparent px-[calc(var(--spacing)*22)] py-[var(--spacing-14)]">
          <div className="flex items-center gap-[var(--spacing-8)]" role="group" aria-label="幻灯片选择">
            {slides.map((slide, index) => {
              const isActive = index === currentIndex;
              return (
                <button
                  key={slide.slug}
                  type="button"
                  aria-pressed={isActive}
                  aria-label={`显示第 ${index + 1} 张`}
                  onClick={() => setCurrentIndex(index)}
                  className={cn(
                    'relative h-[var(--spacing-24)] cursor-pointer rounded-pill transition-[width,background-color] duration-base before:absolute before:top-1/2 before:left-1/2 before:h-[calc(var(--spacing)*9)] before:-translate-x-1/2 before:-translate-y-1/2 before:rounded-pill before:content-[""]',
                    isActive
                      ? "w-[calc(var(--spacing)*26)] before:w-[calc(var(--spacing)*26)] before:bg-accent"
                      : "w-[var(--spacing-24)] before:w-[calc(var(--spacing)*9)] before:bg-border-strong hover:before:bg-ink-secondary",
                  )}
                />
              );
            })}
          </div>

          <button
            type="button"
            onClick={() => setPlaybackOverride(!isPlaying)}
            aria-label={isPlaying ? "暂停播放" : "开始播放"}
            aria-pressed={!isPlaying}
            className="inline-flex cursor-pointer items-center gap-[var(--spacing-6)] rounded-sm px-[var(--spacing-8)] py-[var(--spacing-6)] text-xs text-ink-secondary transition-colors hover:bg-surface-hover hover:text-accent"
          >
            {isPlaying ? (
              <Pause className="size-[var(--icon-size-xs)]" aria-hidden="true" />
            ) : (
              <Play className="size-[var(--icon-size-xs)]" aria-hidden="true" />
            )}
            <span>{isPlaying ? "暂停播放" : "开始播放"}</span>
          </button>
        </div>
      </div>
    </section>
  );
}
