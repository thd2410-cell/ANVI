'use client';

import { motion } from 'framer-motion';

type FeatureSummaryProps = {
  onLoginClick: () => void;
};

const SUMMARY_CARDS = [
  {
    title: '온디바이스 우선 분석',
    body: '민감한 영상 데이터를 먼저 기기 내부에서 분석해 서버 전송 부담과 개인정보 리스크를 줄입니다.'
  },
  {
    title: '이벤트 기반 기록',
    body: '정상 구간은 생략하고, 지정된 시나리오에 해당하는 이벤트만 로그로 남깁니다.'
  },
  {
    title: '감독관 중심 검토',
    body: 'AI 판단을 최종 확정으로 단정하지 않고, 감독관이 필요한 순간을 빠르게 확인할 수 있게 돕습니다.'
  }
];

export function FeatureSummary({ onLoginClick }: FeatureSummaryProps) {
  return (
    <section className="relative min-h-screen overflow-hidden bg-[#020617] px-6 py-24 text-white">
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_50%_38%,rgba(14,165,233,0.2),transparent_32%),linear-gradient(180deg,#020617_0%,#030712_54%,#020617_100%)]" />
        <div className="pointer-events-none absolute inset-0 bg-[linear-gradient(90deg,rgba(148,163,184,0.035)_1px,transparent_1px),linear-gradient(180deg,rgba(148,163,184,0.035)_1px,transparent_1px)] bg-[size:88px_88px] opacity-25" />

      <motion.div
        initial={{ opacity: 0, y: 44, scale: 0.985 }}
        whileInView={{ opacity: 1, y: 0, scale: 1 }}
        viewport={{ amount: 0.2, once: false }}
        transition={{ duration: 0.58, ease: 'easeOut' }}
        className="relative z-10 mx-auto flex min-h-[calc(100vh-12rem)] max-w-7xl flex-col items-center justify-center text-center"
      >
          <p className="text-xs font-extrabold uppercase tracking-[0.42em] text-cyan-200/80">ANVI PRINCIPLE</p>
          <h2 className="mt-6 text-[clamp(2rem,4.4vw,4.7rem)] font-extrabold leading-[1.08] tracking-normal text-slate-50">
            <span className="block whitespace-nowrap">ANVI는 모든 순간을 감시하지 않습니다.</span>
            <span className="mt-2 block whitespace-nowrap">필요한 순간만 정확히 기록합니다.</span>
          </h2>

          <button
            type="button"
            onClick={onLoginClick}
            className="pointer-events-auto relative z-30 mt-10 inline-flex cursor-pointer select-none items-center justify-center rounded-full border border-cyan-100/70 bg-cyan-200 px-8 py-4 text-base font-extrabold text-slate-950 shadow-[0_0_0_1px_rgba(255,255,255,0.24),0_18px_46px_rgba(14,165,233,0.34)] transition hover:bg-cyan-100 hover:shadow-[0_0_0_1px_rgba(255,255,255,0.32),0_22px_54px_rgba(14,165,233,0.42)] focus:outline-none focus:ring-4 focus:ring-cyan-200/35 active:scale-[0.98]"
          >
            로그인
          </button>

          <div className="mt-14 grid w-full grid-cols-1 gap-5 md:grid-cols-3 lg:gap-7">
            {SUMMARY_CARDS.map((card) => (
              <article
                key={card.title}
                className="rounded-[24px] border border-cyan-200/20 bg-slate-950/42 px-7 py-8 shadow-[0_20px_70px_rgba(2,6,23,0.45),0_0_36px_rgba(56,189,248,0.07)] backdrop-blur-[18px]"
              >
                <h3 className="text-xl font-extrabold text-slate-50">{card.title}</h3>
                <p className="mx-auto mt-4 max-w-[340px] text-base font-medium leading-7 text-slate-300">{card.body}</p>
              </article>
            ))}
          </div>
      </motion.div>
    </section>
  );
}
