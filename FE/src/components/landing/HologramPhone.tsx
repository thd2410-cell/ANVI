'use client';

import { useEffect, useState } from 'react';

type HologramPhoneProps = {
  progress: number;
  reducedMotion: boolean;
};

type PhonePose = {
  progress: number;
  x: number;
  y: number;
  scale: number;
  rotateX: number;
  rotateY: number;
  opacity: number;
};

const FRAME_PATH_LENGTH = 2080;

const PHONE_POSES: PhonePose[] = [
  { progress: 0, x: 0, y: -104, scale: 0.72, rotateX: 0, rotateY: 0, opacity: 0 },
  { progress: 0.3, x: 0, y: -86, scale: 0.76, rotateX: 0, rotateY: 0, opacity: 0 },
  { progress: 0.36, x: 0, y: -20, scale: 0.9, rotateX: 0.4, rotateY: 0, opacity: 0 },
  { progress: 0.42, x: -220, y: 0, scale: 0.96, rotateX: 0.8, rotateY: 0, opacity: 1 },
  { progress: 0.56, x: -220, y: 0, scale: 0.96, rotateX: 0.8, rotateY: 0, opacity: 1 },
  { progress: 0.61, x: 220, y: 0, scale: 0.98, rotateX: 0.8, rotateY: 0, opacity: 1 },
  { progress: 0.72, x: 220, y: 0, scale: 0.98, rotateX: 0.8, rotateY: 0, opacity: 1 },
  { progress: 0.77, x: -220, y: 0, scale: 0.94, rotateX: 0.8, rotateY: 0, opacity: 1 },
  { progress: 0.86, x: -220, y: 0, scale: 0.94, rotateX: 0.8, rotateY: 0, opacity: 1 },
  { progress: 0.91, x: 220, y: 0, scale: 0.92, rotateX: 0.8, rotateY: 0, opacity: 0.9 },
  { progress: 0.985, x: 220, y: 0, scale: 0.92, rotateX: 0.8, rotateY: 0, opacity: 0.9 },
  { progress: 1, x: 220, y: 0, scale: 0.92, rotateX: 0.8, rotateY: 0, opacity: 0 }
];

function clamp(value: number, min = 0, max = 1) {
  return Math.min(max, Math.max(min, value));
}

function lerp(start: number, end: number, amount: number) {
  return start + (end - start) * amount;
}

function range(progress: number, start: number, end: number) {
  if (end <= start) {
    return progress >= end ? 1 : 0;
  }

  return clamp((progress - start) / (end - start));
}

function easeInOut(amount: number) {
  return amount * amount * (3 - 2 * amount);
}

function panelOpacity(progress: number, start: number, end: number) {
  const fade = Math.min(0.035, (end - start) * 0.32);
  const fadeIn = range(progress, start, start + fade);
  const fadeOut = 1 - range(progress, end - fade, end);

  return clamp(Math.min(fadeIn, fadeOut));
}

function getPose(progress: number) {
  const p = clamp(progress);

  for (let index = 0; index < PHONE_POSES.length - 1; index += 1) {
    const current = PHONE_POSES[index];
    const next = PHONE_POSES[index + 1];

    if (p >= current.progress && p <= next.progress) {
      const amount = easeInOut(clamp((p - current.progress) / (next.progress - current.progress)));
      return {
        x: lerp(current.x, next.x, amount),
        y: lerp(current.y, next.y, amount),
        scale: lerp(current.scale, next.scale, amount),
        rotateX: lerp(current.rotateX, next.rotateX, amount),
        rotateY: lerp(current.rotateY, next.rotateY, amount),
        opacity: lerp(current.opacity, next.opacity, amount)
      };
    }
  }

  return PHONE_POSES[PHONE_POSES.length - 1];
}

function useViewportBand() {
  const [band, setBand] = useState<'mobile' | 'tablet' | 'desktop'>('desktop');

  useEffect(() => {
    const update = () => {
      if (window.innerWidth <= 768) {
        setBand('mobile');
        return;
      }

      if (window.innerWidth < 1100) {
        setBand('tablet');
        return;
      }

      setBand('desktop');
    };

    update();
    window.addEventListener('resize', update);
    return () => window.removeEventListener('resize', update);
  }, []);

  return band;
}

function StatusChip({ children, active = false }: { children: string; active?: boolean }) {
  return (
    <div
      className={`rounded-full border px-3 py-1.5 text-[10px] font-bold leading-none ${
        active
          ? 'border-cyan-200/50 bg-cyan-200/14 text-cyan-50 shadow-[0_0_18px_rgba(125,211,252,0.22)]'
          : 'border-slate-200/12 bg-slate-900/28 text-slate-300'
      }`}
    >
      {children}
    </div>
  );
}

function AnalysisPanel({ opacity }: { opacity: number }) {
  return (
    <div className="absolute inset-0 transition-opacity duration-500" style={{ opacity }}>
      <div className="h-full w-full overflow-hidden rounded-[26px] border border-cyan-100/20 bg-slate-950/20 shadow-[0_0_30px_rgba(125,211,252,0.14),inset_0_0_24px_rgba(125,211,252,0.06)]">
        <img
          src="/images/ondevice2.png"
          alt=""
          className="h-full w-full rounded-[26px] object-cover"
        />
      </div>
    </div>
  );
}

function ReasoningPanel({ opacity }: { opacity: number }) {
  return (
    <div className="absolute inset-0 transition-opacity duration-500" style={{ opacity }}>
      <div className="h-full w-full overflow-hidden rounded-[26px] border border-cyan-100/20 bg-slate-950/20 shadow-[0_0_30px_rgba(125,211,252,0.14),inset_0_0_24px_rgba(125,211,252,0.06)]">
        <img
          src="/images/vlm2.png"
          alt=""
          className="h-full w-full rounded-[26px] object-cover"
        />
      </div>
    </div>
  );
}

function EventPanel({ opacity }: { opacity: number }) {
  return (
    <div className="absolute inset-0 transition-opacity duration-500" style={{ opacity }}>
      <div className="h-full w-full overflow-hidden rounded-[26px] border border-cyan-100/20 bg-slate-950/20 shadow-[0_0_30px_rgba(125,211,252,0.14),inset_0_0_24px_rgba(125,211,252,0.06)]">
        <img
          src="/images/face.png"
          alt=""
          className="h-full w-full rounded-[26px] object-cover"
        />
      </div>
    </div>
  );
}

function ReviewPanel({ opacity }: { opacity: number }) {
  return (
    <div className="absolute inset-0 transition-opacity duration-500" style={{ opacity }}>
      <div className="h-full w-full overflow-hidden rounded-[26px] border border-cyan-100/20 bg-slate-950/20 shadow-[0_0_30px_rgba(125,211,252,0.14),inset_0_0_24px_rgba(125,211,252,0.06)]">
        <img
          src="/images/proctor.png"
          alt=""
          className="h-full w-full rounded-[26px] object-cover"
        />
      </div>
    </div>
  );
}

function DeviceScreen({ progress }: { progress: number }) {
  const analysisOpacity = panelOpacity(progress, 0.36, 0.56);
  const reasoningOpacity = panelOpacity(progress, 0.56, 0.72);
  const eventOpacity = panelOpacity(progress, 0.72, 0.86);
  const reviewOpacity = panelOpacity(progress, 0.86, 1);
  const guideOpacity = clamp(1 - analysisOpacity);

  return (
    <div className="absolute inset-[10px] overflow-hidden rounded-[26px] border border-cyan-200/24 bg-slate-950/[0.24]">
      <div className="absolute inset-0 bg-[linear-gradient(180deg,rgba(15,23,42,0.1),rgba(15,23,42,0.02)),radial-gradient(circle_at_50%_0%,rgba(125,211,252,0.16),transparent_34%)]" />
      <div className="absolute inset-x-6 top-14 h-px bg-gradient-to-r from-transparent via-cyan-100/38 to-transparent" style={{ opacity: guideOpacity }} />
      <div className="absolute inset-x-0 top-[42%] h-px bg-cyan-100/10" style={{ opacity: guideOpacity }} />
      <div className="absolute inset-y-12 left-1/2 w-px bg-cyan-100/[0.05]" style={{ opacity: guideOpacity }} />
      <AnalysisPanel opacity={analysisOpacity} />
      <ReasoningPanel opacity={reasoningOpacity} />
      <EventPanel opacity={eventOpacity} />
      <ReviewPanel opacity={reviewOpacity} />
    </div>
  );
}

export function HologramPhone({ progress, reducedMotion }: HologramPhoneProps) {
  const band = useViewportBand();
  const pose = getPose(progress);
  const frameDraw = Math.max(0.28, range(progress, 0.04, 0.28));
  const consoleGlow = (0.38 + range(progress, 0.34, 0.72) * 0.62) * (1 - range(progress, 0.9, 1) * 0.45);

  let x = pose.x;
  let y = pose.y;
  let scale = pose.scale;
  let rotateX = reducedMotion ? 0 : pose.rotateX;
  let rotateY = reducedMotion ? 0 : pose.rotateY;
  let opacity = pose.opacity;

  if (band === 'tablet') {
    x *= 0.62;
    scale *= 0.84;
  }

  if (band === 'mobile') {
    x = 0;
    y = progress >= 0.86 ? -138 : progress >= 0.34 ? 58 : -88;
    scale = progress >= 0.86 ? 0.56 : 0.66;
    rotateX = reducedMotion ? 0 : rotateX * 0.45;
    rotateY = reducedMotion ? 0 : rotateY * 0.4;
    opacity = progress >= 0.86 ? 0.28 : opacity;
  }

  return (
    <div
      className="pointer-events-none absolute left-1/2 top-1/2 z-20 w-[min(72vw,352px)] md:w-[336px] lg:w-[352px]"
      style={{
        opacity,
        transform: `translate3d(-50%, -50%, 0) translate3d(${x}px, ${y}px, 0) perspective(900px) rotateX(${rotateX}deg) rotateY(${rotateY}deg) scale(${scale})`
      }}
      aria-hidden={opacity < 0.02}
    >
      <div
        className="relative rounded-[32px] border bg-gradient-to-b from-slate-900/[0.16] to-slate-900/[0.04]"
        style={{
          aspectRatio: '9 / 19.5',
          borderColor: `rgba(226, 232, 240, ${0.16 + frameDraw * 0.56})`,
          boxShadow: `0 0 ${20 + consoleGlow * 24}px rgba(125, 211, 252, ${0.12 + consoleGlow * 0.16}), inset 0 0 24px rgba(125, 211, 252, ${0.04 + consoleGlow * 0.06})`
        }}
      >
        <div className="absolute -right-2 top-[21%] h-16 w-px rounded-full bg-gradient-to-b from-transparent via-cyan-100/55 to-transparent" />
        <div className="absolute -right-2 top-[36%] h-11 w-px rounded-full bg-gradient-to-b from-transparent via-white/42 to-transparent" />
        <div className="absolute -right-5 bottom-[18%] top-[18%] w-px bg-gradient-to-b from-transparent via-cyan-200/22 to-transparent" />
        <div className="absolute left-1/2 top-4 z-30 h-2 w-2 -translate-x-1/2 rounded-full border border-cyan-50/28 bg-slate-100/80 shadow-[0_0_16px_rgba(226,232,240,0.42)]" />

        <svg className="absolute inset-0 h-full w-full overflow-visible" viewBox="0 0 360 780" role="presentation">
          <path
            d="M42 3 H318 Q357 3 357 42 V738 Q357 777 318 777 H42 Q3 777 3 738 V42 Q3 3 42 3"
            fill="none"
            stroke="rgba(125, 211, 252, 0.72)"
            strokeWidth="1.2"
            strokeDasharray={FRAME_PATH_LENGTH}
            strokeDashoffset={FRAME_PATH_LENGTH - frameDraw * FRAME_PATH_LENGTH}
          />
          <path d="M28 104 V48 Q28 28 50 28 H104" fill="none" stroke="rgba(248,250,252,0.64)" strokeWidth="1" opacity={frameDraw} />
          <path d="M332 108 V48 Q332 28 310 28 H256" fill="none" stroke="rgba(103,232,249,0.42)" strokeWidth="1" opacity={frameDraw} />
          <path d="M332 674 V732 Q332 752 310 752 H252" fill="none" stroke="rgba(248,250,252,0.42)" strokeWidth="1" opacity={frameDraw} />
          <path d="M28 674 V732 Q28 752 50 752 H108" fill="none" stroke="rgba(103,232,249,0.36)" strokeWidth="1" opacity={frameDraw} />
        </svg>

        <DeviceScreen progress={progress} />
      </div>
    </div>
  );
}
