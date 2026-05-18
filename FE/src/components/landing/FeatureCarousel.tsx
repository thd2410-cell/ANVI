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

// eslint-disable-next-line @typescript-eslint/no-unused-vars
const slides: Slide[] = [
  {
    title: '기기 내부에서 먼저 분석',
    description: '부정행위 이벤트만 감독관에게 전송합니다.',
    visual: 'device'
  },
  {
    title: '감독관은 최종 판단만',
    description: 'AI가 정리한 이벤트를 보고, 감독관은 최종 결정만 하면 됩니다.',
    visual: 'review'
  }
];

const displaySlides: Slide[] = [
  {
    title: '온디바이스 분석',
    description: 'Gemma와 YOLO를 사용한 부정행위 분석',
    visual: 'device'
  },
  {
    title: '최종 판단은 감독관이',
    description: 'AI가 정리한 부정행위 이벤트',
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
        <span className="text-[#1F5F97]">온디바이스</span> 분석
      </>
    );
  }

  if (index === 1) {
    return (
      <>
        감독관은{' '}
        <span className="text-[#1F5F97]">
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
      <div className="pointer-events-none absolute left-1/2 top-1/2 h-[86%] w-[78%] -translate-x-1/2 -translate-y-1/2 rounded-full bg-[#1F5F97]/[0.05] blur-[90px]" />
      <div className="pointer-events-none absolute left-[62%] top-[48%] h-[46%] w-[42%] -translate-x-1/2 -translate-y-1/2 rounded-full bg-[#1F5F97]/[0.04] blur-[80px]" />
      <div className="relative z-10 h-full">{children}</div>
    </div>
  );
}

function GlassPanel({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div className={`relative rounded-[26px] border border-slate-200 bg-white shadow-[0_8px_24px_rgba(15,23,42,0.04)] ${className}`}>
      {children}
    </div>
  );
}

function DeviceVisual() {
  return (
    <VisualLayer>
      <div className="relative flex h-full flex-col items-center justify-start gap-6 px-2 pt-0">
        {/* 2 badges */}
        <div className="flex flex-wrap items-center justify-center gap-3">
          <span className="inline-flex items-center gap-2 rounded-full border border-slate-200 bg-white px-4 py-2 text-sm font-bold text-slate-700 shadow-[0_4px_12px_rgba(15,23,42,0.04)]">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#1F5F97" strokeWidth="2.5" aria-hidden="true">
              <polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2" />
            </svg>
            실시간 AI 판단
          </span>
          <span className="inline-flex items-center gap-2 rounded-full border border-slate-200 bg-white px-4 py-2 text-sm font-bold text-slate-700 shadow-[0_4px_12px_rgba(15,23,42,0.04)]">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#1F5F97" strokeWidth="2.5" aria-hidden="true">
              <polyline points="20 6 9 17 4 12" />
            </svg>
            개인정보 보호
          </span>
        </div>

        {/* 2 images */}
        <div className="flex flex-col items-center justify-center gap-6 sm:flex-row sm:gap-12 lg:gap-24">
          <motion.img
            src="/images/ondevice-ai.png"
            alt="온디바이스 AI 분석"
            className="h-[160px] w-[160px] object-contain sm:h-[220px] sm:w-[220px] md:h-[280px] md:w-[280px] lg:h-[340px] lg:w-[340px]"
            draggable={false}
            animate={{ y: [0, -10, 0] }}
            transition={{ duration: 5, repeat: Infinity, ease: 'easeInOut' }}
          />
          <motion.img
            src="/images/ondevice-vision.png"
            alt="시각 분석"
            className="h-[140px] w-[140px] object-contain sm:h-[200px] sm:w-[200px] md:h-[250px] md:w-[250px] lg:h-[300px] lg:w-[300px]"
            draggable={false}
            animate={{ y: [0, -8, 0] }}
            transition={{ duration: 6, repeat: Infinity, ease: 'easeInOut', delay: 0.6 }}
          />
        </div>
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
            <stop offset="0%" stopColor="rgba(31,95,151,0)" />
            <stop offset="50%" stopColor="rgba(31,95,151,0.6)" />
            <stop offset="100%" stopColor="rgba(31,95,151,0)" />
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
              className={`rounded-[28px] border p-6 text-center ${
                index === 3
                  ? 'border-[#1F5F97]/30 bg-[#1F5F97]/[0.05] shadow-[0_10px_30px_rgba(31,95,151,0.08)]'
                  : 'border-slate-200 bg-white shadow-[0_8px_24px_rgba(15,23,42,0.04)]'
              }`}
              animate={{ y: [0, index % 2 === 0 ? -7 : 7, 0] }}
              transition={{ duration: 5 + index * 0.25, repeat: Infinity, ease: 'easeInOut' }}
            >
              <div className="mx-auto grid h-16 w-16 place-items-center rounded-2xl bg-[#1F5F97]/[0.08]">
                <Icon className="h-8 w-8 text-[#1F5F97]" />
              </div>
              <p className="mt-5 text-lg font-extrabold text-slate-900">{card.label}</p>
              <p className="mt-2 text-sm font-semibold text-slate-500">{card.caption}</p>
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
          <div className="absolute left-[6%] right-[6%] top-1/2 h-12 -translate-y-1/2 overflow-hidden rounded-full border border-slate-200 bg-slate-50">
            <div className="flex h-full gap-1 px-2 py-2">
              {Array.from({ length: 96 }, (_, index) => {
                const active = index === 22 || index === 49 || index === 73;
                return <span key={index} className={`h-full flex-1 rounded-sm ${active ? 'bg-[#1F5F97] shadow-[0_0_12px_rgba(31,95,151,0.4)]' : 'bg-slate-200'}`} />;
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
                <div className="h-20 rounded-2xl border border-[#1F5F97]/15 bg-[radial-gradient(circle_at_50%_50%,rgba(31,95,151,0.10),rgba(248,250,252,0.6))]" />
                <p className="mt-3 text-center text-xs font-extrabold text-slate-900">{marker.title}</p>
              </GlassPanel>
              <span className="mx-auto block h-16 w-px bg-gradient-to-b from-[#1F5F97]/60 to-transparent" />
            </motion.div>
          ))}
          <div className="absolute bottom-[6%] left-[25%] text-center">
            <CloudOff className="mx-auto h-12 w-12 text-slate-400" />
            <p className="mt-2 text-xs font-bold text-slate-500">No Continuous Upload</p>
          </div>
          <GlassPanel className="absolute bottom-[2%] right-[18%] w-[180px] p-4 text-center">
            <FileCheck2 className="mx-auto h-9 w-9 text-[#1F5F97]" />
            <p className="mt-2 text-sm font-extrabold text-slate-900">Event Only</p>
          </GlassPanel>
        </div>
      </div>
    </VisualLayer>
  );
}

function ReviewVisual() {
  const events = [
    ['10:24:18', '다중 인물'],
    ['10:37:42', '핸드폰 사용']
  ];

  return (
    <VisualLayer>
      <div className="relative grid h-full gap-4 px-2 py-2 md:gap-6 md:grid-cols-[0.82fr_1.45fr]">
        <GlassPanel className="p-4 sm:p-5 md:p-6">
          <div className="mb-4 flex items-center justify-between md:mb-5">
            <p className="text-sm font-extrabold text-slate-900 sm:text-base">AI가 정리한 의심 이벤트</p>
            <span className="rounded-full bg-[#1F5F97]/[0.10] px-3 py-1 text-xs font-extrabold text-[#1F5F97]">2</span>
          </div>
          <div className="space-y-2 md:space-y-3">
            {events.map(([time, title], index) => (
              <div
                key={time}
                className={`rounded-2xl border p-3 md:p-4 ${
                  index === 1 ? 'border-[#1F5F97]/30 bg-[#1F5F97]/[0.06] shadow-[0_4px_16px_rgba(31,95,151,0.08)]' : 'border-slate-200 bg-slate-50'
                }`}
              >
                <p className="text-xs font-bold text-slate-500 sm:text-sm">{time}</p>
                <p className="mt-1 text-sm font-extrabold text-slate-900 sm:text-base">{title}</p>
              </div>
            ))}
          </div>
        </GlassPanel>

        <GlassPanel className="grid gap-4 p-4 sm:p-5 md:gap-6 md:p-7 md:grid-cols-[1fr_1.05fr]">
          <div>
            <div className="mb-4 flex items-center gap-2 text-[#1F5F97] md:mb-8">
              <UserCheck className="h-5 w-5" />
              <span className="text-sm font-extrabold">Human Review</span>
            </div>
            <p className="text-base font-bold text-slate-500 md:text-lg">10:37:42</p>
            <h3 className="mt-2 text-2xl font-extrabold tracking-[-0.03em] text-slate-900 sm:text-3xl md:mt-3 md:text-4xl">핸드폰 사용 확인</h3>
            <p className="mt-3 max-w-sm text-sm font-semibold leading-6 text-slate-600 sm:text-base sm:leading-7 md:mt-5">
              AI가 정리한 이벤트를 바탕으로 감독관이 최종 판단합니다.
            </p>
          </div>
          <div className="relative h-32 overflow-hidden rounded-[28px] border border-slate-200 bg-[radial-gradient(circle_at_50%_50%,rgba(31,95,151,0.10),rgba(248,250,252,0.6))] sm:h-40 md:h-auto">
            <div className="absolute inset-4 rounded-[24px] border border-[#1F5F97]/15 bg-white/60 md:inset-8" />
            <ListChecks className="absolute left-1/2 top-1/2 h-12 w-12 -translate-x-1/2 -translate-y-1/2 text-[#1F5F97] md:h-16 md:w-16" />
          </div>
          <button type="button" className="flex items-center justify-center gap-2 rounded-2xl bg-[#1F5F97] px-4 py-3 text-base font-extrabold text-white shadow-[0_8px_24px_rgba(31,95,151,0.18)] md:gap-3 md:px-5 md:py-4 md:text-lg">
            <CheckCircle2 className="h-5 w-5 md:h-6 md:w-6" />
            부정행위 확정
          </button>
          <button type="button" className="flex items-center justify-center gap-2 rounded-2xl border border-slate-200 bg-white px-4 py-3 text-base font-extrabold text-slate-700 md:gap-3 md:px-5 md:py-4 md:text-lg">
            <XCircle className="h-5 w-5 md:h-6 md:w-6" />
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
            className="mx-auto max-w-[980px] text-[clamp(1.6rem,4.6vw,5.25rem)] font-extrabold leading-[1.04] tracking-[-0.03em] text-slate-900"
            style={{ wordBreak: 'keep-all', overflowWrap: 'normal' }}
          >
            {renderSlideTitle(slide, currentIndex)}
          </h2>
          <p className="mx-auto mt-3 max-w-2xl px-4 text-sm font-semibold leading-6 text-slate-600 sm:text-base sm:leading-7 md:mt-4 md:text-xl md:leading-8">{slide.description}</p>
        </div>
      ) : null}

      <div className="relative min-h-0 flex-1">
        <FeatureVisual visual={slide.visual} />
      </div>

      {showControls ? (
        <div className={`relative z-10 mt-4 flex items-center justify-center gap-3 ${compact ? 'scale-90' : ''}`}>
          <button
            type="button"
            onClick={() => move(-1)}
            aria-label="이전 장면"
            className="grid h-10 w-10 place-items-center rounded-full border border-slate-200 bg-white text-slate-600 transition hover:border-[#1F5F97]/40 hover:bg-[#1F5F97]/[0.06] hover:text-[#1F5F97]"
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
                className={`h-2 rounded-full transition-all duration-300 ${index === currentIndex ? 'w-8 bg-[#1F5F97]' : 'w-2 bg-slate-300'}`}
              />
            ))}
          </div>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label="다음 장면"
            className="grid h-10 w-10 place-items-center rounded-full border border-slate-200 bg-white text-slate-600 transition hover:border-[#1F5F97]/40 hover:bg-[#1F5F97]/[0.06] hover:text-[#1F5F97]"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      ) : null}
    </div>
  );
}
