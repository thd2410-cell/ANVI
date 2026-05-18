'use client';

import { useEffect, useState } from 'react';

import FeatureCarousel from './FeatureCarousel';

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

function getFeatureIndex(progress: number) {
  if (progress >= 0.86) {
    return 3;
  }

  if (progress >= 0.72) {
    return 2;
  }

  if (progress >= 0.56) {
    return 1;
  }

  return 0;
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

function DeviceScreen({ progress }: { progress: number }) {
  const featureIndex = getFeatureIndex(progress);
  const guideOpacity = clamp(1 - range(progress, 0.34, 0.44));

  return (
    <div className="absolute inset-[10px] overflow-hidden rounded-[26px] border border-slate-200 bg-white">
      <div className="absolute inset-0 bg-[linear-gradient(180deg,rgba(248,250,252,0.6),rgba(255,255,255,0)),radial-gradient(circle_at_50%_0%,rgba(31,95,151,0.07),transparent_36%)]" />
      <div className="absolute inset-x-6 top-14 h-px bg-gradient-to-r from-transparent via-[#1F5F97]/35 to-transparent" style={{ opacity: guideOpacity }} />
      <div className="absolute inset-x-0 top-[42%] h-px bg-slate-200" style={{ opacity: guideOpacity }} />
      <div className="absolute inset-y-12 left-1/2 w-px bg-slate-200" style={{ opacity: guideOpacity }} />
      <FeatureCarousel activeIndex={featureIndex} compact showCopy={false} className="relative z-10" />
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
        className="relative rounded-[32px] border bg-gradient-to-b from-white to-slate-50"
        style={{
          aspectRatio: '9 / 19.5',
          borderColor: `rgba(15, 23, 42, ${0.08 + frameDraw * 0.10})`,
          boxShadow: `0 ${12 + consoleGlow * 8}px ${30 + consoleGlow * 20}px rgba(15, 23, 42, ${0.06 + consoleGlow * 0.04}), 0 0 ${16 + consoleGlow * 12}px rgba(31, 95, 151, ${0.05 + consoleGlow * 0.06})`
        }}
      >
        <div className="absolute -right-2 top-[21%] h-16 w-px rounded-full bg-gradient-to-b from-transparent via-slate-300 to-transparent" />
        <div className="absolute -right-2 top-[36%] h-11 w-px rounded-full bg-gradient-to-b from-transparent via-slate-300 to-transparent" />
        <div className="absolute -right-5 bottom-[18%] top-[18%] w-px bg-gradient-to-b from-transparent via-[#1F5F97]/20 to-transparent" />
        <div className="absolute left-1/2 top-4 z-30 h-2 w-2 -translate-x-1/2 rounded-full border border-slate-300 bg-slate-100" />

        <svg className="absolute inset-0 h-full w-full overflow-visible" viewBox="0 0 360 780" role="presentation">
          <path
            d="M42 3 H318 Q357 3 357 42 V738 Q357 777 318 777 H42 Q3 777 3 738 V42 Q3 3 42 3"
            fill="none"
            stroke="rgba(31, 95, 151, 0.55)"
            strokeWidth="1.2"
            strokeDasharray={FRAME_PATH_LENGTH}
            strokeDashoffset={FRAME_PATH_LENGTH - frameDraw * FRAME_PATH_LENGTH}
          />
          <path d="M28 104 V48 Q28 28 50 28 H104" fill="none" stroke="rgba(100,116,139,0.5)" strokeWidth="1" opacity={frameDraw} />
          <path d="M332 108 V48 Q332 28 310 28 H256" fill="none" stroke="rgba(31,95,151,0.4)" strokeWidth="1" opacity={frameDraw} />
          <path d="M332 674 V732 Q332 752 310 752 H252" fill="none" stroke="rgba(100,116,139,0.4)" strokeWidth="1" opacity={frameDraw} />
          <path d="M28 674 V732 Q28 752 50 752 H108" fill="none" stroke="rgba(31,95,151,0.35)" strokeWidth="1" opacity={frameDraw} />
        </svg>

        <DeviceScreen progress={progress} />
      </div>
    </div>
  );
}
