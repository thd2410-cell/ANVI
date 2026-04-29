import type { AppExam } from '@shared/types/admin-mock';

import type { ActiveExamAlert, ActiveExamCandidateRow, ActiveExamManagementData, ActiveExamSummaryStat } from '../model/types';

export function ActiveExamManagementPage({
  exam,
  data,
  onOpenCandidateReport
}: {
  exam: AppExam | null;
  data: ActiveExamManagementData | null;
  onOpenCandidateReport: (candidateId?: string) => void;
}) {
  const statToneMap: Record<ActiveExamSummaryStat['tone'], string> = {
    primary: 'text-sky-600',
    success: 'text-emerald-600',
    danger: 'text-rose-600',
    warning: 'text-amber-500',
    muted: 'text-slate-500'
  };

  const statusToneMap: Record<ActiveExamCandidateRow['statusTone'], string> = {
    danger: 'text-rose-600',
    warning: 'text-amber-500',
    success: 'text-emerald-600',
    muted: 'text-slate-500'
  };

  const alertToneMap: Record<ActiveExamAlert['tone'], string> = {
    danger: 'border-rose-100 bg-rose-50/90',
    warning: 'border-amber-100 bg-amber-50/90',
    info: 'border-slate-200 bg-amber-50/60',
    success: 'border-emerald-100 bg-emerald-50/90'
  };

  if (!exam || !data) {
    return (
      <section className="rounded-[2rem] border border-slate-200 bg-white p-8">
        <p className="text-sm font-semibold text-slate-900">진행중 시험 없음</p>
        <p className="mt-2 text-2xl font-semibold text-slate-900">현재 진행중인 시험이 없습니다.</p>
        <p className="mt-4 text-sm leading-7 text-slate-600">
          mock 단계에서는 `status`가 `in-progress`인 시험을 우선 진입 대상으로 사용합니다. 진행중 시험이 생기면 이 화면에서 해당 시험 관리 페이지로 연결됩니다.
        </p>
      </section>
    );
  }

  return (
    <div className="space-y-6">
      <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
        <div className="flex flex-col gap-5 xl:flex-row xl:items-start xl:justify-between">
          <div>
            <div className="flex flex-wrap items-center gap-3">
              <h2 className="text-3xl font-semibold tracking-tight text-slate-900">{data.examLabel}</h2>
              <span className="rounded-full bg-emerald-50 px-3 py-1 text-sm font-semibold text-emerald-700">실시간</span>
            </div>
            <p className="mt-3 text-sm text-slate-500">
              {exam.date} · 응시자 {exam.applicants}명 · 감지 {exam.alerts}건
            </p>
          </div>
          <div className="flex flex-wrap gap-6 text-sm text-slate-500">
            <div>
              <p className="font-semibold text-slate-400">시험 시간</p>
              <p className="mt-1 text-lg font-semibold text-slate-800">{data.examWindow}</p>
            </div>
            <div>
              <p className="font-semibold text-slate-400">경과 시간</p>
              <p className="mt-1 text-lg font-semibold text-slate-800">{data.elapsedTime}</p>
            </div>
          </div>
        </div>
        <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-5">
          {data.stats.map((stat) => (
            <article key={stat.label} className="rounded-[1.5rem] border border-slate-200 bg-slate-50 px-5 py-4">
              <p className="text-sm font-semibold text-slate-500">{stat.label}</p>
              <p className={`mt-3 text-4xl font-semibold tracking-tight ${statToneMap[stat.tone]}`}>{stat.value}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="grid gap-6 xl:grid-cols-[1.45fr_0.85fr]">
        <article className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
            <div>
              <h3 className="text-xl font-semibold text-slate-900">응시자 현황</h3>
              <p className="mt-1 text-sm text-slate-500">진행중인 시험의 응시자 상태와 감지 건수를 빠르게 확인합니다.</p>
            </div>
            <div className="flex flex-wrap gap-2 text-xs font-semibold">
              <span className="rounded-full bg-sky-50 px-3 py-1 text-sky-700">전체</span>
              <span className="rounded-full bg-slate-100 px-3 py-1 text-slate-500">이상 감지</span>
              <span className="rounded-full bg-slate-100 px-3 py-1 text-slate-500">연결 끊김</span>
            </div>
          </div>

          <div className="mt-5 overflow-hidden rounded-[1.5rem] border border-slate-200">
            <div className="grid grid-cols-[0.6fr_1.4fr_1.4fr_0.9fr_0.8fr] bg-slate-50 px-5 py-4 text-sm font-semibold text-slate-500">
              <span>#</span>
              <span>응시자</span>
              <span>상태</span>
              <span>감지</span>
              <span>상세</span>
            </div>
            <div className="divide-y divide-slate-200">
              {data.candidates.map((candidate) => (
                <div
                  key={`${candidate.id}-${candidate.name}`}
                  className="grid grid-cols-[0.6fr_1.4fr_1.4fr_0.9fr_0.8fr] items-center px-5 py-4 text-sm"
                >
                  <span className="font-semibold text-slate-500">{candidate.id}</span>
                  <div className="flex items-center gap-3">
                    <span className="flex h-8 w-8 items-center justify-center rounded-full bg-sky-50 text-xs font-semibold text-sky-700">
                      {candidate.name.slice(0, 1)}
                    </span>
                    <span className="font-semibold text-slate-900">{candidate.name}</span>
                  </div>
                  <div className={`flex items-center gap-2 font-semibold ${statusToneMap[candidate.statusTone]}`}>
                    <span className="h-2.5 w-2.5 rounded-full bg-current" />
                    <span>
                      {candidate.statusLabel}
                      {candidate.statusCount ? ` ${candidate.statusCount}` : ''}
                    </span>
                  </div>
                  <span className="font-semibold text-slate-700">{candidate.detectionCount}</span>
                  <button
                    type="button"
                    onClick={() => onOpenCandidateReport(candidate.candidateId)}
                    className="text-left font-semibold text-sky-600 transition hover:text-sky-500"
                  >
                    보기
                  </button>
                </div>
              ))}
            </div>
          </div>

          <div className="mt-4 flex items-center justify-between px-1 text-sm text-slate-500">
            <p>
              1 / 7 페이지 | {data.stats[0]?.value ?? data.candidates.length}명 중 {data.candidates.length}명 표시
            </p>
            <div className="flex gap-2">
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full border border-slate-200 bg-white text-slate-500">
                ‹
              </button>
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full border border-slate-200 bg-white text-slate-500">
                ›
              </button>
            </div>
          </div>
        </article>

        <article className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div>
            <h3 className="text-xl font-semibold text-slate-900">실시간 알림</h3>
            <p className="mt-1 text-sm text-slate-500">감지 이벤트와 연결 상태 변화를 실시간으로 정리합니다.</p>
          </div>
          <div className="mt-5 space-y-3">
            {data.alerts.map((alert) => (
              <div key={alert.id} className={`rounded-[1.5rem] border px-4 py-4 ${alertToneMap[alert.tone]}`}>
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <p className="text-xs font-semibold text-slate-500">{alert.category}</p>
                    <p className="mt-2 font-semibold text-slate-900">{alert.title}</p>
                    <p className="mt-1 text-sm text-slate-600">{alert.confidenceText}</p>
                  </div>
                  <div className="flex min-w-[72px] flex-col items-end gap-3">
                    <span className="text-xs font-semibold text-slate-500">{alert.time}</span>
                    {alert.candidateId ? (
                      <button
                        type="button"
                        onClick={() => onOpenCandidateReport(alert.candidateId)}
                        className="rounded-full bg-sky-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-500"
                      >
                        상세 보기
                      </button>
                    ) : null}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </article>
      </section>
    </div>
  );
}
