'use client';

import { motion } from 'framer-motion';
import {
  BrainCircuit,
  Camera,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  CloudOff,
  Eye,
  FileCheck2,
  ListChecks,
  ShieldCheck,
  UserCheck,
  XCircle
} from 'lucide-react';
import { type ReactNode, useState } from 'react';

type FeatureCarouselProps = {
  activeIndex?: number;
  compact?: boolean;
  showCopy?: boolean;
  showControls?: boolean;
  className?: string;
  onPrevious?: () => void;
  onNext?: () => void;
  onSelectIndex?: (index: number) => void;
};

type Slide = {
  title: string;
  description: string;
  visual: 'device' | 'crosscheck' | 'timeline' | 'review';
};

const DEVICE_INTERNAL_IMAGE = '/asset/anvi-device-internal.png';

// eslint-disable-next-line @typescript-eslint/no-unused-vars
const slides: Slide[] = [
  {
    title: '기기 내부에서 먼저 분석',
    description: '모든 영상을 보내지 않고, 기기 안에서 먼저 판단해 개인정보를 보호합니다.',
    visual: 'device'
  },
  {
    title: 'AI가 한 번 더 교차검증',
    description: 'Vision AI가 감지하고, VLM이 맥락을 다시 확인합니다.',
    visual: 'crosscheck'
  },
  {
    title: '필요한 순간만 기록',
    description: '모든 장면이 아니라, 의심 이벤트만 남깁니다.',
    visual: 'timeline'
  },
  {
    title: '감독관은 최종 판단만',
    description: 'AI가 정리한 이벤트를 보고, 감독관은 최종 결정만 하면 됩니다.',
    visual: 'review'
  }
];

const displaySlides: Slide[] = [
  {
    title: '기기 내부 우선 분석',
    description: '모든 영상을 보내지 않고, 기기 안에서 먼저 판단해 개인정보를 보호합니다.',
    visual: 'device'
  },
  {
    title: 'AI가 한 번 더 교차검증',
    description: 'Vision AI가 감지하고, VLM이 맥락을 다시 확인합니다.',
    visual: 'crosscheck'
  },
  {
    title: '필요한 순간만 기록',
    description: '모든 장면이 아니라, 의심 이벤트만 남깁니다.',
    visual: 'timeline'
  },
  {
    title: '최종 판단은 감독관이',
    description: 'AI가 정리한 이벤트를 보고, 감독관은 최종 결정만 하면 됩니다.',
    visual: 'review'
  }
];

function clampIndex(index: number) {
  return ((index % displaySlides.length) + displaySlides.length) % displaySlides.length;
}

function renderSlideTitle(slide: Slide, index: number) {
  if (index === 0) {
    return (
      <>
        <span className="bg-gradient-to-r from-cyan-100 via-sky-200 to-blue-200 bg-clip-text text-transparent drop-shadow-[0_0_18px_rgba(125,211,252,0.24)]">
          기기 내부
        </span>{' '}
        우선 분석
      </>
    );
  }

  if (index === 1) {
    return (
      <>
        AI가 한 번 더{' '}
        <span className="bg-gradient-to-r from-cyan-100 via-sky-200 to-blue-200 bg-clip-text text-transparent drop-shadow-[0_0_18px_rgba(125,211,252,0.24)]">
          교차검증
        </span>
      </>
    );
  }

  if (index === 2) {
    return (
      <>
        필요한{' '}
        <span className="bg-gradient-to-r from-cyan-100 via-sky-200 to-blue-200 bg-clip-text text-transparent drop-shadow-[0_0_18px_rgba(125,211,252,0.24)]">
          순간
        </span>
        만 기록
      </>
    );
  }

  if (index === 3) {
    return (
      <>
        감독관은{' '}
        <span className="bg-gradient-to-r from-cyan-100 via-sky-200 to-blue-200 bg-clip-text text-transparent drop-shadow-[0_0_18px_rgba(125,211,252,0.24)]">
          최종 판단
        </span>
        만
      </>
    );
  }

  return slide.title;
}

function VisualLayer({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div className={`relative h-full min-h-[330px] overflow-visible ${className}`}>
      <div className="pointer-events-none absolute left-1/2 top-1/2 h-[86%] w-[78%] -translate-x-1/2 -translate-y-1/2 rounded-full bg-cyan-300/10 blur-[90px]" />
      <div className="pointer-events-none absolute left-[62%] top-[48%] h-[46%] w-[42%] -translate-x-1/2 -translate-y-1/2 rounded-full bg-blue-500/10 blur-[80px]" />
      <div className="relative z-10 h-full">{children}</div>
    </div>
  );
}

function GlassPanel({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div className={`relative rounded-[26px] border border-white/[0.10] bg-white/[0.055] shadow-[0_24px_90px_rgba(2,6,23,0.34)] backdrop-blur-2xl ${className}`}>
      {children}
    </div>
  );
}

function DeviceVisual() {
  return (
    <VisualLayer>
      <div className="relative flex h-full items-center justify-center px-2">
        <div className="pointer-events-none absolute left-1/2 top-[52%] h-[72%] w-[78%] -translate-x-1/2 -translate-y-1/2 rounded-full bg-[radial-gradient(circle,rgba(56,189,248,0.22),transparent_62%)] blur-2xl" />
        <div className="pointer-events-none absolute left-[15%] top-[48%] h-px w-[22%] bg-gradient-to-r from-transparent via-cyan-200/55 to-transparent shadow-[0_0_22px_rgba(125,211,252,0.42)]" />
        <div className="pointer-events-none absolute right-[14%] top-[50%] h-px w-[23%] bg-gradient-to-r from-transparent via-blue-200/42 to-transparent shadow-[0_0_20px_rgba(96,165,250,0.32)]" />

        {Array.from({ length: 10 }, (_, index) => (
          <motion.span
            key={index}
            className="pointer-events-none absolute top-1/2 h-1.5 w-1.5 rounded-full bg-cyan-100 shadow-[0_0_14px_rgba(125,211,252,0.9)]"
            style={{ left: `${22 + index * 5.8}%` }}
            animate={{
              opacity: [0.1, 0.95, 0.1],
              y: [index % 2 === 0 ? -18 : 18, 0, index % 2 === 0 ? -18 : 18],
              scale: [0.7, 1.2, 0.7]
            }}
            transition={{ duration: 2.8, repeat: Infinity, delay: index * 0.13, ease: 'easeInOut' }}
          />
        ))}

        <motion.div
          className="relative w-[min(86vw,900px)]"
          animate={{ y: [0, -10, 0], rotateY: [-5, -3, -5], rotateX: [2, 3, 2] }}
          transition={{ duration: 8.5, repeat: Infinity, ease: 'easeInOut' }}
          style={{ transformStyle: 'preserve-3d', perspective: 1200 }}
        >
          <div className="absolute inset-x-[8%] bottom-[3%] h-20 rounded-full bg-blue-500/20 blur-[46px]" />
          <img
            src={DEVICE_INTERNAL_IMAGE}
            alt="기기 내부에서 카메라 입력을 온디바이스 AI 칩이 분석하고 개인정보 보호가 적용되는 제품 비주얼"
            className="relative z-10 w-full select-none object-contain drop-shadow-[0_42px_110px_rgba(2,6,23,0.62)]"
            draggable={false}
          />
          <div className="pointer-events-none absolute left-[49%] top-[49%] z-20 h-[22%] w-[18%] -translate-x-1/2 -translate-y-1/2 rounded-[24px] border border-cyan-100/22 bg-cyan-100/[0.035] shadow-[0_0_54px_rgba(56,189,248,0.26),inset_0_0_22px_rgba(125,211,252,0.10)]" />
        </motion.div>
      </div>
    </VisualLayer>
  );
}

function CrossCheckVisual() {
  const cards = [
    { label: 'Suspicious Frame', icon: Camera, caption: '의심 장면 후보' },
    { label: 'Vision AI', icon: Eye, caption: '1차 감지' },
    { label: 'VLM', icon: BrainCircuit, caption: '맥락 재확인' },
    { label: 'Review-ready', icon: ShieldCheck, caption: '검토 대상 정리' }
  ];

  return (
    <VisualLayer>
      <svg className="pointer-events-none absolute inset-x-8 top-1/2 z-0 h-32 -translate-y-1/2" viewBox="0 0 1000 180" preserveAspectRatio="none">
        <defs>
          <linearGradient id="feature-flow-gradient" x1="0" x2="1">
            <stop offset="0%" stopColor="rgba(125,211,252,0)" />
            <stop offset="50%" stopColor="rgba(125,211,252,0.72)" />
            <stop offset="100%" stopColor="rgba(129,140,248,0)" />
          </linearGradient>
        </defs>
        <path d="M80 90 C250 28 366 30 500 88 S748 152 920 64" fill="none" stroke="url(#feature-flow-gradient)" strokeWidth="3" />
      </svg>

      <div className="relative z-10 grid h-full items-center gap-5 px-2 md:grid-cols-4">
        {cards.map((card, index) => {
          const Icon = card.icon;

          return (
            <motion.div
              key={card.label}
              className={`rounded-[28px] border p-6 text-center backdrop-blur-2xl ${
                index === 3
                  ? 'border-blue-200/24 bg-blue-300/[0.075] shadow-[0_0_58px_rgba(99,102,241,0.16)]'
                  : 'border-cyan-100/13 bg-white/[0.055] shadow-[0_24px_90px_rgba(2,6,23,0.34)]'
              }`}
              animate={{ y: [0, index % 2 === 0 ? -7 : 7, 0] }}
              transition={{ duration: 5 + index * 0.25, repeat: Infinity, ease: 'easeInOut' }}
            >
              <div className="mx-auto grid h-16 w-16 place-items-center rounded-2xl border border-white/12 bg-slate-950/36">
                <Icon className="h-8 w-8 text-cyan-100" />
              </div>
              <p className="mt-5 text-lg font-extrabold text-slate-50">{card.label}</p>
              <p className="mt-2 text-sm font-semibold text-slate-400">{card.caption}</p>
            </motion.div>
          );
        })}
      </div>
    </VisualLayer>
  );
}

function TimelineVisual() {
  const markers = [
    { left: '23%', title: '화면 이탈 후보' },
    { left: '52%', title: '금지 물품 후보' },
    { left: '76%', title: '다중 인물 후보' }
  ];

  return (
    <VisualLayer>
      <div className="relative flex h-full flex-col justify-center px-2">
        <div className="relative mx-auto h-[270px] w-full max-w-5xl">
          <div className="absolute left-[6%] right-[6%] top-1/2 h-12 -translate-y-1/2 overflow-hidden rounded-full border border-white/8 bg-slate-950/50 shadow-[inset_0_0_30px_rgba(125,211,252,0.04)]">
            <div className="flex h-full gap-1 px-2 py-2">
              {Array.from({ length: 96 }, (_, index) => {
                const active = index === 22 || index === 49 || index === 73;
                return <span key={index} className={`h-full flex-1 rounded-sm ${active ? 'bg-violet-400 shadow-[0_0_22px_rgba(167,139,250,0.85)]' : 'bg-slate-600/32'}`} />;
              })}
            </div>
          </div>
          {markers.map((marker, index) => (
            <motion.div
              key={marker.title}
              className="absolute top-[8%] w-[190px] -translate-x-1/2"
              style={{ left: marker.left }}
              animate={{ y: [0, -8, 0] }}
              transition={{ duration: 4.8, repeat: Infinity, delay: index * 0.35, ease: 'easeInOut' }}
            >
              <GlassPanel className="p-4">
                <div className="h-20 rounded-2xl border border-violet-200/18 bg-[radial-gradient(circle_at_50%_50%,rgba(167,139,250,0.18),rgba(15,23,42,0.5))]" />
                <p className="mt-3 text-center text-xs font-extrabold text-slate-100">{marker.title}</p>
              </GlassPanel>
              <span className="mx-auto block h-16 w-px bg-gradient-to-b from-violet-300/80 to-transparent" />
            </motion.div>
          ))}
          <div className="absolute bottom-[6%] left-[25%] text-center">
            <CloudOff className="mx-auto h-12 w-12 text-slate-400" />
            <p className="mt-2 text-xs font-bold text-slate-500">No Continuous Upload</p>
          </div>
          <GlassPanel className="absolute bottom-[2%] right-[18%] w-[180px] p-4 text-center">
            <FileCheck2 className="mx-auto h-9 w-9 text-violet-200" />
            <p className="mt-2 text-sm font-extrabold text-slate-50">Event Only</p>
          </GlassPanel>
        </div>
      </div>
    </VisualLayer>
  );
}

function ReviewVisual() {
  const events = [
    ['10:24:18', '다중 인물 후보'],
    ['10:37:42', '금지 물품 후보'],
    ['11:05:33', '응시 환경 변화']
  ];

  return (
    <VisualLayer>
      <div className="relative grid h-full gap-6 px-2 py-2 md:grid-cols-[0.82fr_1.45fr]">
        <GlassPanel className="p-6">
          <div className="mb-5 flex items-center justify-between">
            <p className="text-base font-extrabold text-slate-100">AI가 정리한 의심 이벤트</p>
            <span className="rounded-full bg-blue-400/14 px-3 py-1 text-xs font-extrabold text-blue-100">3</span>
          </div>
          <div className="space-y-3">
            {events.map(([time, title], index) => (
              <div
                key={time}
                className={`rounded-2xl border p-4 ${
                  index === 1 ? 'border-violet-300/46 bg-violet-300/[0.08] shadow-[0_0_30px_rgba(167,139,250,0.16)]' : 'border-white/[0.07] bg-slate-950/32'
                }`}
              >
                <p className="text-sm font-bold text-slate-300">{time}</p>
                <p className="mt-1 text-base font-extrabold text-slate-50">{title}</p>
              </div>
            ))}
          </div>
        </GlassPanel>

        <GlassPanel className="grid gap-6 p-7 md:grid-cols-[1fr_1.05fr]">
          <div>
            <div className="mb-8 flex items-center gap-2 text-violet-200">
              <UserCheck className="h-5 w-5" />
              <span className="text-sm font-extrabold">Human Review</span>
            </div>
            <p className="text-lg font-bold text-slate-400">10:37:42</p>
            <h3 className="mt-3 text-4xl font-extrabold tracking-[-0.03em] text-slate-50">금지 물품 후보</h3>
            <p className="mt-5 max-w-sm text-base font-semibold leading-7 text-slate-400">
              AI가 정리한 이벤트를 바탕으로 감독관이 최종 판단합니다.
            </p>
          </div>
          <div className="relative overflow-hidden rounded-[28px] border border-white/[0.08] bg-[radial-gradient(circle_at_50%_50%,rgba(96,165,250,0.18),rgba(15,23,42,0.6))]">
            <div className="absolute inset-8 rounded-[24px] border border-cyan-100/14 bg-slate-950/24" />
            <ListChecks className="absolute left-1/2 top-1/2 h-16 w-16 -translate-x-1/2 -translate-y-1/2 text-cyan-100/85" />
          </div>
          <button type="button" className="flex items-center justify-center gap-3 rounded-2xl border border-blue-200/30 bg-blue-500/20 px-5 py-4 text-lg font-extrabold text-blue-50 shadow-[0_0_34px_rgba(59,130,246,0.18)]">
            <CheckCircle2 className="h-6 w-6" />
            부정행위 확정
          </button>
          <button type="button" className="flex items-center justify-center gap-3 rounded-2xl border border-slate-200/18 bg-slate-900/50 px-5 py-4 text-lg font-extrabold text-slate-200">
            <XCircle className="h-6 w-6" />
            오탐 처리
          </button>
        </GlassPanel>
      </div>
    </VisualLayer>
  );
}

export function FeatureVisual({ visual }: { visual: Slide['visual'] }) {
  if (visual === 'crosscheck') {
    return <CrossCheckVisual />;
  }

  if (visual === 'timeline') {
    return <TimelineVisual />;
  }

  if (visual === 'review') {
    return <ReviewVisual />;
  }

  return <DeviceVisual />;
}

export default function FeatureCarousel({
  activeIndex,
  compact = false,
  showCopy = true,
  showControls = true,
  className = '',
  onPrevious,
  onNext,
  onSelectIndex
}: FeatureCarouselProps) {
  const [internalIndex, setInternalIndex] = useState(0);
  const controlled = typeof activeIndex === 'number';
  const currentIndex = clampIndex(controlled ? activeIndex : internalIndex);
  const slide = displaySlides[currentIndex];

  const move = (direction: -1 | 1) => {
    if (direction < 0 && onPrevious) {
      onPrevious();
      return;
    }

    if (direction > 0 && onNext) {
      onNext();
      return;
    }

    if (controlled) {
      return;
    }

    setInternalIndex((index) => clampIndex(index + direction));
  };

  const selectIndex = (index: number) => {
    if (onSelectIndex) {
      onSelectIndex(index);
      return;
    }

    if (!controlled) {
      setInternalIndex(index);
    }
  };

  return (
    <div className={`relative flex h-full w-full flex-col overflow-visible ${compact ? 'p-4' : 'px-2'} ${className}`}>
      {showCopy ? (
        <div className="relative z-10 mx-auto mb-6 max-w-4xl text-center">
          <h2
            className="mx-auto max-w-[980px] text-[clamp(2.45rem,4.6vw,5.25rem)] font-extrabold leading-[1.04] tracking-[-0.03em] text-slate-50"
            style={{ wordBreak: 'keep-all', overflowWrap: 'normal' }}
          >
            {renderSlideTitle(slide, currentIndex)}
          </h2>
          <p className="mx-auto mt-4 max-w-2xl text-base font-semibold leading-7 text-slate-300 md:text-xl md:leading-8">{slide.description}</p>
        </div>
      ) : null}

      <div className="relative min-h-0 flex-1" aria-hidden="true" />

      {showControls ? (
        <div className={`relative z-10 mt-4 flex items-center justify-center gap-3 ${compact ? 'scale-90' : ''}`}>
          <button
            type="button"
            onClick={() => move(-1)}
            aria-label="이전 장면"
            className="grid h-10 w-10 place-items-center rounded-full border border-cyan-100/16 bg-white/[0.03] text-cyan-50 transition hover:border-cyan-100/40 hover:bg-cyan-100/10"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
          <div className="flex items-center gap-2">
            {displaySlides.map((item, index) => (
              <button
                type="button"
                key={item.title}
                onClick={() => selectIndex(index)}
                aria-label={`${index + 1}번째 장면 보기`}
                className={`h-2 rounded-full transition-all duration-300 ${index === currentIndex ? 'w-8 bg-cyan-200 shadow-[0_0_14px_rgba(125,211,252,0.42)]' : 'w-2 bg-slate-500/42'}`}
              />
            ))}
          </div>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label="다음 장면"
            className="grid h-10 w-10 place-items-center rounded-full border border-cyan-100/16 bg-white/[0.03] text-cyan-50 transition hover:border-cyan-100/40 hover:bg-cyan-100/10"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      ) : null}
    </div>
  );
}
