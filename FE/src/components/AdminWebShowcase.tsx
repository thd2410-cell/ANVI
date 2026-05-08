'use client';

import type { ReactNode } from 'react';

type AdminScreen = {
  id: string;
  title: string;
  subtitle: string;
  render: () => ReactNode;
};

function WindowChrome() {
  return (
    <div className="flex items-center justify-between border-b border-slate-200 bg-slate-50 px-3 py-2">
      <div className="flex items-center gap-1.5">
        <span className="h-2.5 w-2.5 rounded-full bg-rose-300" />
        <span className="h-2.5 w-2.5 rounded-full bg-amber-300" />
        <span className="h-2.5 w-2.5 rounded-full bg-emerald-300" />
      </div>
      <div className="h-2 w-16 rounded-full bg-slate-200" />
    </div>
  );
}

function MiniStat({ tone = 'blue' }: { tone?: 'blue' | 'green' | 'orange' | 'red' }) {
  const toneMap = {
    blue: 'bg-sky-50 border-sky-100',
    green: 'bg-emerald-50 border-emerald-100',
    orange: 'bg-amber-50 border-amber-100',
    red: 'bg-rose-50 border-rose-100'
  };

  return (
    <div className={`rounded-xl border p-2 ${toneMap[tone]}`}>
      <div className="h-2 w-10 rounded-full bg-slate-300/70" />
      <div className="mt-2 h-5 w-12 rounded-md bg-white/80" />
      <div className="mt-2 h-1.5 w-14 rounded-full bg-slate-200" />
    </div>
  );
}

function MiniTable({ rows = 4 }: { rows?: number }) {
  return (
    <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
      <div className="grid grid-cols-[1.2fr_0.8fr_0.7fr] gap-2 border-b border-slate-200 bg-slate-50 px-3 py-2">
        <div className="h-2 rounded-full bg-slate-300/80" />
        <div className="h-2 rounded-full bg-slate-300/80" />
        <div className="h-2 rounded-full bg-slate-300/80" />
      </div>
      <div className="space-y-2 px-3 py-3">
        {Array.from({ length: rows }).map((_, index) => (
          <div key={index} className="grid grid-cols-[1.2fr_0.8fr_0.7fr] items-center gap-2">
            <div className="h-2 rounded-full bg-slate-200" />
            <div className="h-2 rounded-full bg-slate-200" />
            <div className="h-5 rounded-full bg-sky-50" />
          </div>
        ))}
      </div>
    </div>
  );
}

function MiniSidebarLayout({ children }: { children: ReactNode }) {
  return (
    <div className="flex h-full min-h-[210px]">
      <aside className="w-14 shrink-0 border-r border-slate-200 bg-slate-50 p-2">
        <div className="h-7 w-7 rounded-lg bg-sky-600" />
        <div className="mt-4 space-y-2">
          {Array.from({ length: 5 }).map((_, index) => (
            <div key={index} className="h-6 rounded-lg bg-white" />
          ))}
        </div>
      </aside>
      <div className="flex-1 bg-[#fbfdff] p-3">{children}</div>
    </div>
  );
}

function LoginMock() {
  return (
    <div className="flex min-h-[210px] items-center justify-center bg-[radial-gradient(circle_at_top,rgba(59,130,246,0.12),transparent_40%),#f8fbff] p-4">
      <div className="w-full max-w-[180px] rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="mx-auto h-10 w-10 rounded-xl bg-sky-600" />
        <div className="mx-auto mt-3 h-2 w-20 rounded-full bg-slate-300" />
        <div className="mx-auto mt-2 h-2 w-14 rounded-full bg-slate-200" />
        <div className="mt-5 space-y-2">
          <div className="h-9 rounded-xl border border-slate-200 bg-slate-50" />
          <div className="h-9 rounded-xl border border-slate-200 bg-slate-50" />
        </div>
        <div className="mt-4 h-9 rounded-xl bg-sky-600" />
      </div>
    </div>
  );
}

function DashboardMock() {
  return (
    <MiniSidebarLayout>
      <div className="space-y-3">
        <div className="grid grid-cols-3 gap-2">
          <MiniStat tone="blue" />
          <MiniStat tone="green" />
          <MiniStat tone="orange" />
        </div>
        <div className="grid grid-cols-[1.1fr_0.9fr] gap-3">
          <div className="rounded-xl border border-slate-200 bg-white p-3">
            <div className="h-2 w-20 rounded-full bg-slate-300" />
            <div className="mt-3 h-24 rounded-xl bg-slate-50" />
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-3">
            <div className="h-2 w-16 rounded-full bg-slate-300" />
            <div className="mt-3 space-y-2">
              {Array.from({ length: 4 }).map((_, index) => (
                <div key={index} className="h-8 rounded-lg bg-slate-50" />
              ))}
            </div>
          </div>
        </div>
      </div>
    </MiniSidebarLayout>
  );
}

function ExamCreateMock() {
  return (
    <MiniSidebarLayout>
      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <div className="h-3 w-24 rounded-full bg-slate-300" />
          <div className="h-8 w-16 rounded-lg bg-sky-600" />
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-3">
          <div className="grid grid-cols-2 gap-2">
            {Array.from({ length: 4 }).map((_, index) => (
              <div key={index} className="h-9 rounded-lg border border-slate-200 bg-slate-50" />
            ))}
          </div>
          <div className="mt-3 h-16 rounded-xl border border-dashed border-slate-200 bg-slate-50" />
        </div>
        <MiniTable rows={3} />
      </div>
    </MiniSidebarLayout>
  );
}

function UserManagementMock() {
  return (
    <MiniSidebarLayout>
      <div className="space-y-3">
        <div className="flex gap-2">
          <div className="h-8 flex-1 rounded-lg border border-slate-200 bg-white" />
          <div className="h-8 w-12 rounded-lg bg-sky-600" />
        </div>
        <MiniTable rows={5} />
      </div>
    </MiniSidebarLayout>
  );
}

function MonitoringMock() {
  return (
    <MiniSidebarLayout>
      <div className="space-y-3">
        <div className="grid grid-cols-2 gap-3">
          <div className="rounded-xl border border-slate-200 bg-white p-2">
            <div className="aspect-video rounded-lg bg-slate-900" />
            <div className="mt-2 flex items-center justify-between">
              <div className="h-2 w-16 rounded-full bg-slate-300" />
              <span className="rounded-full bg-emerald-50 px-2 py-1 text-[10px] font-semibold text-emerald-700">LIVE</span>
            </div>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-2">
            <div className="aspect-video rounded-lg bg-slate-900" />
            <div className="mt-2 flex items-center justify-between">
              <div className="h-2 w-16 rounded-full bg-slate-300" />
              <span className="rounded-full bg-amber-50 px-2 py-1 text-[10px] font-semibold text-amber-700">WARN</span>
            </div>
          </div>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-3">
          <div className="h-2 w-20 rounded-full bg-slate-300" />
          <div className="mt-3 space-y-2">
            {Array.from({ length: 3 }).map((_, index) => (
              <div key={index} className="flex items-center gap-2">
                <span className="h-2 w-2 rounded-full bg-rose-400" />
                <div className="h-2 flex-1 rounded-full bg-slate-200" />
              </div>
            ))}
          </div>
        </div>
      </div>
    </MiniSidebarLayout>
  );
}

function LogListMock() {
  return (
    <MiniSidebarLayout>
      <div className="space-y-3">
        <div className="grid grid-cols-3 gap-2">
          <MiniStat tone="red" />
          <MiniStat tone="orange" />
          <MiniStat tone="blue" />
        </div>
        <MiniTable rows={5} />
      </div>
    </MiniSidebarLayout>
  );
}

function ReportMock() {
  return (
    <MiniSidebarLayout>
      <div className="space-y-3">
        <div className="grid grid-cols-[0.95fr_1.05fr] gap-3">
          <div className="rounded-xl border border-slate-200 bg-white p-3">
            <div className="h-2 w-16 rounded-full bg-slate-300" />
            <div className="mt-3 h-24 rounded-xl bg-slate-50" />
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-3">
            <div className="h-2 w-20 rounded-full bg-slate-300" />
            <div className="mt-3 space-y-2">
              {Array.from({ length: 4 }).map((_, index) => (
                <div key={index} className="flex items-center justify-between rounded-lg bg-slate-50 px-2 py-2">
                  <div className="h-2 w-16 rounded-full bg-slate-300" />
                  <div className="h-5 w-12 rounded-full bg-sky-50" />
                </div>
              ))}
            </div>
          </div>
        </div>
        <MiniTable rows={3} />
      </div>
    </MiniSidebarLayout>
  );
}

const adminScreens: AdminScreen[] = [
  {
    id: 'login',
    title: '로그인 화면',
    subtitle: '관리자 인증 진입',
    render: () => <LoginMock />
  },
  {
    id: 'dashboard',
    title: '메인 대시보드',
    subtitle: '운영 현황 요약',
    render: () => <DashboardMock />
  },
  {
    id: 'exam-create',
    title: '시험/응시자 등록',
    subtitle: '시험 생성 워크플로우',
    render: () => <ExamCreateMock />
  },
  {
    id: 'user-manage',
    title: '사용자/응시자 관리',
    subtitle: '검색과 목록 관리',
    render: () => <UserManagementMock />
  },
  {
    id: 'monitoring',
    title: '실시간 모니터링',
    subtitle: '라이브 시험 감시',
    render: () => <MonitoringMock />
  },
  {
    id: 'logs',
    title: '감지 로그/결과 목록',
    subtitle: '이벤트 로그와 상태',
    render: () => <LogListMock />
  },
  {
    id: 'report',
    title: '상세 분석/리포트',
    subtitle: '개별 시험 결과 분석',
    render: () => <ReportMock />
  }
];

export function AdminWebShowcase() {
  return (
    <section className="relative overflow-hidden bg-[#f8fbff] py-20 text-slate-900 md:py-24">
      <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_top,rgba(59,130,246,0.08),transparent_28%),linear-gradient(180deg,#ffffff_0%,#f8fbff_100%)]" />
      <div className="pointer-events-none absolute inset-x-0 top-0 h-px bg-slate-200/80" />
      <div className="pointer-events-none absolute inset-x-0 bottom-0 h-px bg-slate-200/80" />

      <div className="relative mx-auto max-w-7xl px-5 md:px-8">
        <div className="mx-auto max-w-3xl text-center">
          <p className="text-xs font-semibold uppercase tracking-[0.32em] text-sky-700/80">Admin Web Showcase</p>
          <h2 className="mt-4 text-3xl font-semibold tracking-tight text-slate-900 md:text-5xl">
            관리자 웹의 전체 흐름을 화면 단위로 보여줍니다.
          </h2>
          <p className="mt-5 text-sm leading-7 text-slate-600 md:text-base">
            로그인, 대시보드, 시험 등록, 사용자 관리, 실시간 모니터링, 로그 분석, 리포트까지 이어지는 관리자 경험을
            축소된 페이지 썸네일 형식으로 정리했습니다.
          </p>
        </div>

        <div className="mt-12 scroll-smooth overflow-x-auto pb-4 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          <div className="flex min-w-max items-start gap-5 px-1">
            {adminScreens.map((screen) => (
              <article
                key={screen.id}
                className="group w-[16rem] shrink-0 transition-transform duration-300 ease-out hover:scale-[1.035]"
              >
                <div className="overflow-hidden rounded-[1.6rem] border border-slate-200 bg-white shadow-[0_18px_50px_rgba(15,23,42,0.08)]">
                  <WindowChrome />
                  <div className="bg-white p-3">
                    <div className="overflow-hidden rounded-[1rem] border border-slate-200 bg-[#f8fbff]">
                      {screen.render()}
                    </div>
                  </div>
                </div>

                <div className="px-1 pt-3">
                  <p className="text-sm font-semibold text-slate-800 transition-colors duration-200 group-hover:text-sky-700">
                    {screen.title}
                  </p>
                  <p className="mt-1 text-xs text-slate-500">{screen.subtitle}</p>
                </div>
              </article>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
