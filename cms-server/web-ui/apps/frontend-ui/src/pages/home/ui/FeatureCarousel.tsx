import React, { useEffect, useState, useCallback, useRef } from 'react';
import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Play, Pause } from 'lucide-react';
import { Eyebrow, Tag, categoryToTagTone } from '../../../shared/ui';
import type { CarouselSlide } from '../model/mockData';
import { cn } from '../../../lib/cn';

interface FeatureCarouselProps {
  slides: CarouselSlide[];
}

export const FeatureCarousel: React.FC<FeatureCarouselProps> = ({ slides }) => {
  const [currentIndex, setCurrentIndex] = useState(0);
  const [isPlaying, setIsPlaying] = useState(true);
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
    if (!isPlaying) return;

    const interval = setInterval(() => {
      if (!isHoveredRef.current && !isFocusedRef.current) {
        nextSlide();
      }
    }, 5000);

    return () => clearInterval(interval);
  }, [isPlaying, nextSlide]);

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
    <section className="py-[36px] border-t border-border-subtle" aria-labelledby="carouselTitle">
      <div className="flex items-end justify-between gap-4 mb-[24px]">
        <div>
          <Eyebrow>Featured stories</Eyebrow>
          <h2 id="carouselTitle" className="text-2xl sm:text-[28px] font-bold text-ink">
            轮播精选
          </h2>
        </div>
        <span className="text-xs text-ink-tertiary tabular-nums" aria-live="polite">
          {currentIndex + 1} / {total}
        </span>
      </div>

      <div
        className="relative overflow-hidden bg-surface border border-border-subtle rounded-[22px] shadow-e3 focus-visible:outline-none"
        role="region"
        aria-roledescription="轮播"
        aria-label="精选图文轮播"
        tabIndex={0}
        onKeyDown={handleKeyDown}
        onMouseEnter={() => { isHoveredRef.current = true; }}
        onMouseLeave={() => { isHoveredRef.current = false; }}
        onFocus={() => { isFocusedRef.current = true; }}
        onBlur={() => { isFocusedRef.current = false; }}
      >
        <div className="relative min-h-[340px] sm:min-h-[360px]">
          <article
            key={currentSlide.id}
            role="group"
            aria-roledescription="幻灯片"
            aria-label={`第 ${currentIndex + 1} 张，共 ${total} 张`}
            className="grid grid-cols-1 md:grid-cols-[1.15fr_0.85fr] items-stretch animate-in fade-in duration-300"
          >
            <div className="h-[240px] sm:h-[300px] md:h-full min-h-[240px] overflow-hidden bg-sunken">
              <img
                src={currentSlide.image}
                alt=""
                className="w-full h-full object-cover"
                loading="lazy"
                decoding="async"
              />
            </div>

            <div className="flex flex-col justify-center items-start gap-[12px] p-[28px] sm:p-[38px] lg:p-[42px] pb-[68px]">
              <Tag tone={categoryToTagTone(currentSlide.category)}>
                {currentSlide.category}
              </Tag>
              <h3 className="text-xl sm:text-2xl lg:text-[26px] font-bold text-ink leading-snug">
                <Link to={`/articles/${currentSlide.slug}`} className="hover:text-accent transition-colors">
                  {currentSlide.title}
                </Link>
              </h3>
              <p className="text-sm text-ink-secondary leading-relaxed line-clamp-3">
                {currentSlide.summary}
              </p>
              <span className="text-xs text-ink-tertiary tabular-nums mt-1">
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
          className="absolute left-[14px] top-1/2 -translate-y-1/2 z-10 size-[40px] grid place-items-center rounded-full border border-border-subtle bg-surface/90 backdrop-blur-sm text-ink shadow-e2 hover:border-accent hover:text-accent transition-colors cursor-pointer"
        >
          <ChevronLeft className="size-[20px]" strokeWidth={2} aria-hidden="true" />
        </button>
        <button
          type="button"
          onClick={nextSlide}
          aria-label="下一张幻灯片"
          className="absolute right-[14px] top-1/2 -translate-y-1/2 z-10 size-[40px] grid place-items-center rounded-full border border-border-subtle bg-surface/90 backdrop-blur-sm text-ink shadow-e2 hover:border-accent hover:text-accent transition-colors cursor-pointer"
        >
          <ChevronRight className="size-[20px]" strokeWidth={2} aria-hidden="true" />
        </button>

        {/* 底部控制指示条 */}
        <div className="absolute left-0 right-0 bottom-0 z-10 flex items-center justify-between gap-4 px-[22px] py-[14px] bg-gradient-to-t from-bg-surface/90 via-bg-surface/60 to-transparent">
          <div className="flex items-center gap-[8px]" role="tablist" aria-label="幻灯片选择">
            {slides.map((slide, idx) => {
              const isActive = idx === currentIndex;
              return (
                <button
                  key={slide.id}
                  type="button"
                  role="tab"
                  aria-selected={isActive}
                  aria-label={`跳转到第 ${idx + 1} 张`}
                  onClick={() => setCurrentIndex(idx)}
                  className={cn(
                    'h-[9px] rounded-full transition-all duration-200 cursor-pointer',
                    isActive ? 'w-[26px] bg-accent' : 'w-[9px] bg-border-strong hover:bg-ink-secondary'
                  )}
                />
              );
            })}
          </div>

          <button
            type="button"
            onClick={() => setIsPlaying(!isPlaying)}
            className="inline-flex items-center gap-1.5 px-2 py-1 rounded-md text-xs text-ink-secondary hover:text-accent hover:bg-surface-hover cursor-pointer transition-colors"
          >
            {isPlaying ? (
              <>
                <Pause className="size-3.5" aria-hidden="true" />
                <span>暂停</span>
              </>
            ) : (
              <>
                <Play className="size-3.5" aria-hidden="true" />
                <span>自动播放</span>
              </>
            )}
          </button>
        </div>
      </div>
    </section>
  );
};
