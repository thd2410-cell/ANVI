import { useEffect, useMemo, useRef, useState } from 'react';
import { BsArrowLeftShort, BsArrowRightShort } from 'react-icons/bs';
import { LuClock3, LuShieldAlert, LuTriangleAlert, LuUsers, LuWifi, LuWifiOff } from 'react-icons/lu';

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
  const [candidateSearchInput, setCandidateSearchInput] = useState('');
  const [candidateSearchKeyword, setCandidateSearchKeyword] = useState('');
  const [selectedAlert, setSelectedAlert] = useState<ActiveExamAlert | null>(null);
  const [resolvedAlertIds, setResolvedAlertIds] = useState<string[]>([]);
  const [candidatePage, setCandidatePage] = useState(1);
  const [candidatePageSize, setCandidatePageSize] = useState(5);
  const candidateListRef = useRef<HTMLDivElement>(null);

  const statToneMap: Record<
    ActiveExamSummaryStat['tone'],
    {
      icon: typeof LuUsers;
      iconBg: string;
      iconColor: string;
      valueColor: string;
    }
  > = {
    primary: {
      icon: LuUsers,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600',
      valueColor: 'text-blue-600'
    },
    success: {
      icon: LuWifi,
      iconBg: 'bg-emerald-50',
      iconColor: 'text-emerald-600',
      valueColor: 'text-emerald-600'
    },
    danger: {
      icon: LuShieldAlert,
      iconBg: 'bg-rose-50',
      iconColor: 'text-rose-500',
      valueColor: 'text-rose-600'
    },
    warning: {
      icon: LuTriangleAlert,
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-500',
      valueColor: 'text-amber-600'
    },
    muted: {
      icon: LuWifiOff,
      iconBg: 'bg-slate-100',
      iconColor: 'text-slate-500',
      valueColor: 'text-slate-800'
    }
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
    info: 'border-slate-200 bg-slate-50/90',
    success: 'border-emerald-100 bg-emerald-50/90'
  };

  const filteredCandidates = useMemo(() => {
    if (!data) {
      return [];
    }

    const keyword = candidateSearchKeyword.trim().toLowerCase();

    if (!keyword) {
      return data.candidates;
    }

    return data.candidates.filter((candidate) => candidate.name.toLowerCase().includes(keyword));
  }, [candidateSearchKeyword, data]);

  const visibleAlerts = useMemo(() => {
    if (!data) {
      return [];
    }

    return data.alerts.filter((alert) => !resolvedAlertIds.includes(alert.id));
  }, [data, resolvedAlertIds]);

  useEffect(() => {
    const updateCandidatePageSize = () => {
      const availableHeight = candidateListRef.current?.clientHeight ?? 0;
      const headerHeight = 45;
      const rowHeight = 53;
      const nextPageSize = Math.max(1, Math.floor((availableHeight - headerHeight) / rowHeight));

      setCandidatePageSize(nextPageSize);
    };

    updateCandidatePageSize();
    window.setTimeout(updateCandidatePageSize, 0);
    window.addEventListener('resize', updateCandidatePageSize);

    return () => window.removeEventListener('resize', updateCandidatePageSize);
  }, []);

  useEffect(() => {
    setCandidatePage(1);
  }, [candidateSearchKeyword]);

  const candidatePageCount = Math.max(1, Math.ceil(filteredCandidates.length / candidatePageSize));
  const safeCandidatePage = Math.min(candidatePage, candidatePageCount);
  const pagedCandidates = filteredCandidates.slice((safeCandidatePage - 1) * candidatePageSize, safeCandidatePage * candidatePageSize);

  const resolveSelectedAlert = () => {
    if (!selectedAlert) {
      return;
    }

    setResolvedAlertIds((current) => [...current, selectedAlert.id]);
    setSelectedAlert(null);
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
    <div className="flex min-h-0 flex-1 flex-col gap-3">
      <section className="shrink-0 rounded-[1.5rem] border border-slate-200 bg-white p-4">
        <div className="flex flex-col gap-3 xl:flex-row xl:items-start xl:justify-between">
          <div>
            <div className="flex flex-wrap items-center gap-3">
              <h2 className="text-2xl font-semibold tracking-tight text-slate-900">{data.examLabel}</h2>
              <span className="rounded-full bg-emerald-50 px-3 py-1 text-sm font-semibold text-emerald-700">실시간</span>
            </div>
            <p className="mt-2 text-sm text-slate-500">
              {exam.date} · 응시자 {exam.applicants}명 · 감지 {exam.alerts}건
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-x-4 gap-y-2 rounded-full bg-slate-50 px-4 py-2 text-sm font-semibold text-slate-500">
            <span className="text-slate-700">시험 시간 {data.examWindow}</span>
            <span className="h-4 w-px bg-slate-200" />
            <span className="inline-flex items-center gap-1.5 text-blue-600">
              <LuClock3 className="h-4 w-4" />
              경과 {data.elapsedTime}
            </span>
          </div>
          <div className="hidden">
            <div className="rounded-2xl border border-slate-200 bg-white px-4 py-3 shadow-sm">
              <p className="font-semibold text-slate-400">시험 시간</p>
              <p className="mt-1 text-base font-bold text-slate-800">{data.examWindow}</p>
            </div>
            <div className="flex items-center gap-3 rounded-2xl border border-blue-100 bg-blue-50 px-4 py-3 shadow-sm">
              <div className="flex h-10 w-10 items-center justify-center rounded-full bg-white text-blue-600">
                <LuClock3 className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-bold text-blue-500">경과 시간</p>
                <p className="mt-1 text-base font-extrabold text-blue-700">{data.elapsedTime}</p>
              </div>
            </div>
          </div>
        </div>
        <div className="mt-4 grid gap-3 md:grid-cols-2 xl:grid-cols-5">
          {data.stats.map((stat) => {
            const tone = statToneMap[stat.tone];
            const Icon = tone.icon;

            return (
              <article key={stat.label} className="rounded-2xl border border-slate-200 bg-white px-4 py-3 shadow-sm">
                <div className="flex items-center gap-3">
                  <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-full ${tone.iconBg}`}>
                    <Icon className={`h-5 w-5 ${tone.iconColor}`} />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-500">{stat.label}</p>
                    <p className={`mt-0.5 text-2xl font-bold tracking-tight ${tone.valueColor}`}>{stat.value}</p>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      </section>

      <section className="grid min-h-0 flex-1 gap-4 xl:grid-cols-[1.45fr_0.85fr]">
        <article className="flex min-h-0 flex-col rounded-[1.5rem] border border-slate-200 bg-white p-4">
          <div className="flex shrink-0 flex-col gap-3 xl:flex-row xl:items-start xl:justify-between">
            <div>
              <h3 className="text-xl font-semibold text-slate-900">응시자 현황</h3>
              <p className="mt-1 text-sm text-slate-500">진행중인 시험의 응시자 상태를 빠르게 확인합니다.</p>
            </div>
            <form
              className="flex w-full gap-2 sm:w-auto"
              onSubmit={(event) => {
                event.preventDefault();
                setCandidateSearchKeyword(candidateSearchInput);
              }}
            >
              <input
                className="h-10 min-w-0 flex-1 rounded-xl border border-slate-200 px-4 text-sm font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50 sm:w-56"
                placeholder="응시자 이름 검색"
                value={candidateSearchInput}
                onChange={(event) => setCandidateSearchInput(event.target.value)}
              />
              <button type="submit" className="h-10 rounded-xl bg-sky-600 px-4 text-sm font-bold text-white transition hover:bg-sky-500">
                검색
              </button>
            </form>
          </div>

          <div ref={candidateListRef} className="mt-3 min-h-0 flex-1 overflow-hidden rounded-[1.5rem] border border-slate-200">
            <div className="grid grid-cols-[0.6fr_1.5fr_1.4fr_0.8fr] bg-slate-50 px-5 py-3 text-sm font-semibold text-slate-500">
              <span>#</span>
              <span>응시자</span>
              <span>상태</span>
              <span>상세</span>
            </div>
            <div className="divide-y divide-slate-200">
              {pagedCandidates.map((candidate) => (
                <div
                  key={`${candidate.id}-${candidate.name}`}
                  className="grid grid-cols-[0.6fr_1.5fr_1.4fr_0.8fr] items-center px-5 py-2.5 text-sm"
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
                  <button
                    type="button"
                    onClick={() => onOpenCandidateReport(candidate.candidateId)}
                    className="text-left font-semibold text-sky-600 transition hover:text-sky-500"
                  >
                    보기
                  </button>
                </div>
              ))}
              {filteredCandidates.length === 0 ? (
                <div className="px-5 py-8 text-center text-sm font-semibold text-slate-500">검색 결과가 없습니다.</div>
              ) : null}
            </div>
          </div>

          <div className="mt-3 flex shrink-0 items-center justify-center gap-2 px-1 text-sm font-semibold text-slate-500">
            <button
              type="button"
              onClick={() => setCandidatePage((page) => Math.max(1, page - 1))}
              disabled={safeCandidatePage === 1}
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
              aria-label="이전 페이지"
            >
              <BsArrowLeftShort className="h-5 w-5" />
            </button>
            <button type="button" className="flex h-9 min-w-9 items-center justify-center rounded-xl bg-blue-600 px-3 text-sm font-black text-white">
              {safeCandidatePage}
            </button>
            <button
              type="button"
              onClick={() => setCandidatePage((page) => Math.min(candidatePageCount, page + 1))}
              disabled={safeCandidatePage === candidatePageCount}
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
              aria-label="다음 페이지"
            >
              <BsArrowRightShort className="h-5 w-5" />
            </button>
            <p className="hidden">
              1 / 7 페이지 | {data.stats[0]?.value ?? data.candidates.length}명 중 {filteredCandidates.length}명 표시
            </p>
            <div className="hidden">
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full border border-slate-200 bg-white text-slate-500">
                ‹
              </button>
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full border border-slate-200 bg-white text-slate-500">
                ›
              </button>
            </div>
          </div>
        </article>

        <article className="flex min-h-0 flex-col rounded-[1.5rem] border border-slate-200 bg-white p-4">
          <div className="shrink-0">
            <h3 className="text-xl font-semibold text-slate-900">실시간 알림</h3>
            <p className="mt-1 text-sm text-slate-500">부정행위 의심 장면을 확인하고 확정 또는 반려 처리합니다.</p>
          </div>
          <div className="mt-3 min-h-0 flex-1 space-y-2 overflow-y-auto pr-1">
            {visibleAlerts.map((alert) => (
              <div key={alert.id} className={`rounded-[1.25rem] border p-3 ${alertToneMap[alert.tone]}`}>
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <p className="text-xs font-semibold text-slate-500">{alert.category} · {alert.time}</p>
                    <p className="mt-1 font-semibold text-slate-900">{alert.title}</p>
                  </div>
                  <span className="shrink-0 rounded-full bg-white/70 px-2.5 py-1 text-xs font-semibold text-slate-600">{alert.confidenceText}</span>
                </div>
                <div className="mt-2 flex gap-3">
                  <div className="flex h-20 w-28 shrink-0 items-center justify-center rounded-xl border border-dashed border-slate-300 bg-white/70 text-xs font-semibold text-slate-400">
                    이미지 없음
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="line-clamp-2 text-sm leading-6 text-slate-600">{alert.reason}</p>
                    <button
                      type="button"
                      onClick={() => setSelectedAlert(alert)}
                      className="mt-3 rounded-full bg-sky-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-500"
                    >
                      상세 보기
                    </button>
                  </div>
                </div>
              </div>
            ))}
            {visibleAlerts.length === 0 ? (
              <div className="rounded-[1.5rem] border border-slate-200 bg-slate-50 px-4 py-8 text-center text-sm font-semibold text-slate-500">
                확인이 필요한 실시간 알림이 없습니다.
              </div>
            ) : null}
          </div>
        </article>
      </section>

      {selectedAlert ? (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/55 px-6 py-8">
          <div className="w-full max-w-3xl overflow-hidden rounded-[2rem] bg-white shadow-[0_30px_90px_rgba(15,23,42,0.24)]">
            <div className="flex items-center justify-between border-b border-slate-200 px-6 py-5">
              <div>
                <p className="text-sm font-semibold text-slate-500">{selectedAlert.category} · {selectedAlert.time}</p>
                <h3 className="mt-1 text-2xl font-semibold text-slate-900">{selectedAlert.title}</h3>
              </div>
              <button type="button" onClick={() => setSelectedAlert(null)} className="text-2xl font-semibold text-slate-400 transition hover:text-slate-700">
                ×
              </button>
            </div>
            <div className="p-6">
              <div className="flex h-[46vh] w-full items-center justify-center rounded-[1.25rem] border border-dashed border-slate-300 bg-slate-50 text-base font-semibold text-slate-400">
                이미지 없음
              </div>
              <div className="mt-5 rounded-[1.25rem] bg-slate-50 p-5">
                <p className="text-sm font-semibold text-slate-500">감지 사유</p>
                <p className="mt-2 text-base leading-7 text-slate-800">{selectedAlert.reason}</p>
                <p className="mt-3 text-sm font-semibold text-slate-500">{selectedAlert.confidenceText}</p>
              </div>
              <div className="mt-6 flex justify-end gap-3">
                <button
                  type="button"
                  onClick={resolveSelectedAlert}
                  className="rounded-xl border border-slate-200 bg-white px-5 py-3 text-sm font-bold text-slate-700 transition hover:bg-slate-50"
                >
                  반려
                </button>
                <button
                  type="button"
                  onClick={resolveSelectedAlert}
                  className="rounded-xl bg-sky-600 px-5 py-3 text-sm font-bold text-white transition hover:bg-sky-500"
                >
                  확정
                </button>
              </div>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
