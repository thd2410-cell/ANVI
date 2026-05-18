'use client';

import { type ReactNode, useCallback, useEffect, useRef, useState } from 'react';
import { FiChevronLeft, FiChevronRight } from 'react-icons/fi';

import FeatureCarousel from './FeatureCarousel';
import { FlowCards } from './FlowCards';

type ScrollStoryLandingProps = {
  onLoginClick: () => void;
};

type SceneCopyProps = {
  opacity: number;
  title?: string;
  titleContent?: ReactNode;
  body?: string;
  eyebrow?: string;
  className: string;
  align?: 'center' | 'left';
};

const DEBUG_SCROLL = false;
const WHEEL_SNAP_LOCK_MS = 980;

const SCENES = {
  intro: { start: 0, end: 0.20 },
  reveal: { start: 0.20, end: 0.40 },
  vision: { start: 0.40, end: 0.65 },
  supervisor: { start: 0.65, end: 0.92 },
  summary: { start: 0.92, end: 1 }
} as const;

const SNAP_POINTS = [0, 0.30, 0.52, 0.78, 1];

function clamp(value: number, min = 0, max = 1) {
  return Math.min(max, Math.max(min, value));
}

function range(progress: number, start: number, end: number) {
  if (end <= start) {
    return progress >= end ? 1 : 0;
  }

  return clamp((progress - start) / (end - start));
}

function sceneOpacity(progress: number, start: number, end: number) {
  const span = end - start;
  const fadeWindow = Math.min(0.055, span * 0.42);
  const fadeIn = start <= 0 ? 1 : range(progress, start, start + fadeWindow);
  const fadeOut = 1 - range(progress, end - fadeWindow, end);

  return clamp(Math.min(fadeIn, fadeOut));
}

function getNearestSnapIndex(progress: number) {
  return SNAP_POINTS.reduce((nearestIndex, point, index) => {
    const nearestDistance = Math.abs(SNAP_POINTS[nearestIndex] - progress);
    const currentDistance = Math.abs(point - progress);
    return currentDistance < nearestDistance ? index : nearestIndex;
  }, 0);
}

function SceneCopy({ opacity, title, titleContent, body, eyebrow, className, align = 'center' }: SceneCopyProps) {
  return (
    <div
      className={`pointer-events-none absolute z-30 px-5 transition-opacity duration-700 ${className}`}
      style={{ opacity }}
      aria-hidden={opacity < 0.02}
    >
      <div
        className={align === 'center' ? 'mx-auto max-w-[1240px] text-center' : 'max-w-[620px] text-left'}
        style={{
          transform: `translate3d(0, ${(1 - opacity) * 4}px, 0) scale(${0.992 + opacity * 0.008})`
        }}
      >
        {eyebrow ? <p className="text-xs font-extrabold uppercase tracking-[0.28em] text-[#1F5F97]">{eyebrow}</p> : null}
        <h1 className="mt-4 whitespace-pre-line text-[clamp(2.35rem,5.3vw,5.1rem)] font-extrabold leading-[1.04] tracking-normal text-slate-900">
          {titleContent ?? title}
        </h1>
        {body ? (
          <p className={`${align === 'center' ? 'mx-auto' : ''} mt-5 max-w-[620px] text-[clamp(1rem,1.55vw,1.25rem)] font-medium leading-8 text-slate-600`}>
            {body}
          </p>
        ) : null}
      </div>
    </div>
  );
}

function MorphingLogo({ progress }: { progress: number }) {
  const t = Math.min(1, Math.max(0, progress / 0.30));
  const eased = t * t * (3 - 2 * t);
  const lerp = (a: number, b: number) => a + (b - a) * eased;

  const xVw = lerp(50, 0);
  const yVh = lerp(26, 0);
  const xPx = lerp(0, 16);
  const yPx = lerp(0, 36);
  const txPct = lerp(-50, 0);
  const tyPct = -50;
  const scale = lerp(5, 2);

  return (
    <div
      className="pointer-events-none fixed left-0 top-0 z-[55]"
      style={{
        transform: `translate(calc(${xVw}vw + ${xPx}px), calc(${yVh}vh + ${yPx}px)) translate(${txPct}%, ${tyPct}%) scale(${scale})`
      }}
      aria-hidden="true"
    >
      <img
        src="/images/anvi_logo_name2.png"
        alt="ANVI"
        className="h-24 w-auto object-contain"
        draggable={false}
      />
    </div>
  );
}

function HeroNav({ onLoginClick }: ScrollStoryLandingProps) {
  return (
    <header className="relative z-50 flex h-16 items-center justify-between bg-[#1F5F97] px-2 shadow-[0_2px_12px_rgba(31,95,151,0.18)] sm:px-3 lg:px-4">
      <span aria-hidden="true" />
      <button
        type="button"
        onClick={onLoginClick}
        className="pointer-events-auto rounded-full bg-white px-5 py-2 text-sm font-extrabold text-[#1F5F97] shadow-[0_4px_12px_rgba(0,0,0,0.08)] transition hover:bg-slate-100"
      >
        로그인
      </button>
    </header>
  );
}

function StoryProgressHint({
  progress,
  onPrevious,
  onNext
}: {
  progress: number;
  onPrevious: (currentProgress?: number) => void;
  onNext: (currentProgress?: number) => void;
}) {
  const currentIndex = getNearestSnapIndex(progress);
  const currentPage = currentIndex + 1;
  const totalPages = SNAP_POINTS.length;
  const fillProgress = clamp(progress);
  const isFirstPage = currentIndex === 0;
  const isLastPage = currentIndex === SNAP_POINTS.length - 1;

  return (
    <div className="pointer-events-none absolute bottom-2 left-1/2 z-50 hidden -translate-x-1/2 items-center gap-3 rounded-full border border-slate-200 bg-white/90 px-3.5 py-2.5 text-xs font-extrabold text-slate-600 shadow-[0_8px_24px_rgba(15,23,42,0.06)] backdrop-blur-[16px] md:flex">
      <button
        type="button"
        onClick={() => onPrevious(SNAP_POINTS[currentIndex])}
        disabled={isFirstPage}
        aria-label="이전 장면"
        className="pointer-events-auto grid h-8 w-8 place-items-center rounded-full border border-slate-200 bg-white text-slate-700 transition hover:border-[#1F5F97]/40 hover:bg-[#1F5F97]/[0.06] hover:text-[#1F5F97] disabled:cursor-default disabled:opacity-35 disabled:hover:border-slate-200 disabled:hover:bg-white disabled:hover:text-slate-700"
      >
        <FiChevronLeft className="h-4 w-4" aria-hidden="true" />
      </button>
      <span className="text-[#1F5F97]">{currentPage}</span>
      <span className="h-2 w-56 overflow-hidden rounded-full bg-slate-100">
        <span
          className="block h-full origin-left rounded-full bg-[#1F5F97] transition-transform duration-300 ease-out"
          style={{ transform: `scaleX(${fillProgress})` }}
        />
      </span>
      <span>{totalPages}</span>
      <button
        type="button"
        onClick={() => onNext(SNAP_POINTS[currentIndex])}
        disabled={isLastPage}
        aria-label="다음 장면"
        className="pointer-events-auto grid h-8 w-8 place-items-center rounded-full border border-slate-200 bg-white text-slate-700 transition hover:border-[#1F5F97]/40 hover:bg-[#1F5F97]/[0.06] hover:text-[#1F5F97] disabled:cursor-default disabled:opacity-35 disabled:hover:border-slate-200 disabled:hover:bg-white disabled:hover:text-slate-700"
      >
        <FiChevronRight className="h-4 w-4" aria-hidden="true" />
      </button>
      <span className="h-3 w-px bg-slate-200" />
      <span className="relative grid h-7 w-5 place-items-start rounded-full border border-[#1F5F97]/45 bg-white" aria-hidden="true">
        <span className="mx-auto mt-1.5 h-2 w-0.5 rounded-full bg-[#1F5F97]" />
        <span className="absolute left-1/2 top-[45%] h-px w-3 -translate-x-1/2 bg-[#1F5F97]/25" />
      </span>
    </div>
  );
}

function getFeatureSlideIndex(progress: number) {
  if (progress >= SCENES.supervisor.start) {
    return 1;
  }

  return 0;
}

function FeatureStorySection({
  progress,
  opacity,
  onPrevious,
  onNext,
  onSelectIndex
}: {
  progress: number;
  opacity: number;
  onPrevious: () => void;
  onNext: () => void;
  onSelectIndex: (index: number) => void;
}) {
  return (
    <div
      className="absolute left-1/2 top-[52%] z-40 h-[min(72vh,720px)] w-[min(90vw,1240px)] -translate-x-1/2 -translate-y-1/2 transition-opacity duration-700"
      style={{
        opacity,
        pointerEvents: opacity > 0.08 ? 'auto' : 'none',
        transform: `translate3d(-50%, -50%, 0) scale(${0.985 + opacity * 0.015})`
      }}
      aria-hidden={opacity < 0.02}
    >
      <FeatureCarousel
        activeIndex={getFeatureSlideIndex(progress)}
        showControls={false}
        onPrevious={onPrevious}
        onNext={onNext}
        onSelectIndex={onSelectIndex}
      />
    </div>
  );
}

function SummaryStorySection({ opacity, onLoginClick }: { opacity: number; onLoginClick: () => void }) {
  return (
    <div
      className="pointer-events-none absolute inset-0 z-40 flex items-center justify-center px-4 py-16 transition-opacity duration-700 sm:px-6 sm:py-20 md:py-24"
      style={{
        opacity,
        transform: `translate3d(0, ${(1 - opacity) * 30}px, 0) scale(${0.975 + opacity * 0.025})`
      }}
      aria-hidden={opacity < 0.02}
    >
      <div className="mx-auto flex w-full max-w-7xl flex-col items-center justify-center text-center">
        <p className="text-xs font-extrabold uppercase tracking-[0.42em] text-[#1F5F97]">ANVI</p>
        <h2 className="mt-4 text-[clamp(1.3rem,4.4vw,4.7rem)] font-extrabold leading-[1.12] tracking-normal text-slate-900 sm:mt-6 sm:leading-[1.08]">
          <span className="block md:whitespace-nowrap">응시자의 <span className="text-[#1F5F97]">개인정보</span>는 안전하게 지키고,</span>
          <span className="mt-1 block sm:mt-2 md:whitespace-nowrap">감독관의 <span className="text-[#1F5F97]">모니터링</span>은 더 정확하게.</span>
        </h2>
        <p className="mt-4 text-[clamp(0.9rem,1.55vw,1.25rem)] font-medium leading-7 text-slate-600 sm:mt-6 sm:leading-8">
          수험생과 기업을 위한 스마트한 AI 감독 서비스
        </p>

        <button
          type="button"
          onClick={onLoginClick}
          className="pointer-events-auto relative z-30 mt-8 inline-flex cursor-pointer select-none items-center justify-center rounded-full bg-[#1F5F97] px-6 py-3 text-sm font-extrabold text-white shadow-[0_10px_30px_rgba(31,95,151,0.22)] transition hover:bg-[#1A4F80] hover:shadow-[0_14px_36px_rgba(31,95,151,0.28)] focus:outline-none focus:ring-4 focus:ring-[#1F5F97]/20 active:scale-[0.98] sm:mt-10 sm:px-8 sm:py-4 sm:text-base"
        >
          시작하기
        </button>

      </div>
    </div>
  );
}

export function ScrollStoryLanding({ onLoginClick }: ScrollStoryLandingProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const measureFrameRef = useRef<number | null>(null);
  const animationFrameRef = useRef<number | null>(null);
  const snapLockFrameRef = useRef<number | null>(null);
  const targetProgressRef = useRef(0);
  const visualProgressRef = useRef(0);
  const latestActiveRef = useRef(true);
  const [progress, setProgress] = useState(0);
  const [active, setActive] = useState(true);
  const [reducedMotion, setReducedMotion] = useState(false);

  useEffect(() => {
    const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    const handleChange = () => setReducedMotion(mediaQuery.matches);

    handleChange();
    mediaQuery.addEventListener('change', handleChange);
    return () => mediaQuery.removeEventListener('change', handleChange);
  }, []);

  const measureProgress = useCallback(() => {
    measureFrameRef.current = null;

    const section = sectionRef.current;
    if (!section) {
      return;
    }

    const rect = section.getBoundingClientRect();
    const total = rect.height - window.innerHeight;
    const passed = Math.min(Math.max(-rect.top, 0), Math.max(total, 0));
    const nextActive = rect.top <= 0 && rect.bottom > 0;

    targetProgressRef.current = total > 0 ? clamp(passed / total) : 0;

    if (nextActive !== latestActiveRef.current) {
      latestActiveRef.current = nextActive;
      setActive(nextActive);
    }
  }, []);

  const scrollToStoryProgress = useCallback((nextProgress: number) => {
    const section = sectionRef.current;
    if (!section) {
      return;
    }

    const rect = section.getBoundingClientRect();
    const sectionTop = window.scrollY + rect.top;
    const total = Math.max(section.offsetHeight - window.innerHeight, 0);

    if (reducedMotion) {
      targetProgressRef.current = clamp(nextProgress);
    }

    window.scrollTo({
      top: sectionTop + total * clamp(nextProgress),
      behavior: reducedMotion ? 'auto' : 'smooth'
    });
  }, [reducedMotion]);

  const moveToPreviousStoryStep = useCallback((currentProgress = visualProgressRef.current) => {
    const current = clamp(currentProgress);
    const previousPoint = [...SNAP_POINTS].reverse().find((point) => point < current - 0.035);

    scrollToStoryProgress(previousPoint ?? 0);
  }, [scrollToStoryProgress]);

  const moveToNextStoryStep = useCallback((currentProgress = visualProgressRef.current) => {
    const current = clamp(currentProgress);
    const nextPoint = SNAP_POINTS.find((point) => point > current + 0.035);

    if (nextPoint !== undefined) {
      scrollToStoryProgress(nextPoint);
    }
  }, [scrollToStoryProgress]);

  const moveToFeatureSlide = useCallback((index: number) => {
    const featureSnapPoints = [SNAP_POINTS[2], SNAP_POINTS[3]];
    scrollToStoryProgress(featureSnapPoints[index] ?? SNAP_POINTS[2]);
  }, [scrollToStoryProgress]);

  useEffect(() => {
    const requestMeasure = () => {
      if (measureFrameRef.current !== null) {
        return;
      }

      measureFrameRef.current = window.requestAnimationFrame(measureProgress);
    };

    let resizeTimer: number | null = null;
    const handleResize = () => {
      requestMeasure();
      if (resizeTimer !== null) {
        window.clearTimeout(resizeTimer);
      }
      resizeTimer = window.setTimeout(() => {
        const section = sectionRef.current;
        if (!section) return;
        const rect = section.getBoundingClientRect();
        const isInsideStory = rect.top <= 0 && rect.bottom > 0;
        if (!isInsideStory) return;
        const nearestIndex = getNearestSnapIndex(visualProgressRef.current);
        const nearestProgress = SNAP_POINTS[nearestIndex];
        const total = Math.max(section.offsetHeight - window.innerHeight, 0);
        const sectionTop = window.scrollY + rect.top;
        targetProgressRef.current = nearestProgress;
        visualProgressRef.current = nearestProgress;
        window.scrollTo({ top: sectionTop + total * nearestProgress, behavior: 'auto' });
        resizeTimer = null;
      }, 150);
    };

    measureProgress();
    window.addEventListener('scroll', requestMeasure, { passive: true });
    window.addEventListener('resize', handleResize);

    return () => {
      window.removeEventListener('scroll', requestMeasure);
      window.removeEventListener('resize', handleResize);
      if (resizeTimer !== null) {
        window.clearTimeout(resizeTimer);
      }
      if (measureFrameRef.current !== null) {
        window.cancelAnimationFrame(measureFrameRef.current);
      }
    };
  }, [measureProgress]);

  useEffect(() => {
    const handleWheel = (event: WheelEvent) => {
      const section = sectionRef.current;
      // Ignore browser zoom (Ctrl/Cmd + wheel) and pinch-zoom
      if (event.ctrlKey || event.metaKey) {
        return;
      }
      if (!section || Math.abs(event.deltaY) < 8) {
        return;
      }

      const rect = section.getBoundingClientRect();
      const isInsideStory = rect.top <= 0 && rect.bottom > 0;

      if (!isInsideStory) {
        return;
      }

      event.preventDefault();

      if (snapLockFrameRef.current !== null) {
        return;
      }

      const total = Math.max(section.offsetHeight - window.innerHeight, 0);
      const passed = Math.min(Math.max(-rect.top, 0), total);
      const measuredProgress = total > 0 ? clamp(passed / total) : targetProgressRef.current;

      if (event.deltaY > 0) {
        moveToNextStoryStep(measuredProgress);
      } else {
        moveToPreviousStoryStep(measuredProgress);
      }

      snapLockFrameRef.current = window.setTimeout(() => {
        snapLockFrameRef.current = null;
      }, WHEEL_SNAP_LOCK_MS);
    };

    window.addEventListener('wheel', handleWheel, { passive: false });

    return () => {
      window.removeEventListener('wheel', handleWheel);
      if (snapLockFrameRef.current !== null) {
        window.clearTimeout(snapLockFrameRef.current);
      }
    };
  }, [moveToNextStoryStep, moveToPreviousStoryStep]);

  useEffect(() => {
    const animateProgress = () => {
      const current = visualProgressRef.current;
      const target = targetProgressRef.current;
      const next = reducedMotion ? target : current + (target - current) * 0.04;
      const settled = Math.abs(target - next) < 0.0005 ? target : next;

      if (Math.abs(settled - current) > 0.00025) {
        visualProgressRef.current = settled;
        setProgress(settled);
      }

      animationFrameRef.current = window.requestAnimationFrame(animateProgress);
    };

    animationFrameRef.current = window.requestAnimationFrame(animateProgress);

    return () => {
      if (animationFrameRef.current !== null) {
        window.cancelAnimationFrame(animationFrameRef.current);
      }
    };
  }, [reducedMotion]);

  const introOpacity = sceneOpacity(progress, SCENES.intro.start, SCENES.intro.end);
  const revealOpacity = sceneOpacity(progress, SCENES.reveal.start, SCENES.reveal.end);
  const featureOpacity = sceneOpacity(progress, SCENES.vision.start, SCENES.supervisor.end);
  const summaryOpacity = range(progress, SCENES.summary.start, SCENES.summary.start + 0.025);

  return (
    <section id="story-stage" ref={sectionRef} className="relative h-[660vh] bg-white">
      <div
        className={`fixed inset-0 z-20 h-screen w-full overflow-hidden bg-white text-slate-900 transition-opacity duration-300 ${
          active ? 'pointer-events-auto opacity-100' : 'pointer-events-none opacity-0'
        }`}
      >
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_50%_44%,rgba(31,95,151,0.05),transparent_32%),radial-gradient(circle_at_78%_24%,rgba(31,95,151,0.04),transparent_30%),linear-gradient(180deg,#ffffff_0%,#f9fafb_54%,#ffffff_100%)]" />
        <div className="pointer-events-none absolute inset-0 bg-[linear-gradient(90deg,rgba(15,23,42,0.025)_1px,transparent_1px),linear-gradient(180deg,rgba(15,23,42,0.025)_1px,transparent_1px)] bg-[size:88px_88px] opacity-40" />
        <div className="pointer-events-none absolute inset-0 opacity-[0.04] [background-image:radial-gradient(rgba(15,23,42,0.5)_1px,transparent_1px)] [background-size:19px_19px]" />

        <div className="relative z-50">
          <HeroNav onLoginClick={onLoginClick} />
        </div>

        <MorphingLogo progress={progress} />

        <SceneCopy
          opacity={introOpacity}
          titleContent={
            <span className="inline-flex w-full flex-col items-center gap-4 text-center sm:gap-6">
              <span className="block text-center md:whitespace-nowrap">온라인 시험 감독,</span>
              <span className="block text-center md:whitespace-nowrap">
                안전한 <span className="text-[#1F5F97]">개인정보</span>, 정확한 <span className="text-[#1F5F97]">부정행위</span> 판독
              </span>
            </span>
          }
          className="left-1/2 top-[50%] w-full -translate-x-1/2 -translate-y-1/2 text-center"
        />

        <SceneCopy
          opacity={revealOpacity}
          titleContent={
            <span className="mx-auto block w-fit text-[clamp(1.4rem,3.8vw,3.8rem)] md:whitespace-nowrap">
              ANVI는 <span className="text-[#1F5F97]">3단계</span>의 큰 흐름으로 시험을 감독합니다.
            </span>
          }
          
          eyebrow="HOW IT WORKS"
          className="left-1/2 top-[22%] w-full -translate-x-1/2 text-center md:top-[24%]"
        />
        <FlowCards opacity={revealOpacity} />

        <FeatureStorySection
          progress={progress}
          opacity={featureOpacity}
          onPrevious={moveToPreviousStoryStep}
          onNext={moveToNextStoryStep}
          onSelectIndex={moveToFeatureSlide}
        />

        <SummaryStorySection opacity={summaryOpacity} onLoginClick={onLoginClick} />

        <StoryProgressHint progress={progress} onPrevious={moveToPreviousStoryStep} onNext={moveToNextStoryStep} />

        {DEBUG_SCROLL ? (
          <div className="pointer-events-none absolute bottom-5 left-5 z-[70] rounded-full border border-slate-200 bg-white/90 px-3 py-1 text-xs font-bold text-[#1F5F97]">
            progress {progress.toFixed(3)}
          </div>
        ) : null}
      </div>
    </section>
  );
}
