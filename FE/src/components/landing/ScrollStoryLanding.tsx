'use client';

import { useCallback, useEffect, useRef, useState } from 'react';

import { FlowCards } from './FlowCards';
import { HologramPhone } from './HologramPhone';

type ScrollStoryLandingProps = {
  onLoginClick: () => void;
};

type SceneCopyProps = {
  opacity: number;
  title: string;
  body: string;
  eyebrow?: string;
  className: string;
  align?: 'center' | 'left';
};

const DEBUG_SCROLL = false;

const SCENES = {
  intro: { start: 0, end: 0.18 },
  reveal: { start: 0.18, end: 0.36 },
  vision: { start: 0.36, end: 0.56 },
  vlm: { start: 0.56, end: 0.72 },
  event: { start: 0.72, end: 0.86 },
  supervisor: { start: 0.86, end: 1 }
} as const;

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

function SceneCopy({ opacity, title, body, eyebrow, className, align = 'center' }: SceneCopyProps) {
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
          {title}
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
        className="pointer-events-none -ml-10 mt-1 h-40 w-auto object-contain drop-shadow-[0_10px_28px_rgba(14,165,233,0.18)] sm:-ml-14 sm:h-52 lg:-ml-20 lg:h-68"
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

function MobileSceneCopy({
  progress,
  visionOpacity,
  vlmOpacity,
  eventOpacity,
  supervisorOpacity
}: {
  progress: number;
  visionOpacity: number;
  vlmOpacity: number;
  eventOpacity: number;
  supervisorOpacity: number;
}) {
  const activeOpacity = Math.max(visionOpacity, vlmOpacity, eventOpacity, supervisorOpacity);
  let title = 'On-device 기반 AI 분석으로 개인정보 보호';
  let body = '응시자 영상은 먼저 기기 내부에서 분석하고 정상 구간의 서버 전송을 생략합니다.';

  if (progress >= SCENES.vlm.start && progress < SCENES.event.start) {
    title = 'VLM이 상황 맥락을 한 번 더 판단합니다';
    body = '탐지 결과를 바로 단정하지 않고 지정된 시나리오에 해당하는지 2차 판단합니다.';
  }

  if (progress >= SCENES.event.start && progress < SCENES.supervisor.start) {
    title = '의심 이벤트만 안전하게 기록합니다';
    body = '정상 상황은 서버 전송을 생략하고 필요한 캡처와 로그만 이벤트로 남깁니다.';
  }

  if (progress >= SCENES.supervisor.start) {
    title = '감독관은 필요한 순간만 확인합니다';
    body = '응시자별 이벤트와 처리 상태를 빠르게 검토할 수 있게 돕습니다.';
  }

  return (
    <div
      className="pointer-events-none absolute inset-x-5 top-[11%] z-30 text-center lg:hidden"
      style={{ opacity: activeOpacity }}
      aria-hidden={activeOpacity < 0.02}
    >
      <h1 className="mx-auto max-w-[640px] text-[clamp(2rem,10vw,3.7rem)] font-extrabold leading-[1.04] tracking-normal text-slate-50">
        {title}
      </h1>
      <p className="mx-auto mt-4 max-w-[560px] text-base font-medium leading-7 text-slate-300">{body}</p>
    </div>
  );
}

function SupervisorScene({
  opacity
}: {
  opacity: number;
}) {
  return (
    <div
      className="pointer-events-none absolute left-[6vw] top-[18%] z-40 hidden w-[min(42vw,620px)] text-left lg:block"
      style={{ opacity }}
      aria-hidden={opacity < 0.02}
    >
      <h1 className="max-w-[680px] text-[clamp(2.65rem,4.7vw,5rem)] font-extrabold leading-[1.04] tracking-normal text-slate-50">
        감독관은 필요한 순간만 확인합니다
      </h1>
      <p className="mt-5 max-w-[620px] text-[clamp(1.05rem,1.45vw,1.25rem)] font-medium leading-8 text-slate-300">
        응시자별 이벤트 타임라인, 감지 유형, 이미지, 처리 상태를 한 화면에서 확인하고 빠르게 검토할 수 있습니다.
      </p>
    </div>
  );
}

export function ScrollStoryLanding({ onLoginClick }: ScrollStoryLandingProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const measureFrameRef = useRef<number | null>(null);
  const animationFrameRef = useRef<number | null>(null);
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
  const visionOpacity = sceneOpacity(progress, SCENES.vision.start, SCENES.vision.end);
  const vlmOpacity = sceneOpacity(progress, SCENES.vlm.start, SCENES.vlm.end);
  const eventOpacity = sceneOpacity(progress, SCENES.event.start, SCENES.event.end);
  const supervisorOpacity = sceneOpacity(progress, SCENES.supervisor.start, SCENES.supervisor.end);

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

        <HeroNav onLoginClick={onLoginClick} />
        <HologramPhone progress={progress} reducedMotion={reducedMotion} />

        <SceneCopy
          opacity={introOpacity}
          title={'보이지 않는 곳에서,\n시험의 신뢰를 지킵니다.'}
          body="ANVI는 모바일 기기 안에서 시험 환경을 먼저 분석하고, 필요한 순간만 이벤트로 기록하는 온디바이스 AI 감독 솔루션입니다."
          eyebrow="On-device Proctoring AI"
          className="left-1/2 top-1/2 w-full -translate-x-1/2 -translate-y-1/2 text-center"
        />

        <SceneCopy
          opacity={revealOpacity}
          title="AI 기반 온라인 시험 감독"
          body="응시자 영상을 서버로 먼저 보내지 않고, Android 기기 내부에서 Vision AI와 VLM 추론 흐름을 시작합니다."
          eyebrow="ANVI / AI Exam Integrity Platform"
          className="left-1/2 top-[14%] w-full -translate-x-1/2 text-center md:top-[15%]"
        />
        <FlowCards opacity={revealOpacity} />

        <SceneCopy
          opacity={visionOpacity}
          title="On-device 기반 AI 분석으로 개인정보 보호"
          body="응시자 영상은 먼저 기기 내부에서 분석하고, 정상 구간은 서버 전송을 생략해 민감한 영상 데이터의 외부 전송을 최소화합니다."
          className="right-[6vw] top-[19%] hidden w-[min(42vw,620px)] lg:block"
          align="left"
        />

        <SceneCopy
          opacity={vlmOpacity}
          title="VLM이 상황 맥락을 한 번 더 판단합니다"
          body="단순 객체 탐지 결과를 바로 단정하지 않고, 지정된 시나리오에 해당하는지 2차 판단해 감독관이 확인할 이벤트로 정리합니다."
          className="left-[6vw] top-[18%] hidden w-[min(42vw,620px)] lg:block"
          align="left"
        />

        <SceneCopy
          opacity={eventOpacity}
          title="의심 이벤트만 안전하게 기록합니다"
          body="정상 상황은 서버 전송을 생략하고, 지정된 시나리오에서만 JSON 로그와 필요한 캡처를 이벤트로 남깁니다."
          className="right-[6vw] top-[17%] hidden w-[min(42vw,620px)] lg:block"
          align="left"
        />

        <SupervisorScene opacity={supervisorOpacity} />

        <MobileSceneCopy
          progress={progress}
          visionOpacity={visionOpacity}
          vlmOpacity={vlmOpacity}
          eventOpacity={eventOpacity}
          supervisorOpacity={supervisorOpacity}
        />

        {DEBUG_SCROLL ? (
          <div className="pointer-events-none absolute bottom-5 left-5 z-[70] rounded-full border border-cyan-300/20 bg-slate-950/70 px-3 py-1 text-xs font-bold text-cyan-100">
            progress {progress.toFixed(3)}
          </div>
        ) : null}
      </div>
    </section>
  );
}
