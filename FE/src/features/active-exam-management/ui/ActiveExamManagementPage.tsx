import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { BsArrowLeftShort, BsArrowRightShort } from 'react-icons/bs';
import { LuClock3, LuPlay, LuPlus, LuSearch, LuShieldAlert, LuSquare, LuTriangleAlert, LuUsers, LuWifi, LuWifiOff, LuX } from 'react-icons/lu';

import type { AppExam } from '@shared/types/admin-mock';
import { AnimatedNumberText } from '@shared/ui/AnimatedNumberText';
import { ImagePreviewModal } from '@shared/ui/ImagePreviewModal';

import type { ActiveExamAlert, ActiveExamCandidateRow, ActiveExamManagementData, ActiveExamSummaryStat } from '../model/types';

function toExamDateTime(date: string, time?: string) {
  if (!time) return Number.NaN;
  const normalizedTime = time.length === 5 ? `${time}:00` : time;
  return new Date(`${date}T${normalizedTime}`).getTime();
}

function formatElapsedTime(elapsedMs: number) {
  const elapsedHours = Math.floor(elapsedMs / 3_600_000);
  const elapsedMinutes = Math.floor((elapsedMs % 3_600_000) / 60_000);
  const elapsedSeconds = Math.floor((elapsedMs % 60_000) / 1_000);

  return `${String(elapsedHours).padStart(2, '0')}:${String(elapsedMinutes).padStart(2, '0')}:${String(elapsedSeconds).padStart(2, '0')}`;
}

export function ActiveExamManagementPage({
  exam,
  data,
  onOpenCandidateReport,
  onStartExam,
  onEndExam,
  onUpdateAlertVerdict
}: {
  exam: AppExam | null;
  data: ActiveExamManagementData | null;
  onOpenCandidateReport: (candidateId?: string) => void;
  onStartExam: () => Promise<unknown>;
  onEndExam: () => Promise<unknown>;
  onUpdateAlertVerdict?: (logId: number, verdict: boolean) => Promise<void> | void;
}) {
  const [candidateSearchInput, setCandidateSearchInput] = useState('');
  const [candidateSearchKeyword, setCandidateSearchKeyword] = useState('');
  const [selectedAlert, setSelectedAlert] = useState<ActiveExamAlert | null>(null);
  const [resolvedAlertIds, setResolvedAlertIds] = useState<string[]>([]);
  const [candidatePage, setCandidatePage] = useState(1);
  const [candidatePageSize, setCandidatePageSize] = useState(5);
  const [now, setNow] = useState(() => Date.now());
  const [confirmAction, setConfirmAction] = useState<'start' | 'end' | null>(null);
  const [isStatusChanging, setIsStatusChanging] = useState(false);
  const [statusError, setStatusError] = useState('');
  const [updatingAlertVerdict, setUpdatingAlertVerdict] = useState<'false-positive' | 'confirmed' | null>(null);
  const [pendingAlertVerdict, setPendingAlertVerdict] = useState<boolean | null>(null);
  const [previewImage, setPreviewImage] = useState<{ imageUrl: string; alt: string } | null>(null);
  const candidateListRef = useRef<HTMLDivElement>(null);
  const alertListRef = useRef<HTMLDivElement>(null);
  const autoEndTriggeredRef = useRef(false);

  const statToneMap: Record<
    ActiveExamSummaryStat['tone'],
    {
      icon: typeof LuUsers;
      iconBg: string;
      iconColor: string;
      valueColor: string;
    }
  > = {
    primary: { icon: LuUsers, iconBg: 'bg-blue-50', iconColor: 'text-blue-600', valueColor: 'text-blue-600' },
    success: { icon: LuWifi, iconBg: 'bg-emerald-50', iconColor: 'text-emerald-600', valueColor: 'text-emerald-600' },
    danger: { icon: LuShieldAlert, iconBg: 'bg-rose-50', iconColor: 'text-rose-500', valueColor: 'text-rose-600' },
    warning: { icon: LuTriangleAlert, iconBg: 'bg-amber-50', iconColor: 'text-amber-500', valueColor: 'text-amber-600' },
    muted: { icon: LuWifiOff, iconBg: 'bg-slate-100', iconColor: 'text-slate-500', valueColor: 'text-slate-800' }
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

  const alertPlusToneMap: Record<ActiveExamAlert['tone'], string> = {
    danger: 'text-rose-500 group-hover:text-rose-600',
    warning: 'text-amber-500 group-hover:text-amber-600',
    info: 'text-slate-500 group-hover:text-slate-700',
    success: 'text-emerald-500 group-hover:text-emerald-600'
  };

  const getConfidenceToneClass = (confidenceText: string) => {
    const confidence = Number(confidenceText.match(/(\d+(?:\.\d+)?)%/)?.[1] ?? Number.NaN);
    if (!Number.isFinite(confidence)) {
      return 'bg-slate-100 text-slate-600 ring-slate-200';
    }

    if (confidence >= 90) {
      return 'bg-rose-50 text-rose-700 ring-rose-100';
    }

    if (confidence >= 75) {
      return 'bg-amber-50 text-amber-700 ring-amber-100';
    }

    return 'bg-emerald-50 text-emerald-700 ring-emerald-100';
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

  const elapsedTime = useMemo(() => {
    if (!data?.actualStartedAt || data.currentStatus !== 'IN_PROGRESS') {
      return '00:00:00';
    }

    const startTime = new Date(data.actualStartedAt).getTime();
    const elapsedMs = Number.isFinite(startTime) ? Math.max(0, now - startTime) : 0;
    return formatElapsedTime(elapsedMs);
  }, [data?.actualStartedAt, data?.currentStatus, now]);

  const scheduledStartTime = useMemo(() => {
    if (!exam) {
      return Number.NaN;
    }

    return toExamDateTime(exam.date, exam.time);
  }, [exam]);

  const readinessTime = useMemo(() => {
    if (!exam) {
      return Number.NaN;
    }

    const admissionStartTime = exam.admissionStartAt ? new Date(exam.admissionStartAt).getTime() : Number.NaN;
    return Number.isFinite(admissionStartTime) ? admissionStartTime : scheduledStartTime;
  }, [exam, scheduledStartTime]);

  const isInProgress = data?.currentStatus === 'IN_PROGRESS';
  const isReadyDisplay = data?.currentStatus === 'SCHEDULED' && Number.isFinite(readinessTime) && now >= readinessTime;
  const isReadyToStart = data?.currentStatus === 'SCHEDULED' && Number.isFinite(readinessTime) && now >= readinessTime;
  const canStartExam = isReadyToStart && !isStatusChanging;
  const canEndExam = isInProgress && !isStatusChanging;

  const runStatusAction = useCallback(async (action: 'start' | 'end', options?: { skipConfirmClose?: boolean }) => {
    setIsStatusChanging(true);
    setStatusError('');

    try {
      if (action === 'start') {
        await onStartExam();
      } else {
        await onEndExam();
      }
    } catch (error) {
      autoEndTriggeredRef.current = false;
      setStatusError(error instanceof Error ? error.message : action === 'start' ? '시험 시작에 실패했습니다.' : '시험 종료에 실패했습니다.');
    } finally {
      setIsStatusChanging(false);
      if (!options?.skipConfirmClose) {
        setConfirmAction(null);
      }
    }
  }, [onEndExam, onStartExam]);

  useEffect(() => {
    const intervalId = window.setInterval(() => {
      setNow(Date.now());
    }, 1000);

    return () => window.clearInterval(intervalId);
  }, []);

  useEffect(() => {
    if (!isInProgress || !data?.actualStartedAt || data.durationMinutes <= 0) {
      autoEndTriggeredRef.current = false;
      return;
    }

    const startedAt = new Date(data.actualStartedAt).getTime();
    if (!Number.isFinite(startedAt)) {
      return;
    }

    const shouldEndAt = startedAt + data.durationMinutes * 60_000;
    if (now < shouldEndAt || isStatusChanging || autoEndTriggeredRef.current) {
      return;
    }

    autoEndTriggeredRef.current = true;
    void runStatusAction('end');
  }, [data?.actualStartedAt, data?.durationMinutes, isInProgress, isStatusChanging, now, runStatusAction]);

  const splitAlertTitle = (title: string, fallbackName: string) => {
    const [candidateName, ...rest] = title.split(' - ');
    const detectionName = rest.join(' - ');

    return {
      candidateName: detectionName ? candidateName : fallbackName,
      detectionName: detectionName || title
    };
  };

  useEffect(() => {
    let animationFrameId: number | null = null;

    const updateCandidatePageSize = () => {
      const availableHeight = candidateListRef.current?.clientHeight ?? 0;
      if (availableHeight <= 0) {
        return;
      }

      const headerHeight = 44;
      const rowHeight = 48;
      const safetyGap = 8;
      const nextPageSize = Math.max(1, Math.floor((availableHeight - headerHeight - safetyGap) / rowHeight));
      setCandidatePageSize((current) => (current === nextPageSize ? current : nextPageSize));
    };

    const scheduleUpdate = () => {
      if (animationFrameId !== null) {
        window.cancelAnimationFrame(animationFrameId);
      }

      animationFrameId = window.requestAnimationFrame(() => {
        animationFrameId = null;
        updateCandidatePageSize();
      });
    };

    scheduleUpdate();
    window.addEventListener('resize', updateCandidatePageSize);

    const resizeObserver = new ResizeObserver(scheduleUpdate);
    if (candidateListRef.current) {
      resizeObserver.observe(candidateListRef.current);
    }

    return () => {
      window.removeEventListener('resize', updateCandidatePageSize);
      resizeObserver.disconnect();
      if (animationFrameId !== null) {
        window.cancelAnimationFrame(animationFrameId);
      }
    };
  }, []);

  useEffect(() => {
    setCandidatePage(1);
  }, [candidateSearchKeyword]);

  const candidatePageCount = Math.max(1, Math.ceil(filteredCandidates.length / candidatePageSize));
  const safeCandidatePage = Math.min(candidatePage, candidatePageCount);
  const pagedCandidates = filteredCandidates.slice((safeCandidatePage - 1) * candidatePageSize, safeCandidatePage * candidatePageSize);
  const statusPillClass = isInProgress ? 'bg-emerald-50 text-emerald-700' : isReadyDisplay ? 'bg-amber-50 text-amber-700' : 'bg-blue-50 text-blue-700';
  const statusPillLabel = isInProgress ? '진행 중' : isReadyDisplay ? '준비 중' : '예정';

  const resolveSelectedAlert = async (verdict: boolean) => {
    if (!selectedAlert) {
      return;
    }

    setUpdatingAlertVerdict(verdict ? 'confirmed' : 'false-positive');
    try {
      if (selectedAlert.logId !== undefined && onUpdateAlertVerdict) {
        await onUpdateAlertVerdict(selectedAlert.logId, verdict);
      }
      setResolvedAlertIds((current) => [...current, selectedAlert.id]);
      setSelectedAlert(null);
      setPendingAlertVerdict(null);
    } finally {
      setUpdatingAlertVerdict(null);
    }
  };

  if (!exam || !data) {
    return (
      <section className="flex min-h-0 flex-1 items-center justify-center rounded-[2rem] border border-dashed border-slate-200 bg-white p-8 text-center">
        <div>
          <p className="text-base font-bold text-slate-500">진행 중 시험 없음</p>
          <p className="mt-2 text-3xl font-black text-slate-900">현재 진행 중인 시험이 없습니다.</p>
        </div>
      </section>
    );
  }

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-3">
      <section className="shrink-0 rounded-[1.5rem] border border-slate-200 bg-white p-4">
        <div className="flex flex-col gap-3 xl:flex-row xl:items-start xl:justify-between">
          <div>
            <div className="flex flex-wrap items-center gap-3">
              <h2 className="text-3xl font-black tracking-tight text-slate-900">{data.examLabel}</h2>
              <span className={`rounded-full px-3 py-1 text-base font-bold ${statusPillClass}`}>{statusPillLabel}</span>
            </div>
            <p className="mt-2 text-base font-semibold text-slate-500">
              {exam.date} · 응시자 <AnimatedNumberText value={exam.applicants} />명 · 감지 <AnimatedNumberText value={exam.alerts} />건
            </p>
          </div>
          {isInProgress ? (
            <div className="flex flex-wrap items-center justify-end gap-2">
              <div className="flex flex-wrap items-center gap-x-4 gap-y-2 rounded-full bg-slate-50 px-4 py-2 text-base font-bold text-slate-500">
                <span className="text-slate-700">시험 시간 {data.examWindow}</span>
                <span className="h-4 w-px bg-slate-200" />
                <span className="inline-flex items-center gap-1.5 text-blue-600">
                  <LuClock3 className="h-4 w-4" />
                  경과 <AnimatedNumberText value={elapsedTime} />
                </span>
              </div>
              <button
                type="button"
                onClick={() => setConfirmAction('end')}
                disabled={!canEndExam}
                className="inline-flex h-9 items-center justify-center gap-1.5 rounded-lg bg-rose-600 px-4 text-base font-black text-white transition hover:bg-rose-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                <LuSquare className="h-3.5 w-3.5" />
                {isStatusChanging ? '처리 중' : '시험 종료'}
              </button>
            </div>
          ) : (
            <div className="flex flex-col items-end gap-1">
              <button
                type="button"
                onClick={() => setConfirmAction('start')}
                disabled={!canStartExam}
                className="inline-flex h-9 items-center justify-center gap-1.5 rounded-lg bg-blue-600 px-4 text-base font-black text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                <LuPlay className="h-3.5 w-3.5" />
                {isStatusChanging ? '처리 중' : '시험 시작'}
              </button>
            </div>
          )}
        </div>
        {statusError ? <p className="mt-3 rounded-xl border border-rose-100 bg-rose-50 px-4 py-3 text-base font-bold text-rose-600">{statusError}</p> : null}

        <div className={`${isInProgress ? 'mt-2' : 'mt-4'} grid gap-3 md:grid-cols-2 xl:grid-cols-5`}>
          {data.stats.map((stat) => {
            const tone = statToneMap[stat.tone];
            const Icon = tone.icon;

            return (
              <article key={stat.label} className="rounded-2xl border border-slate-200 bg-white px-4 py-3 shadow-sm">
                <div className="flex items-center gap-3">
                  <div className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-full ${tone.iconBg}`}>
                    <Icon className={`h-6 w-6 ${tone.iconColor}`} />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-base font-semibold text-slate-500">{stat.label}</p>
                    <p className={`mt-0.5 text-3xl font-bold tracking-tight ${tone.valueColor}`}>
                      <AnimatedNumberText value={stat.value} />
                    </p>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      </section>

      <section className="shrink-0 rounded-[1.5rem] border border-slate-200 bg-white p-4">
        <div className="mb-3 flex items-center justify-between gap-3">
          <div>
            <h3 className="text-2xl font-black text-slate-900">실시간 알림</h3>
          </div>
          <span className="shrink-0 rounded-full bg-slate-100 px-3 py-1 text-base font-bold text-slate-600"><AnimatedNumberText value={visibleAlerts.length} />건</span>
        </div>

        <div
          ref={alertListRef}
          className="flex scroll-smooth gap-3 overflow-x-auto pb-1 pt-1.5 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
          onWheel={(event) => {
            const container = alertListRef.current;
            if (!container || Math.abs(event.deltaX) > Math.abs(event.deltaY)) {
              return;
            }

            event.preventDefault();
            container.scrollBy({ left: event.deltaY, behavior: 'smooth' });
          }}
        >
          <AnimatePresence initial={false}>
            {visibleAlerts.map((alert) => {
              const titleParts = splitAlertTitle(alert.title, alert.candidateName);

              return (
                <motion.button
                  key={alert.id}
                  layout
                  initial={{ opacity: 0, x: 28, scale: 0.96 }}
                  animate={{ opacity: 1, x: 0, scale: 1 }}
                  exit={{ opacity: 0, x: -20, scale: 0.96 }}
                  transition={{ duration: 0.24, ease: 'easeOut', layout: { duration: 0.28, ease: 'easeOut' } }}
                  type="button"
                  onClick={() => setSelectedAlert(alert)}
                  className={`group relative flex h-32 w-[22rem] shrink-0 gap-3 rounded-[1.25rem] border p-3 text-left transition hover:-translate-y-px hover:shadow-sm focus:outline-none focus:ring-2 focus:ring-sky-200 ${alertToneMap[alert.tone]}`}
                >
                  <div className="flex h-full w-24 shrink-0 items-center justify-center overflow-hidden rounded-xl border border-dashed border-slate-300 bg-white/70 text-base font-bold text-slate-400">
                    {alert.imageUrl ? <img src={alert.imageUrl} alt={`${alert.candidateName} 감지 이미지`} className="h-full w-full object-cover" loading="lazy" /> : '이미지 없음'}
                  </div>
                  <div className="flex min-w-0 flex-1 flex-col pr-12">
                    <div className="min-w-0">
                      <p className="text-base font-bold text-slate-500">{alert.time}</p>
                      <p className="mt-1 truncate text-base font-black text-slate-900">{titleParts.candidateName}</p>
                      <p className="mt-0.5 line-clamp-2 text-base font-bold leading-5 text-slate-700">{titleParts.detectionName}</p>
                    </div>
                  </div>
                  <span className={`absolute right-3 top-3 rounded-full px-2.5 py-1 text-base font-bold ring-1 ${getConfidenceToneClass(alert.confidenceText)}`}>
                    <AnimatedNumberText value={alert.confidenceText} />
                  </span>
                  <span className={`absolute bottom-3 right-3 transition ${alertPlusToneMap[alert.tone]}`} aria-hidden="true">
                    <LuPlus className="h-4 w-4" />
                  </span>
                </motion.button>
              );
            })}
          </AnimatePresence>
          {visibleAlerts.length === 0 ? (
            <div className="flex h-32 min-w-full items-center justify-center rounded-[1.25rem] border border-dashed border-slate-200 bg-slate-50 text-base font-semibold text-slate-500">확인이 필요한 실시간 알림이 없습니다.</div>
          ) : null}
        </div>
      </section>

      <section className="flex min-h-0 flex-1 flex-col rounded-[1.5rem] border border-slate-200 bg-white p-4">
        <div className="flex shrink-0 flex-col gap-3 xl:flex-row xl:items-center xl:justify-between">
          <div>
            <h3 className="text-2xl font-black text-slate-900">응시자 현황</h3>
          </div>
          <form
            className="flex w-full gap-2 sm:w-auto"
            onSubmit={(event) => {
              event.preventDefault();
              setCandidateSearchKeyword(candidateSearchInput);
            }}
          >
            <div className="relative min-w-0 flex-1 sm:w-56">
              <LuSearch className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                className="h-11 w-full rounded-xl border border-slate-200 pl-9 pr-3 text-base font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                placeholder="응시자 이름 검색"
                value={candidateSearchInput}
                onChange={(event) => setCandidateSearchInput(event.target.value)}
              />
            </div>
            <button type="submit" className="h-11 rounded-xl bg-sky-600 px-4 text-base font-bold text-white transition hover:bg-sky-500">
              검색
            </button>
          </form>
        </div>

        <div ref={candidateListRef} className="mt-3 flex min-h-0 flex-1 flex-col overflow-hidden rounded-[1.5rem] border border-slate-200">
          <div className="grid shrink-0 grid-cols-[0.6fr_1.5fr_1.4fr_0.8fr] bg-slate-50 px-5 py-2.5 text-base font-bold text-slate-500">
            <span>#</span>
            <span>응시자</span>
            <span>상태</span>
            <span>상세</span>
          </div>
          <div className="min-h-0 flex-1 divide-y divide-slate-200 overflow-hidden">
            {pagedCandidates.map((candidate) => (
              <div key={`${candidate.id}-${candidate.name}`} className="grid h-12 grid-cols-[0.6fr_1.5fr_1.4fr_0.8fr] items-center px-5 text-base">
                <span className="font-semibold text-slate-500">
                  <AnimatedNumberText value={candidate.id} />
                </span>
                <div className="flex items-center gap-3">
                  <span className="flex h-8 w-8 items-center justify-center rounded-full bg-sky-50 text-base font-bold text-sky-700">
                    {candidate.name.slice(0, 1)}
                  </span>
                  <span className="font-bold text-slate-900">{candidate.name}</span>
                </div>
                <div className={`flex items-center gap-2 font-bold ${statusToneMap[candidate.statusTone]}`}>
                  <span className="h-2.5 w-2.5 rounded-full bg-current" />
                  <span>
                    {candidate.statusLabel}
                    {candidate.statusCount ? (
                      <>
                        {' '}
                        <AnimatedNumberText value={candidate.statusCount} />
                      </>
                    ) : ''}
                  </span>
                </div>
                <button type="button" onClick={() => onOpenCandidateReport(candidate.candidateId)} className="text-left font-bold text-sky-600 transition hover:text-sky-500">
                  보기
                </button>
              </div>
            ))}
            {filteredCandidates.length === 0 ? <div className="px-5 py-8 text-center text-base font-semibold text-slate-500">검색 결과가 없습니다.</div> : null}
          </div>
        </div>

        <div className="mt-3 flex shrink-0 items-center justify-center gap-2 px-1 text-base font-semibold text-slate-500">
          <button type="button" onClick={() => setCandidatePage((page) => Math.max(1, page - 1))} disabled={safeCandidatePage === 1} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40" aria-label="이전 페이지">
            <BsArrowLeftShort className="h-5 w-5" />
          </button>
          <span className="text-base font-semibold text-slate-500">
            <AnimatedNumberText value={safeCandidatePage} /> / <AnimatedNumberText value={candidatePageCount} />
          </span>
          <button type="button" onClick={() => setCandidatePage((page) => Math.min(candidatePageCount, page + 1))} disabled={safeCandidatePage === candidatePageCount} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40" aria-label="다음 페이지">
            <BsArrowRightShort className="h-5 w-5" />
          </button>
        </div>
      </section>

      {confirmAction ? (
        <div className="fixed inset-0 z-[60] flex items-center justify-center bg-slate-950/55 px-6 py-8">
          <div className="w-full max-w-md overflow-hidden rounded-[1.5rem] bg-white shadow-[0_30px_90px_rgba(15,23,42,0.24)]">
            <div className="border-b border-slate-100 px-6 py-5">
              <h3 className="text-xl font-black text-slate-950">{confirmAction === 'start' ? '시험 시작' : '시험 종료'}</h3>
              <p className="mt-2 text-base font-semibold leading-6 text-slate-500">
                {confirmAction === 'start' ? '정말로 시험을 시작하시겠습니까?' : '정말로 시험을 종료하시겠습니까?'}
              </p>
            </div>
            <div className="flex justify-end gap-3 px-6 py-5">
              <button
                type="button"
                onClick={() => setConfirmAction(null)}
                disabled={isStatusChanging}
                className="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-base font-black text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void runStatusAction(confirmAction)}
                disabled={isStatusChanging}
                className={`rounded-xl px-4 py-2.5 text-base font-black text-white transition disabled:cursor-not-allowed disabled:opacity-60 ${
                  confirmAction === 'start' ? 'bg-blue-600 hover:bg-blue-700' : 'bg-rose-600 hover:bg-rose-700'
                }`}
              >
                {isStatusChanging ? '처리 중' : '확인'}
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {selectedAlert ? (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/55 px-6 py-8">
          <div className="w-full max-w-3xl overflow-hidden rounded-[2rem] bg-white shadow-[0_30px_90px_rgba(15,23,42,0.24)]">
            <div className="flex items-center justify-between border-b border-slate-200 px-6 py-5">
              <div>
                <p className="text-base font-bold text-slate-500">
                  {selectedAlert.category} · {selectedAlert.time}
                </p>
                <h3 className="mt-1 text-2xl font-black text-slate-900">{selectedAlert.title}</h3>
              </div>
              <button
                type="button"
                onClick={() => setSelectedAlert(null)}
                className="inline-flex h-9 w-9 items-center justify-center rounded-full text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                aria-label="닫기"
              >
                <LuX className="h-6 w-6" aria-hidden="true" />
              </button>
            </div>
            <div className="p-6">
              <div className={`rounded-[1.25rem] border p-5 ${alertToneMap[selectedAlert.tone]}`}>
                <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                  <div className="min-w-0">
                    <p className="text-base font-bold text-slate-500">감지 사유</p>
                    <p className="mt-2 text-base font-semibold leading-7 text-slate-800">{selectedAlert.reason}</p>
                    <p className={`mt-3 inline-flex rounded-full px-3 py-1 text-base font-bold ring-1 ${getConfidenceToneClass(selectedAlert.confidenceText)}`}>
                      <AnimatedNumberText value={selectedAlert.confidenceText} />
                    </p>
                  </div>
                  <div className="flex shrink-0 justify-end gap-2">
                    <button
                      type="button"
                      onClick={() => setPendingAlertVerdict(false)}
                      disabled={updatingAlertVerdict !== null}
                      className="rounded-xl border border-slate-200 bg-slate-100 px-4 py-2 text-base font-bold text-slate-700 transition hover:bg-slate-200 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      {updatingAlertVerdict === 'false-positive' ? '처리 중' : '오탐 처리'}
                    </button>
                    <button
                      type="button"
                      onClick={() => setPendingAlertVerdict(true)}
                      disabled={updatingAlertVerdict !== null}
                      className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-2 text-base font-bold text-rose-700 transition hover:bg-rose-100 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      {updatingAlertVerdict === 'confirmed' ? '처리 중' : '부정 확정'}
                    </button>
                  </div>
                </div>
              </div>
              {selectedAlert.imageUrl ? (
                <button
                  type="button"
                  onClick={() => setPreviewImage({ imageUrl: selectedAlert.imageUrl, alt: `${selectedAlert.candidateName} 감지 이미지` })}
                  className="mt-5 flex h-[46vh] w-full cursor-zoom-in items-center justify-center overflow-hidden rounded-[1.25rem] border border-dashed border-slate-300 bg-slate-50 text-base font-bold text-slate-400"
                  aria-label={`${selectedAlert.candidateName} 감지 이미지 크게 보기`}
                >
                  <img src={selectedAlert.imageUrl} alt={`${selectedAlert.candidateName} 감지 이미지`} className="h-full w-full object-contain" />
                </button>
              ) : (
                <div className="mt-5 flex h-[46vh] w-full items-center justify-center overflow-hidden rounded-[1.25rem] border border-dashed border-slate-300 bg-slate-50 text-base font-bold text-slate-400">이미지 없음</div>
              )}
            </div>
          </div>
        </div>
      ) : null}

      {selectedAlert && pendingAlertVerdict !== null ? (
        <div className="fixed inset-0 z-[70] flex items-center justify-center bg-slate-950/55 px-6 py-8">
          <div className="w-full max-w-md overflow-hidden rounded-[1.5rem] bg-white shadow-[0_30px_90px_rgba(15,23,42,0.24)]">
            <div className="border-b border-slate-100 px-6 py-5">
              <p className="text-base font-bold text-blue-600">판단 변경</p>
              <h3 className="mt-1 text-xl font-black text-slate-950">{pendingAlertVerdict ? '부정 확정' : '오탐 처리'}로 변경하시겠습니까?</h3>
              <p className="mt-2 text-base font-semibold leading-6 text-slate-500">
                {selectedAlert.title} 알림의 처리 상태가 변경됩니다.
              </p>
            </div>
            <div className="flex justify-end gap-3 px-6 py-5">
              <button
                type="button"
                onClick={() => setPendingAlertVerdict(null)}
                disabled={updatingAlertVerdict !== null}
                className="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-base font-black text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void resolveSelectedAlert(pendingAlertVerdict)}
                disabled={updatingAlertVerdict !== null}
                className="rounded-xl bg-blue-600 px-4 py-2.5 text-base font-black text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {updatingAlertVerdict ? '처리 중' : '확인'}
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {previewImage ? <ImagePreviewModal imageUrl={previewImage.imageUrl} alt={previewImage.alt} onClose={() => setPreviewImage(null)} /> : null}
    </div>
  );
}
