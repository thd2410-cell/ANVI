'use client';

import type { IconType } from 'react-icons';
import { FiClipboard, FiCpu, FiUserCheck } from 'react-icons/fi';

type FlowCardsProps = {
  opacity: number;
};

type FlowCard = {
  step: string;
  icon: IconType;
  title: string;
  body: string;
};

const FLOW_CARDS: FlowCard[] = [
  {
    step: 'STEP 1',
    icon: FiCpu,
    title: '온디바이스 분석',
    body: '시험 영상을 AI가 먼저 분석합니다'
  },
  {
    step: 'STEP 2',
    icon: FiClipboard,
    title: '이벤트 기반 기록',
    body: 'AI가 의심 순간만 이벤트로 저장합니다'
  },
  {
    step: 'STEP 3',
    icon: FiUserCheck,
    title: '감독관 검토',
    body: '감독관은 정리된 이벤트만 검토합니다'
  }
];

export function FlowCards({ opacity }: FlowCardsProps) {
  return (
    <section
      className="pointer-events-none absolute left-1/2 top-[52%] z-30 block w-[min(86vw,1240px)] -translate-x-1/2 px-5 transition-opacity duration-700"
      style={{
        opacity,
        transform: `translate3d(-50%, ${(1 - opacity) * 14}px, 0)`
      }}
      aria-hidden={opacity < 0.02}
    >
      <div className="mb-5 flex items-center justify-center gap-4">
        <span className="h-px w-14 bg-gradient-to-r from-transparent to-[#1F5F97]/40" />
        <p className="text-xs font-extrabold uppercase tracking-[0.42em] text-[#1F5F97]">ANVI FLOW</p>
        <span className="h-px w-14 bg-gradient-to-l from-transparent to-[#1F5F97]/40" />
      </div>

      <div className="relative grid grid-cols-1 gap-4 sm:grid-cols-2 sm:gap-5 md:grid-cols-3 md:gap-6 lg:gap-8">
        <div className="pointer-events-none absolute left-[18%] right-[18%] top-1/2 hidden h-px bg-gradient-to-r from-transparent via-[#1F5F97]/20 to-transparent lg:block" />
        {FLOW_CARDS.map((card) => {
          const Icon = card.icon;

          return (
            <article
              key={card.title}
              className="pointer-events-auto relative min-h-[180px] rounded-[24px] border border-slate-200 bg-white px-5 py-6 text-center shadow-[0_8px_24px_rgba(15,23,42,0.04)] transition duration-300 hover:-translate-y-1 hover:shadow-[0_12px_32px_rgba(31,95,151,0.10)] sm:min-h-[200px] sm:px-6 sm:py-7 md:min-h-[220px] md:px-7 md:py-8"
            >
              <span className="absolute -top-3 left-1/2 -translate-x-1/2 rounded-full bg-[#1F5F97] px-3 py-1 text-xs font-extrabold tracking-wider text-white shadow-[0_4px_12px_rgba(31,95,151,0.25)]">
                {card.step}
              </span>
              <div className="pointer-events-none absolute inset-x-12 bottom-0 h-16 translate-y-1/2 rounded-full bg-[#1F5F97]/[0.05] blur-2xl" />
              <div className="relative mx-auto grid h-14 w-14 place-items-center rounded-2xl bg-[#1F5F97] text-white shadow-[0_8px_20px_rgba(31,95,151,0.25)]">
                <Icon className="h-6 w-6" aria-hidden="true" />
              </div>
              <h2 className="relative mt-5 text-2xl font-extrabold tracking-[-0.02em] text-slate-900">{card.title}</h2>
              <p className="relative mt-3 text-base font-semibold leading-7 text-slate-600">{card.body}</p>
            </article>
          );
        })}
      </div>

    </section>
  );
}
