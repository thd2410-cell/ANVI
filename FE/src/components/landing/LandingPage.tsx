'use client';

import { AdminWebShowcase } from '@components/AdminWebShowcase';

import { AnviInteractiveHero } from './AnviInteractiveHero';

export function LandingPage({ onLoginClick }: { onLoginClick: () => void }) {
  return (
    <main className="min-h-screen overflow-x-hidden bg-[#020817] text-white">
      <AnviInteractiveHero onLoginClick={onLoginClick} />

      <section className="border-t border-white/8 bg-[#06111f]">
        <div className="mx-auto grid max-w-7xl gap-6 px-5 py-20 md:px-8 lg:grid-cols-3">
          {[
            ['실시간 이상행동 감지', '시험 중 시선 이탈, 얼굴 미검출, 보조기기 노출 이벤트를 빠르게 감지합니다.'],
            ['온디바이스 기반 분석', '민감한 시험 영상을 그대로 재검토하지 않고 이벤트 중심으로 운영 흐름을 단축합니다.'],
            ['관리자 웹 운영 도구', '대시보드, 실시간 감독, 감지 이력, 개별 리포트를 하나의 흐름으로 이어서 확인합니다.']
          ].map(([title, description]) => (
            <article key={title} className="rounded-[2rem] border border-white/10 bg-white/[0.04] p-6">
              <p className="text-sm font-semibold text-white">{title}</p>
              <p className="mt-3 text-sm leading-7 text-slate-300">{description}</p>
            </article>
          ))}
        </div>
      </section>

      <AdminWebShowcase />
    </main>
  );
}
