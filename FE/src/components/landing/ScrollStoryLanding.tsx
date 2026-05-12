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
  body: string;
  eyebrow?: string;
  className: string;
  align?: 'center' | 'left';
};

const DEBUG_SCROLL = false;
const WHEEL_SNAP_LOCK_MS = 760;

const SCENES = {
  intro: { start: 0, end: 0.18 },
  reveal: { start: 0.18, end: 0.36 },
  vision: { start: 0.36, end: 0.56 },
  vlm: { start: 0.56, end: 0.72 },
  event: { start: 0.72, end: 0.86 },
  supervisor: { start: 0.86, end: 1 }
} as const;

const SNAP_POINTS = [0, 0.26, 0.46, 0.64, 0.79, 0.92];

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
  const fadeWindow = Math.min(0.06, span * 0.34);
  const fadeIn = start <= 0 ? 1 : range(progress, start, start + fadeWindow);
  const fadeOut = 1 - range(progress, end - fadeWindow, end);

  return clamp(Math.min(fadeIn, fadeOut));
}

function SceneCopy({ opacity, title, titleContent, body, eyebrow, className, align = 'center' }: SceneCopyProps) {
  return (
    <div
      className={`pointer-events-none absolute z-30 px-5 transition-opacity duration-700 ${className}`}
      style={{ opacity }}
      aria-hidden={opacity < 0.02}
    >
      <div
        className={align === 'center' ? 'mx-auto max-w-[820px] text-center' : 'max-w-[620px] text-left'}
        style={{
          transform: `translate3d(0, ${(1 - opacity) * 4}px, 0) scale(${0.992 + opacity * 0.008})`
        }}
      >
        {eyebrow ? <p className="text-xs font-extrabold uppercase tracking-[0.28em] text-cyan-200/80">{eyebrow}</p> : null}
        <h1 className="mt-4 whitespace-pre-line text-[clamp(2.35rem,5.3vw,5.1rem)] font-extrabold leading-[1.04] tracking-normal text-slate-50">
          {titleContent ?? title}
        </h1>
        <p className={`${align === 'center' ? 'mx-auto' : ''} mt-5 max-w-[620px] text-[clamp(1rem,1.55vw,1.25rem)] font-medium leading-8 text-slate-300`}>
          {body}
        </p>
      </div>
    </div>
  );
}

function HeroNav({ onLoginClick }: ScrollStoryLandingProps) {
  return (
    <header className="relative z-50 flex h-[96px] items-center justify-between px-2 sm:px-3 lg:px-4">
      <img
        src="/images/anvi_logo_name2.png"
        alt="ANVI"
        className="pointer-events-none -ml-10 mt-1 h-40 w-auto object-contain drop-shadow-[0_10px_28px_rgba(14,165,233,0.18)] sm:-ml-14 sm:h-52 lg:-ml-20 lg:h-64"
      />
      <button
        type="button"
        onClick={onLoginClick}
        className="pointer-events-auto rounded-full border border-cyan-300/28 bg-slate-950/48 px-5 py-2.5 text-sm font-extrabold text-cyan-50 shadow-[0_16px_40px_rgba(14,165,233,0.16)] backdrop-blur-[18px] transition hover:border-cyan-200/60 hover:bg-cyan-200/10"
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
  onPrevious: () => void;
  onNext: () => void;
}) {
  const currentIndex = SNAP_POINTS.reduce((nearestIndex, point, index) => {
    const nearestDistance = Math.abs(SNAP_POINTS[nearestIndex] - progress);
    const currentDistance = Math.abs(point - progress);
    return currentDistance < nearestDistance ? index : nearestIndex;
  }, 0);
  const currentPage = currentIndex + 1;
  const totalPages = SNAP_POINTS.length;
  const fillProgress = clamp(progress);
  const isFirstPage = progress <= 0.015;

  return (
    <div className="pointer-events-none absolute bottom-12 left-1/2 z-50 hidden -translate-x-1/2 items-center gap-3 rounded-full border border-cyan-200/18 bg-slate-950/42 px-3.5 py-2.5 text-xs font-extrabold text-slate-300 shadow-[0_16px_44px_rgba(2,6,23,0.35)] backdrop-blur-[16px] md:flex">
      <button
        type="button"
        onClick={onPrevious}
        disabled={isFirstPage}
        aria-label="이전 장면"
        className="pointer-events-auto grid h-8 w-8 place-items-center rounded-full border border-cyan-100/20 bg-cyan-100/[0.04] text-cyan-50 transition hover:border-cyan-100/45 hover:bg-cyan-100/10 disabled:cursor-default disabled:opacity-35 disabled:hover:border-cyan-100/20 disabled:hover:bg-cyan-100/[0.04]"
      >
        <FiChevronLeft className="h-4 w-4" aria-hidden="true" />
      </button>
      <span className="text-cyan-100">{currentPage}</span>
      <span className="h-2 w-56 overflow-hidden rounded-full bg-cyan-100/12">
        <span
          className="block h-full origin-left rounded-full bg-gradient-to-r from-cyan-200 to-blue-400 shadow-[0_0_16px_rgba(125,211,252,0.55)] transition-transform duration-300 ease-out"
          style={{ transform: `scaleX(${fillProgress})` }}
        />
      </span>
      <span>{totalPages}</span>
      <button
        type="button"
        onClick={onNext}
        aria-label="다음 장면"
        className="pointer-events-auto grid h-8 w-8 place-items-center rounded-full border border-cyan-100/20 bg-cyan-100/[0.04] text-cyan-50 transition hover:border-cyan-100/45 hover:bg-cyan-100/10"
      >
        <FiChevronRight className="h-4 w-4" aria-hidden="true" />
      </button>
      <span className="h-3 w-px bg-cyan-100/18" />
      <span className="relative grid h-7 w-5 place-items-start rounded-full border border-cyan-100/55 bg-cyan-100/[0.04] shadow-[0_0_16px_rgba(125,211,252,0.16)]" aria-hidden="true">
        <span className="mx-auto mt-1.5 h-2 w-0.5 rounded-full bg-cyan-100 shadow-[0_0_10px_rgba(125,211,252,0.9)]" />
        <span className="absolute left-1/2 top-[45%] h-px w-3 -translate-x-1/2 bg-cyan-100/25" />
      </span>
    </div>
  );
}

function getFeatureSlideIndex(progress: number) {
  if (progress >= SCENES.supervisor.start) {
    return 3;
  }

  if (progress >= SCENES.event.start) {
    return 2;
  }

  if (progress >= SCENES.vlm.start) {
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
      className="pointer-events-auto absolute left-1/2 top-[52%] z-40 h-[min(72vh,720px)] w-[min(90vw,1240px)] -translate-x-1/2 -translate-y-1/2 transition-opacity duration-700"
      style={{
        opacity,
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

    targetProgressRef.current = clamp(nextProgress);
    window.scrollTo({
      top: sectionTop + total * clamp(nextProgress),
      behavior: reducedMotion ? 'auto' : 'smooth'
    });
  }, [reducedMotion]);

  const scrollToSummary = useCallback(() => {
    const section = sectionRef.current;
    if (!section) {
      return;
    }

    const rect = section.getBoundingClientRect();
    const sectionTop = window.scrollY + rect.top;

    targetProgressRef.current = 1;
    window.scrollTo({
      top: sectionTop + section.offsetHeight,
      behavior: reducedMotion ? 'auto' : 'smooth'
    });
  }, [reducedMotion]);

  const moveToPreviousStoryStep = useCallback(() => {
    const current = targetProgressRef.current;
    const previousPoint = [...SNAP_POINTS].reverse().find((point) => point < current - 0.035);

    scrollToStoryProgress(previousPoint ?? 0);
  }, [scrollToStoryProgress]);

  const moveToNextStoryStep = useCallback(() => {
    const current = targetProgressRef.current;
    const nextPoint = SNAP_POINTS.find((point) => point > current + 0.035);

    if (nextPoint === undefined) {
      scrollToSummary();
      return;
    }

    scrollToStoryProgress(nextPoint);
  }, [scrollToStoryProgress, scrollToSummary]);

  const moveToFeatureSlide = useCallback((index: number) => {
    const featureSnapPoints = [SNAP_POINTS[2], SNAP_POINTS[3], SNAP_POINTS[4], SNAP_POINTS[5]];
    scrollToStoryProgress(featureSnapPoints[index] ?? SNAP_POINTS[2]);
  }, [scrollToStoryProgress]);

  useEffect(() => {
    const requestMeasure = () => {
      if (measureFrameRef.current !== null) {
        return;
      }

      measureFrameRef.current = window.requestAnimationFrame(measureProgress);
    };

    measureProgress();
    window.addEventListener('scroll', requestMeasure, { passive: true });
    window.addEventListener('resize', requestMeasure);

    return () => {
      window.removeEventListener('scroll', requestMeasure);
      window.removeEventListener('resize', requestMeasure);
      if (measureFrameRef.current !== null) {
        window.cancelAnimationFrame(measureFrameRef.current);
      }
    };
  }, [measureProgress]);

  useEffect(() => {
    const handleWheel = (event: WheelEvent) => {
      const section = sectionRef.current;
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

      if (event.deltaY > 0) {
        moveToNextStoryStep();
      } else {
        moveToPreviousStoryStep();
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
      const next = reducedMotion ? target : current + (target - current) * 0.055;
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

  return (
    <section id="story-stage" ref={sectionRef} className="relative h-[820vh] bg-[#020617]">
      <div
        className={`fixed inset-0 z-20 h-screen w-full overflow-hidden bg-[#020617] text-white transition-opacity duration-300 ${
          active ? 'opacity-100' : 'pointer-events-none opacity-0'
        }`}
      >
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_50%_44%,rgba(14,165,233,0.16),transparent_29%),radial-gradient(circle_at_78%_24%,rgba(37,99,235,0.12),transparent_28%),linear-gradient(180deg,#020617_0%,#030712_54%,#020617_100%)]" />
        <div className="pointer-events-none absolute inset-0 bg-[linear-gradient(90deg,rgba(148,163,184,0.035)_1px,transparent_1px),linear-gradient(180deg,rgba(148,163,184,0.035)_1px,transparent_1px)] bg-[size:88px_88px] opacity-25" />
        <div className="pointer-events-none absolute inset-0 opacity-[0.06] [background-image:radial-gradient(rgba(255,255,255,0.68)_1px,transparent_1px)] [background-size:19px_19px]" />

        <div className="relative z-50">
          <HeroNav onLoginClick={onLoginClick} />
        </div>

        <SceneCopy
          opacity={introOpacity}
          titleContent={
            <span className="inline-flex w-full flex-col items-center text-center">
              <span className="block text-center">시험 영상은 기기 안에서,</span>
              <span className="block w-fit whitespace-nowrap text-center">
                의심 순간만{' '}
                <span className="text-cyan-200 [text-shadow:0_0_24px_rgba(125,211,252,0.58)]">안전</span>하게 기록합니다.
              </span>
            </span>
          }
          body="모든 영상을 계속 보내지 않고, 필요한 순간만 골라 기록해 감독관이 빠르게 확인할 수 있습니다."
          eyebrow="AI Exam Integrity Platform"
          className="left-1/2 top-1/2 w-full -translate-x-1/2 -translate-y-1/2 text-center"
        />

        <SceneCopy
          opacity={revealOpacity}
          title="AI 기반 온라인 시험 감독"
          body="응시자의 시험 영상은 먼저 기기 안에서 확인하고, 의심 상황이 생길 때만 필요한 기록을 남깁니다."
          eyebrow="ANVI / AI Exam Integrity Platform"
          className="left-1/2 top-[14%] w-full -translate-x-1/2 text-center md:top-[15%]"
        />
        <FlowCards opacity={revealOpacity} />

        <FeatureStorySection
          progress={progress}
          opacity={featureOpacity}
          onPrevious={moveToPreviousStoryStep}
          onNext={moveToNextStoryStep}
          onSelectIndex={moveToFeatureSlide}
        />

        <StoryProgressHint progress={progress} onPrevious={moveToPreviousStoryStep} onNext={moveToNextStoryStep} />

        {DEBUG_SCROLL ? (
          <div className="pointer-events-none absolute bottom-5 left-5 z-[70] rounded-full border border-cyan-300/20 bg-slate-950/70 px-3 py-1 text-xs font-bold text-cyan-100">
            progress {progress.toFixed(3)}
          </div>
        ) : null}
      </div>
    </section>
  );
}
