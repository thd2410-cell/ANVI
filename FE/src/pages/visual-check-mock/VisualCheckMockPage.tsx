import { useEffect, useMemo, useState } from 'react';
import { LuMinus, LuPlus, LuRefreshCcw } from 'react-icons/lu';

import { AnimatedNumberText } from '@shared/ui/AnimatedNumberText';

const rows = [
  { name: '종료시험 A', tone: 'bg-rose-50 text-rose-700' },
  { name: '종료시험 B', tone: 'bg-slate-100 text-slate-700' },
  { name: '종료시험 C', tone: 'bg-amber-50 text-amber-700' }
];

function clamp(value: number, min: number, max: number) {
  return Math.min(max, Math.max(min, value));
}

export function VisualCheckMockPage() {
  const [count, setCount] = useState(0);

  useEffect(() => {
    const intervalId = window.setInterval(() => {
      setCount((current) => (current + 1) % 21);
    }, 1300);

    return () => window.clearInterval(intervalId);
  }, []);

  const summary = useMemo(
    () => ({
      confirmed: count % 8,
      falsePositive: (count * 2) % 7,
      pending: clamp(10 - (count % 13), 0, 10),
      percent: 70 + ((count * 3) % 28)
    }),
    [count]
  );

  return (
    <main className="min-h-screen bg-[#F5F7FB] px-6 py-8 text-slate-950">
      <div className="mx-auto flex w-full max-w-5xl flex-col gap-5">
        <header className="flex flex-col gap-4 rounded-2xl border border-slate-200 bg-white px-6 py-5 shadow-[0_12px_32px_rgba(15,23,42,0.05)] sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <img src="/images/logo2.png" alt="ANVI" className="h-14 w-14 rounded-xl object-contain ring-1 ring-slate-100" />
            <div>
              <p className="text-sm font-extrabold text-blue-600">ANVI</p>
              <h1 className="mt-1 text-3xl font-black text-slate-950">표시 확인 목업</h1>
              <p className="mt-1 text-sm font-semibold text-slate-500">파비콘: logo2.png / 페이지 타이틀: ANVI / 숫자 애니메이션 확인</p>
            </div>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setCount((current) => Math.max(0, current - 1))}
              className="inline-flex h-10 items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 text-sm font-bold text-slate-700 transition hover:bg-slate-50"
            >
              <LuMinus className="h-4 w-4" />
              감소
            </button>
            <button
              type="button"
              onClick={() => setCount((current) => current + 1)}
              className="inline-flex h-10 items-center gap-2 rounded-lg bg-blue-600 px-3 text-sm font-bold text-white transition hover:bg-blue-700"
            >
              <LuPlus className="h-4 w-4" />
              증가
            </button>
            <button
              type="button"
              onClick={() => setCount(0)}
              className="inline-flex h-10 items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 text-sm font-bold text-slate-700 transition hover:bg-slate-50"
            >
              <LuRefreshCcw className="h-4 w-4" />
              초기화
            </button>
          </div>
        </header>

        <section className="grid grid-cols-1 gap-4 md:grid-cols-4">
          <MetricCard label="확정 위반" value={`${summary.confirmed}건`} tone="text-rose-600" />
          <MetricCard label="오탐" value={`${summary.falsePositive}건`} tone="text-slate-700" />
          <MetricCard label="검토 대기" value={`${summary.pending}건`} tone="text-amber-600" />
          <MetricCard label="정확도" value={`${summary.percent}%`} tone="text-blue-600" />
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-[0_10px_26px_rgba(15,23,42,0.04)]">
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-2xl font-black text-slate-950">종료시험관리 숫자 표시 확인</h2>
            <span className="inline-flex items-center rounded-full bg-slate-100 px-3 py-1 text-base font-extrabold text-slate-700">
              전체&nbsp;
              <AnimatedNumberText value={`${count}건`} />
            </span>
          </div>

          <div className="mt-4 overflow-hidden rounded-2xl border border-slate-200">
            <div className="grid grid-cols-[1.4fr_1fr_1fr_1fr] bg-slate-50 px-5 py-3 text-base font-extrabold text-slate-500">
              <span>시험</span>
              <span>확정 위반</span>
              <span>오탐</span>
              <span>검토 대기</span>
            </div>
            <div className="divide-y divide-slate-100">
              {rows.map((row, index) => (
                <div key={row.name} className="grid min-h-16 grid-cols-[1.4fr_1fr_1fr_1fr] items-center px-5 py-3 text-base font-semibold text-slate-700">
                  <span className="text-xl font-extrabold text-slate-900">{row.name}</span>
                  <span className={`inline-flex w-fit rounded-full px-3 py-1 text-base font-extrabold ${row.tone}`}>
                    <AnimatedNumberText value={`${(count + index) % 5}건`} />
                  </span>
                  <span className="inline-flex w-fit rounded-full bg-slate-100 px-3 py-1 text-base font-extrabold text-slate-700">
                    <AnimatedNumberText value={`${(count * 2 + index) % 4}건`} />
                  </span>
                  <span className="inline-flex w-fit rounded-full bg-amber-50 px-3 py-1 text-base font-extrabold text-amber-700">
                    <AnimatedNumberText value={`${(count * 3 + index) % 6}건`} />
                  </span>
                </div>
              ))}
            </div>
          </div>
        </section>
      </div>
    </main>
  );
}

function MetricCard({ label, value, tone }: { label: string; value: string; tone: string }) {
  return (
    <article className="rounded-2xl border border-slate-200 bg-white px-5 py-4 shadow-[0_10px_26px_rgba(15,23,42,0.04)]">
      <p className="text-base font-semibold text-slate-500">{label}</p>
      <p className={`mt-1 text-3xl font-bold tracking-tight ${tone}`}>
        <AnimatedNumberText value={value} />
      </p>
    </article>
  );
}
