'use client';

import type { IconType } from 'react-icons';
import { FiClipboard, FiCpu, FiUserCheck } from 'react-icons/fi';

type FlowCardsProps = {
  opacity: number;
};

type FlowCard = {
  icon: IconType;
  title: string;
  body: string;
};

const FLOW_CARDS: FlowCard[] = [
  {
    icon: FiCpu,
    title: 'On-device 분석',
    body: '영상은 기기 안에서 먼저 분석'
  },
  {
    icon: FiClipboard,
    title: '이벤트 기반 로그',
    body: '의심 상황만 이벤트로 기록'
  },
  {
    icon: FiUserCheck,
    title: '감독 관리 뷰',
    body: '감독관이 필요한 순간만 확인'
  }
];

export function FlowCards({ opacity }: FlowCardsProps) {
  return (
    <section
      className="pointer-events-none absolute left-1/2 top-[52%] z-30 hidden w-[min(86vw,1240px)] -translate-x-1/2 px-5 transition-opacity duration-700 md:block"
      style={{
        opacity,
        transform: `translate3d(-50%, ${(1 - opacity) * 14}px, 0)`
      }}
      aria-hidden={opacity < 0.02}
    >
      <div className="mb-5 flex items-center justify-center gap-4">
        <span className="h-px w-14 bg-gradient-to-r from-transparent to-cyan-200/45" />
        <p className="text-xs font-extrabold uppercase tracking-[0.42em] text-cyan-100/75">ANVI FLOW</p>
        <span className="h-px w-14 bg-gradient-to-l from-transparent to-cyan-200/45" />
      </div>

      <div className="relative grid grid-cols-3 gap-6 lg:gap-8">
        <div className="pointer-events-none absolute left-[18%] right-[18%] top-1/2 hidden h-px bg-gradient-to-r from-transparent via-cyan-200/24 to-transparent lg:block" />
        {FLOW_CARDS.map((card) => {
          const Icon = card.icon;

          return (
            <article
              key={card.title}
              className="relative min-h-[184px] rounded-[24px] border border-cyan-300/28 bg-slate-900/[0.48] px-7 py-7 text-center shadow-[0_0_0_1px_rgba(255,255,255,0.025)_inset,0_22px_70px_rgba(2,6,23,0.42),0_0_30px_rgba(56,189,248,0.06)] backdrop-blur-[16px]"
            >
              <div className="pointer-events-none absolute inset-x-12 bottom-0 h-16 translate-y-1/2 rounded-full bg-cyan-300/10 blur-2xl" />
              <div className="relative mx-auto grid h-12 w-12 place-items-center rounded-full border border-cyan-300/42 bg-cyan-950/24 text-cyan-200 shadow-[0_0_22px_rgba(125,211,252,0.12)]">
                <Icon className="h-5 w-5" aria-hidden="true" />
              </div>
              <h2 className="relative mt-5 text-2xl font-extrabold tracking-[-0.02em] text-slate-50">{card.title}</h2>
              <p className="relative mt-3 text-base font-semibold leading-7 text-slate-300">{card.body}</p>
            </article>
          );
        })}
      </div>
    </section>
  );
}
