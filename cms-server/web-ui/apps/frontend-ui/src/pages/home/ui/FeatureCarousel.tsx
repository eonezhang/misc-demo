import React, { useEffect, useState, useCallback, useRef } from 'react';
import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Play, Pause } from 'lucide-react';
import { applyImageFallback, articleFallbackImage } from '../../../entities/article';
import { Eyebrow, Tag, categoryToTagTone } from '../../../shared/ui';
import type { CarouselSlide } from '../../../entities/content';
import { cn } from '../../../lib/cn';

interface FeatureCarouselProps {
  slides: CarouselSlide[];
}

export const FeatureCarousel: React.FC<FeatureCarouselProps> = ({ slides }) => {
  const [currentIndex, setCurrentIndex] = useState(0);
  const [isPlaying, setIsPlaying] = useState(() =>
    !window.matchMedia('(prefers-reduced-motion: reduce)').matches
  );
  const isHoveredRef = useRef(false);
  const isFocusedRef = useRef(false);
  const total = slides.length;

  const nextSlide = useCallback(() => {
    setCurrentIndex(prev => (prev + 1) % total);
  }, [total]);

  const prevSlide = useCallback(() => {
    setCurrentIndex(prev => (prev - 1 + total) % total);
  }, [total]);

  useEffect(() => {
    if (!isPlaying || total === 0) return;

    const interval = setInterval(() => {
      if (!isHoveredRef.current && !isFocusedRef.current) {
        nextSlide();
      }
    }, 5000);

    return () => clearInterval(interval);
  }, [isPlaying, nextSlide, total]);

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'ArrowLeft') {
      e.preventDefault();
      prevSlide();
    } else if (e.key === 'ArrowRight') {
      e.preventDefault();
      nextSlide();
    }
  };

  if (!slides || slides.length === 0) return null;
  const currentSlide = slides[currentIndex];

  return (
    <section className="pt-[var(--spacing-8)] pb-[var(--spacing-56)]" aria-labelledby="carouselTitle">
      <div className="flex items-end justify-between gap-[var(--spacing-24)] mb-[var(--spacing-28)]">
        <div>
          <Eyebrow>Featured stories</Eyebrow>
          <h2 id="carouselTitle" className="text-section font-bold text-ink">
            轮播精选
          </h2>
        </div>
        <span className="text-xs text-ink-tertiary tabular-nums" aria-live={isPlaying ? 'off' : 'polite'}>
          {currentIndex + 1} / {total}
        </span>
      </div>

      <div
        className="relative overflow-hidden bg-surface border border-border-subtle rounded-[calc(var(--spacing)*22)] shadow-e3"
        role="region"
        aria-label="精选图文轮播"
        tabIndex={0}
        onKeyDown={handleKeyDown}
        onMouseEnter={() => { isHoveredRef.current = true; }}
        onMouseLeave={() => { isHoveredRef.current = false; }}
        onFocus={() => { isFocusedRef.current = true; }}
        onBlur={() => { isFocusedRef.current = false; }}
      >
        <div
          className="relative min-h-[calc(var(--spacing)*340)] sm:min-h-[calc(var(--spacing)*360)]"
          aria-live={isPlaying ? 'off' : 'polite'}
          aria-atomic="true"
        >
          <article
            key={currentSlide.id}
            aria-label={`第 ${currentIndex + 1} 张，共 ${total} 张`}
            className="grid grid-cols-1 md:h-[calc(var(--spacing)*360)] md:grid-cols-[1.15fr_0.85fr] items-stretch animate-in fade-in duration-300"
          >
            <div className="h-[calc(var(--spacing)*190)] sm:h-[calc(var(--spacing)*240)] md:h-full md:min-h-[calc(var(--spacing)*360)] overflow-hidden bg-sunken">
              {currentSlide.image ? (
                <img
                  src={currentSlide.image}
                  alt=""
                  className="w-full h-full object-cover"
                  loading="lazy"
                  decoding="async"
                  onError={event => applyImageFallback(event.currentTarget, articleFallbackImage(currentSlide.category))}
                />
              ) : null}
            </div>

            <div className="flex flex-col justify-center items-start gap-[calc(var(--spacing)*10)] p-[var(--spacing-20)] pb-[calc(var(--spacing)*58)] sm:p-[var(--spacing-24)] sm:px-[calc(var(--spacing)*26)] sm:pb-[calc(var(--spacing)*62)] md:p-[calc(var(--spacing)*38)] md:px-[var(--spacing-40)]">
              <Tag tone={categoryToTagTone(currentSlide.category)}>
                {currentSlide.category}
              </Tag>
              <h3 className="text-[clamp(calc(var(--spacing)*21),2.2vw,calc(var(--spacing)*27))] font-bold text-ink leading-snug">
                <Link to={`/articles/${currentSlide.slug}`} className="hover:text-accent transition-colors">
                  {currentSlide.title}
                </Link>
              </h3>
              <p className="text-sm text-ink-secondary leading-relaxed line-clamp-3">
                {currentSlide.summary}
              </p>
              <span className="text-xs text-ink-tertiary tabular-nums mt-[calc(var(--spacing)*4)]">
                {currentSlide.meta}
              </span>
            </div>
          </article>
        </div>

        {/* 左右翻页按钮 */}
        <button
          type="button"
          onClick={prevSlide}
          aria-label="上一张幻灯片"
          className="absolute left-[calc(var(--spacing)*14)] top-1/2 -translate-y-1/2 z-10 size-[calc(var(--spacing)*40)] grid place-items-center rounded-full border border-border-subtle bg-surface/90 backdrop-blur-sm text-ink shadow-e2 hover:border-accent hover:text-accent transition-colors cursor-pointer"
        >
          <ChevronLeft className="size-[calc(var(--spacing)*20)]" strokeWidth={2} aria-hidden="true" />
        </button>
        <button
          type="button"
          onClick={nextSlide}
          aria-label="下一张幻灯片"
          className="absolute right-[calc(var(--spacing)*14)] top-1/2 -translate-y-1/2 z-10 size-[calc(var(--spacing)*40)] grid place-items-center rounded-full border border-border-subtle bg-surface/90 backdrop-blur-sm text-ink shadow-e2 hover:border-accent hover:text-accent transition-colors cursor-pointer"
        >
          <ChevronRight className="size-[calc(var(--spacing)*20)]" strokeWidth={2} aria-hidden="true" />
        </button>

        {/* 底部控制指示条 */}
        <div className="absolute left-[calc(var(--spacing)*0)] right-[calc(var(--spacing)*0)] bottom-[calc(var(--spacing)*0)] z-10 flex items-center justify-between gap-[calc(var(--spacing)*16)] px-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*14)] bg-gradient-to-t from-bg-surface/90 via-bg-surface/60 to-transparent">
          <div className="flex items-center gap-[calc(var(--spacing)*8)]" role="group" aria-label="幻灯片选择">
            {slides.map((slide, idx) => {
              const isActive = idx === currentIndex;
              return (
                <button
                  key={slide.id}
                  type="button"
                  aria-pressed={isActive}
                  aria-label={`显示第 ${idx + 1} 张`}
                  onClick={() => setCurrentIndex(idx)}
                  className={cn(
                    'relative h-[var(--spacing-24)] rounded-pill transition-[width,background-color] duration-base cursor-pointer before:absolute before:inset-y-1/2 before:left-1/2 before:-translate-x-1/2 before:-translate-y-1/2 before:h-[calc(var(--spacing)*9)] before:rounded-pill before:content-[""]',
                    isActive
                      ? 'w-[calc(var(--spacing)*26)] before:w-[calc(var(--spacing)*26)] before:bg-accent'
                      : 'w-[calc(var(--spacing)*24)] before:w-[calc(var(--spacing)*9)] before:bg-border-strong hover:before:bg-ink-secondary'
                  )}
                />
              );
            })}
          </div>

          <button
            type="button"
            onClick={() => setIsPlaying(!isPlaying)}
            aria-label={isPlaying ? '暂停播放' : '开始播放'}
            aria-pressed={!isPlaying}
            className="inline-flex items-center gap-[calc(var(--spacing)*6)] px-[var(--spacing-8)] py-[var(--spacing-6)] rounded-sm text-xs text-ink-secondary hover:text-accent hover:bg-surface-hover cursor-pointer transition-colors"
          >
            {isPlaying ? (
              <>
                <Pause className="size-[var(--icon-size-xs)]" aria-hidden="true" />
                <span>暂停播放</span>
              </>
            ) : (
              <>
                <Play className="size-[var(--icon-size-xs)]" aria-hidden="true" />
                <span>开始播放</span>
              </>
            )}
          </button>
        </div>
      </div>
    </section>
  );
};
