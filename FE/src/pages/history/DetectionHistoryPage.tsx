import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  LuCalendarDays,
  LuChevronLeft,
  LuChevronRight,
  LuCircleCheck,
  LuClipboardList,
  LuClock3,
  LuLoader,
  LuSearch,
  LuShieldAlert
} from 'react-icons/lu';
import {
  dispatchExamReport,
  getDetectionLogs,
  getExamDashboard,
  getExamDetail,
  getExamExaminees,
  getExamStatusHistory,
  type DetectionLogInfoResponse,
  type ExamDashboardResponse,
  type ExamDetailResponse,
  type ExamExamineeInfoResponse,
  type ExamStatusHistoryResponse,
  type ProctorMeResponse
} from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AnimatedNumberText } from '@shared/ui/AnimatedNumberText';
import { AdminTopNav } from '@shared/ui/admin-mock';

type DetectionHistoryPageProps = {
  exams: AppExam[];
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBackHome?: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onOpenActiveExamManagement?: () => void;
  onOpenCandidateReport?: (examId: string, candidateId: string) => void;
  initialExamId?: string | null;
};

type ExamMetrics = {
  totalCount: number;
  participantCount: number;
  confirmedCount: number;
  falsePositiveCount: number;
  pendingCount: number;
  loading?: boolean;
};

type ExamDetailBundle = {
  dashboard: ExamDashboardResponse | null;
  detail: ExamDetailResponse | null;
  statusHistory: ExamStatusHistoryResponse | null;
};

type CandidateRow = {
  examineeId: number;
  name: string;
  email: string;
  confirmedCount: number;
  falsePositiveCount: number;
  pendingCount: number;
};

const PAGE_SIZE = 50;
const MAX_EXAMINEE_PAGES = 30;
const MAX_DETECTION_LOG_PAGES = 50;

function parseDate(value?: string | null) {
  if (!value) return null;

  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

function formatDate(value?: string | null, fallback = '-') {
  const date = parseDate(value);
  if (!date) return fallback;

  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).format(date);
}

function formatClock(value?: string | null, fallback = '-') {
  const date = parseDate(value);
  if (date) {
    return new Intl.DateTimeFormat('ko-KR', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    }).format(date);
  }

  return value || fallback;
}

function formatExamDate(exam: AppExam) {
  return formatDate(`${exam.date}T00:00:00`, exam.date);
}

function formatExamTimeRange(exam: AppExam) {
  return `${exam.time}${exam.endTime ? ` ~ ${exam.endTime}` : ''}`;
}

function normalizeSearchText(value: string) {
  return value.normalize('NFKC').toLocaleLowerCase('ko-KR').replace(/\s+/g, '');
}

function addMinutes(value: string, minutes: number) {
  const date = parseDate(value);
  if (!date || !Number.isFinite(minutes)) return null;

  return new Date(date.getTime() + minutes * 60_000).toISOString();
}

function getParticipantCount(counts: ExamDashboardResponse['examineeCounts'] | undefined, fallbackTotal: number) {
  if (!counts) return 0;

  const registered = counts.registered || counts.total || fallbackTotal;
  if (Number.isFinite(counts.absent)) {
    return Math.max(0, registered - counts.absent);
  }

  return Math.max(counts.connected, counts.completed + counts.disconnected);
}

function buildExamMetrics(exam: AppExam, dashboard: ExamDashboardResponse | null, logs?: DetectionLogInfoResponse[]): ExamMetrics {
  const totalCount = dashboard?.examineeCounts.registered || dashboard?.examineeCounts.total || exam.applicants || 0;
  const participantCount = getParticipantCount(dashboard?.examineeCounts, totalCount);
  const confirmedCount = dashboard?.detectionCounts.confirmed ?? logs?.filter((log) => log.verdict === true).length ?? 0;
  const falsePositiveCount = dashboard?.detectionCounts.falsePositive ?? logs?.filter((log) => log.verdict === false).length ?? 0;
  const pendingCount = dashboard?.detectionCounts.pending ?? logs?.filter((log) => log.verdict === null).length ?? 0;

  return { totalCount, participantCount, confirmedCount, falsePositiveCount, pendingCount };
}

function getActualExamWindow(exam: AppExam, bundle: ExamDetailBundle | null) {
  const statusItems = bundle?.statusHistory?.statusHistory ?? [];
  const startedAt = statusItems.find((item) => item.code === 'EXM_PRG')?.changedAt ?? null;
  const endedAt = [...statusItems].reverse().find((item) => item.code === 'EXM_CMP' || item.code === 'EXM_CAN')?.changedAt ?? null;
  const scheduledStart = bundle?.detail?.scheduledStart ?? `${exam.date}T${exam.time}:00`;
  const scheduledEnd = bundle?.detail?.scheduledEnd ?? (exam.endTime ? `${exam.date}T${exam.endTime}:00` : null);
  const actualStart = startedAt ?? scheduledStart;
  const durationBasedEnd = startedAt && bundle?.detail?.durationMinutes ? addMinutes(startedAt, bundle.detail.durationMinutes) : null;
  const actualEnd = endedAt ?? durationBasedEnd ?? scheduledEnd;

  return {
    date: formatDate(actualStart, exam.date),
    startTime: formatClock(actualStart, exam.time),
    endTime: formatClock(actualEnd, exam.endTime ?? '-')
  };
}

function getVerdictClass(kind: 'confirmed' | 'falsePositive' | 'pending') {
  if (kind === 'confirmed') return 'bg-rose-50 text-rose-700';
  if (kind === 'falsePositive') return 'bg-slate-100 text-slate-700';
  return 'bg-amber-50 text-amber-700';
}

async function loadAllExaminees(examId: string) {
  const loaded: ExamExamineeInfoResponse[] = [];
  let page = 0;
  let isLast = false;

  do {
    const response = await getExamExaminees(examId, { page, size: PAGE_SIZE });
    loaded.push(...response.examinees);
    isLast = response.isLast || page + 1 >= response.totalPages;
    page += 1;
  } while (!isLast && page < MAX_EXAMINEE_PAGES);

  return loaded;
}

async function loadAllDetectionLogs(examId: string) {
  const loaded: DetectionLogInfoResponse[] = [];
  let page = 0;
  let isLast = false;

  do {
    const response = await getDetectionLogs({ examId, page, size: PAGE_SIZE });
    loaded.push(...response.logs);
    isLast = Boolean(response.isLast ?? response.last) || page + 1 >= response.totalPages;
    page += 1;
  } while (!isLast && page < MAX_DETECTION_LOG_PAGES);

  return loaded;
}

function aggregateCandidates(examinees: ExamExamineeInfoResponse[], logs: DetectionLogInfoResponse[]): CandidateRow[] {
  const statsByExamineeId = new Map<number, { confirmedCount: number; falsePositiveCount: number; pendingCount: number }>();

  logs.forEach((log) => {
    const current = statsByExamineeId.get(log.examineeId) ?? {
      confirmedCount: 0,
      falsePositiveCount: 0,
      pendingCount: 0
    };

    if (log.verdict === true) current.confirmedCount += 1;
    else if (log.verdict === false) current.falsePositiveCount += 1;
    else current.pendingCount += 1;

    statsByExamineeId.set(log.examineeId, current);
  });

  return examinees
    .map((examinee) => {
      const stats = statsByExamineeId.get(examinee.examineeId) ?? {
        confirmedCount: 0,
        falsePositiveCount: 0,
        pendingCount: 0
      };

      return {
        examineeId: examinee.examineeId,
        name: examinee.name,
        email: examinee.email,
        ...stats
      };
    })
    .sort((left, right) => left.name.localeCompare(right.name, 'ko-KR'));
}

export function DetectionHistoryPage({
  exams,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onBackHome,
  onOpenDashboard,
  onOpenExamList,
  onOpenActiveExamManagement,
  onOpenCandidateReport,
  initialExamId
}: DetectionHistoryPageProps) {
  const [selectedExamId, setSelectedExamId] = useState<string | null>(initialExamId ?? null);
  const [examTitleKeyword, setExamTitleKeyword] = useState('');
  const [examDateKeyword, setExamDateKeyword] = useState('');
  const [examListPage, setExamListPage] = useState(1);
  const [examListPageSize, setExamListPageSize] = useState(6);
  const [candidateKeyword, setCandidateKeyword] = useState('');
  const [examMetricsById, setExamMetricsById] = useState<Record<string, ExamMetrics>>({});
  const [detailBundle, setDetailBundle] = useState<ExamDetailBundle | null>(null);
  const [examinees, setExaminees] = useState<ExamExamineeInfoResponse[]>([]);
  const [detectionLogs, setDetectionLogs] = useState<DetectionLogInfoResponse[]>([]);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [isReportResending, setIsReportResending] = useState(false);
  const [reportResendMessage, setReportResendMessage] = useState<{ text: string; tone: 'success' | 'danger' } | null>(null);
  const metricsRequestedRef = useRef(new Set<string>());
  const examListRef = useRef<HTMLDivElement>(null);

  const finishedExams = useMemo(() => exams.filter((exam) => exam.status === 'finished'), [exams]);
  const selectedExam = useMemo(() => finishedExams.find((exam) => exam.id === selectedExamId) ?? null, [finishedExams, selectedExamId]);

  const filteredExams = useMemo(() => {
    const normalizedTitle = normalizeSearchText(examTitleKeyword);

    return finishedExams.filter((exam) => {
      const matchesTitle = !normalizedTitle || normalizeSearchText(exam.title).includes(normalizedTitle);
      const matchesDate = !examDateKeyword || exam.date === examDateKeyword;
      return matchesTitle && matchesDate;
    });
  }, [examDateKeyword, examTitleKeyword, finishedExams]);
  const examListPageCount = Math.max(1, Math.ceil(filteredExams.length / examListPageSize));
  const safeExamListPage = Math.min(examListPage, examListPageCount);
  const pagedExams = useMemo(() => {
    const startIndex = (safeExamListPage - 1) * examListPageSize;
    return filteredExams.slice(startIndex, startIndex + examListPageSize);
  }, [examListPageSize, filteredExams, safeExamListPage]);

  const candidateRows = useMemo(() => aggregateCandidates(examinees, detectionLogs), [detectionLogs, examinees]);
  const filteredCandidateRows = useMemo(() => {
    const normalizedKeyword = candidateKeyword.trim().toLowerCase();
    if (!normalizedKeyword) return candidateRows;

    return candidateRows.filter((candidate) => candidate.name.toLowerCase().includes(normalizedKeyword));
  }, [candidateKeyword, candidateRows]);

  const detailMetrics = selectedExam ? buildExamMetrics(selectedExam, detailBundle?.dashboard ?? null, detectionLogs) : null;
  const actualExamWindow = selectedExam ? getActualExamWindow(selectedExam, detailBundle) : null;

  const handleResendReport = useCallback(async () => {
    if (!selectedExam || isReportResending) {
      return;
    }

    setIsReportResending(true);
    setReportResendMessage(null);

    try {
      const response = await dispatchExamReport(selectedExam.id);
      setReportResendMessage({
        text: response.dispatchedCount > 0 ? `재발송 요청 완료 (${response.dispatchedCount}명)` : '재발송 대상 리포트가 없습니다.',
        tone: 'success'
      });
    } catch (error) {
      setReportResendMessage({
        text: error instanceof Error ? error.message : '리포트 재발송에 실패했습니다.',
        tone: 'danger'
      });
    } finally {
      setIsReportResending(false);
    }
  }, [isReportResending, selectedExam]);

  const loadSelectedExam = useCallback(async (exam: AppExam) => {
    setDetailLoading(true);
    setDetailError('');
    setDetailBundle(null);
    setExaminees([]);
    setDetectionLogs([]);
    setCandidateKeyword('');

    try {
      const [dashboardResult, detailResult, statusHistoryResult, examineesResult, logsResult] = await Promise.allSettled([
        getExamDashboard(exam.id),
        getExamDetail(exam.id),
        getExamStatusHistory(exam.id),
        loadAllExaminees(exam.id),
        loadAllDetectionLogs(exam.id)
      ]);

      const dashboard = dashboardResult.status === 'fulfilled' ? dashboardResult.value : null;
      const detail = detailResult.status === 'fulfilled' ? detailResult.value : null;
      const statusHistory = statusHistoryResult.status === 'fulfilled' ? statusHistoryResult.value : null;
      const nextExaminees = examineesResult.status === 'fulfilled' ? examineesResult.value : [];
      const nextLogs = logsResult.status === 'fulfilled' ? logsResult.value : [];

      setDetailBundle({ dashboard, detail, statusHistory });
      setExaminees(nextExaminees);
      setDetectionLogs(nextLogs);
      setExamMetricsById((current) => ({
        ...current,
        [exam.id]: buildExamMetrics(exam, dashboard, nextLogs)
      }));

      if (dashboardResult.status === 'rejected' && examineesResult.status === 'rejected' && logsResult.status === 'rejected') {
        setDetailError('시험 상세 정보를 불러오지 못했습니다.');
      }
    } finally {
      setDetailLoading(false);
    }
  }, []);

  useEffect(() => {
    if (!initialExamId) return;
    setSelectedExamId(initialExamId);
  }, [initialExamId]);

  useEffect(() => {
    setExamListPage(1);
  }, [examDateKeyword, examTitleKeyword]);

  useEffect(() => {
    setExamListPage((current) => Math.min(current, examListPageCount));
  }, [examListPageCount]);

  useEffect(() => {
    setReportResendMessage(null);
    setIsReportResending(false);
  }, [selectedExam?.id]);

  useEffect(() => {
    if (selectedExam) {
      return undefined;
    }

    let animationFrameId: number | null = null;

    const updateExamListPageSize = () => {
      const availableHeight = examListRef.current?.clientHeight ?? 0;
      if (availableHeight <= 0) {
        return;
      }

      const headerHeight = 52;
      const rowHeight = 72;
      const nextPageSize = Math.max(1, Math.floor((availableHeight - headerHeight) / rowHeight));
      setExamListPageSize((current) => (current === nextPageSize ? current : nextPageSize));
    };

    const scheduleUpdate = () => {
      if (animationFrameId !== null) {
        window.cancelAnimationFrame(animationFrameId);
      }

      animationFrameId = window.requestAnimationFrame(() => {
        animationFrameId = null;
        updateExamListPageSize();
      });
    };

    scheduleUpdate();
    window.addEventListener('resize', updateExamListPageSize);

    const resizeObserver = new ResizeObserver(scheduleUpdate);
    if (examListRef.current) {
      resizeObserver.observe(examListRef.current);
    }

    return () => {
      window.removeEventListener('resize', updateExamListPageSize);
      resizeObserver.disconnect();
      if (animationFrameId !== null) {
        window.cancelAnimationFrame(animationFrameId);
      }
    };
  }, [selectedExam]);

  useEffect(() => {
    const missingExams = finishedExams.filter((exam) => !metricsRequestedRef.current.has(exam.id));
    if (missingExams.length === 0) return;

    missingExams.forEach((exam) => metricsRequestedRef.current.add(exam.id));

    setExamMetricsById((current) => {
      const next = { ...current };
      missingExams.forEach((exam) => {
        next[exam.id] = next[exam.id] ?? {
          totalCount: exam.applicants,
          participantCount: 0,
          confirmedCount: 0,
          falsePositiveCount: 0,
          pendingCount: 0,
          loading: true
        };
      });
      return next;
    });

    missingExams.forEach((exam) => {
      void getExamDashboard(exam.id)
        .then((dashboard) => {
          setExamMetricsById((current) => ({
            ...current,
            [exam.id]: buildExamMetrics(exam, dashboard)
          }));
        })
        .catch(() => {
          setExamMetricsById((current) => ({
            ...current,
            [exam.id]: {
              totalCount: exam.applicants,
              participantCount: 0,
              confirmedCount: 0,
              falsePositiveCount: 0,
              pendingCount: 0
            }
          }));
        });
    });
  }, [finishedExams]);

  useEffect(() => {
    if (!selectedExam) {
      setDetailBundle(null);
      setExaminees([]);
      setDetectionLogs([]);
      setDetailError('');
      setDetailLoading(false);
      return;
    }

    void loadSelectedExam(selectedExam);
  }, [loadSelectedExam, selectedExam]);

  return (
    <main className="flex h-screen flex-col overflow-hidden bg-[#f5f8ff] text-slate-950">
      <AdminTopNav
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
        onOpenTodayExams={onOpenActiveExamManagement}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
      />

      <div className="mx-auto flex min-h-0 w-full max-w-[1360px] flex-1 flex-col overflow-hidden px-6 py-4">
        <nav className="flex h-6 shrink-0 items-center gap-2 text-base font-bold leading-none">
          <button type="button" onClick={onBackHome} className="text-slate-500 transition hover:text-blue-600">
            감독관 홈
          </button>
          <LuChevronRight className="h-4 w-4 text-slate-300" />
          {selectedExam ? (
            <>
              <button type="button" onClick={() => setSelectedExamId(null)} className="text-slate-500 transition hover:text-blue-600">
                종료시험관리
              </button>
              <LuChevronRight className="h-4 w-4 text-slate-300" />
              <span className="text-blue-600">시험 상세</span>
            </>
          ) : (
            <span className="text-blue-600">종료시험관리</span>
          )}
        </nav>

        {selectedExam ? (
          <section className="mt-3 flex min-h-0 flex-1 flex-col gap-3 overflow-hidden">
            <section className="shrink-0 rounded-[1.5rem] border border-slate-200 bg-white p-5">
              <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
                <div>
                  <p className="text-base font-extrabold text-blue-600">종료된 시험</p>
                  <h1 className="mt-1 text-3xl font-black tracking-tight text-slate-950">{selectedExam.title}</h1>
                  <div className="mt-3 flex flex-wrap items-center gap-3 text-base font-bold text-slate-600">
                    <span className="inline-flex items-center gap-1.5">
                      <LuCalendarDays className="h-4 w-4 text-blue-500" />
                      {actualExamWindow?.date ?? formatExamDate(selectedExam)}
                    </span>
                    <span className="hidden h-4 w-px bg-slate-200 sm:block" />
                    <span className="inline-flex items-center gap-1.5">
                      <LuClock3 className="h-4 w-4 text-blue-500" />
                      {actualExamWindow ? `${actualExamWindow.startTime} ~ ${actualExamWindow.endTime}` : formatExamTimeRange(selectedExam)}
                    </span>
                  </div>
                </div>
                <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-end">
                  <div className="flex flex-col items-end gap-1">
                    <button
                      type="button"
                      onClick={() => void handleResendReport()}
                      disabled={isReportResending}
                      className="inline-flex h-10 items-center justify-center rounded-xl bg-blue-600 px-3 text-sm font-black text-white shadow-sm transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      {isReportResending ? '재발송 중' : '리포트 재발송'}
                    </button>
                    {reportResendMessage ? (
                      <p className={`max-w-[14rem] truncate text-right text-sm font-bold ${reportResendMessage.tone === 'success' ? 'text-blue-600' : 'text-rose-600'}`}>
                        {reportResendMessage.text}
                      </p>
                    ) : null}
                  </div>
                  <div className="rounded-2xl bg-slate-50 px-5 py-4 text-right">
                    <p className="text-base font-extrabold text-slate-500">참가 인원</p>
                    <p className="mt-1 text-3xl font-black text-slate-950">
                      <AnimatedNumberText value={detailMetrics?.participantCount ?? 0} />
                      <span className="text-xl text-slate-400"> / <AnimatedNumberText value={detailMetrics?.totalCount ?? selectedExam.applicants} /></span>
                    </p>
                  </div>
                </div>
              </div>
            </section>

            <section className="grid shrink-0 grid-cols-1 gap-3 md:grid-cols-3">
              <SummaryCard icon={LuShieldAlert} label="부정 확정" value={`${detailMetrics?.confirmedCount ?? 0}건`} tone="danger" />
              <SummaryCard icon={LuCircleCheck} label="오탐 처리" value={`${detailMetrics?.falsePositiveCount ?? 0}건`} tone="muted" />
              <SummaryCard icon={LuClock3} label="미처리" value={`${detailMetrics?.pendingCount ?? 0}건`} tone="warning" />
            </section>

            <section className="flex min-h-0 flex-1 flex-col overflow-hidden rounded-[1.5rem] border border-slate-200 bg-white p-4 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
              <div className="flex shrink-0 flex-col gap-3 border-b border-slate-100 pb-3 md:flex-row md:items-center md:justify-between">
                <div>
                  <h2 className="text-2xl font-black text-slate-950">응시자 목록</h2>
                </div>
                <label className="relative w-full lg:w-72">
                  <LuSearch className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <input
                    value={candidateKeyword}
                    onChange={(event) => setCandidateKeyword(event.target.value)}
                    placeholder="응시자 이름 검색"
                    className="h-12 w-full rounded-xl border border-slate-200 bg-white pl-9 pr-3 text-base font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  />
                </label>
              </div>
              <div className="min-h-0 flex-1 overflow-y-auto pr-1">
                <table className="min-w-full table-fixed border-separate border-spacing-y-2 text-left">
                  <colgroup>
                    <col className="w-[34%]" />
                    <col className="w-[17%]" />
                    <col className="w-[17%]" />
                    <col className="w-[17%]" />
                    <col className="w-[15%]" />
                  </colgroup>
                  <thead className="sticky top-0 z-10">
                    <tr className="text-base font-extrabold text-slate-500">
                      <th className="rounded-l-2xl bg-slate-50 px-5 py-4">응시자명</th>
                      <th className="bg-slate-50 px-5 py-4">부정 확정</th>
                      <th className="bg-slate-50 px-5 py-4">오탐 처리</th>
                      <th className="bg-slate-50 px-5 py-4">미처리</th>
                      <th className="rounded-r-2xl bg-slate-50 px-5 py-4">상세</th>
                    </tr>
                  </thead>
                  <tbody>
                    {detailLoading ? (
                      <tr>
                        <td colSpan={5} className="h-80 rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 text-center text-base font-semibold text-slate-500">
                          <span className="inline-flex items-center gap-2">
                            <LuLoader className="h-4 w-4 animate-spin" />
                            시험 상세 정보를 불러오는 중입니다.
                          </span>
                        </td>
                      </tr>
                    ) : detailError ? (
                      <tr>
                        <td colSpan={5} className="h-80 rounded-2xl border border-dashed border-rose-200 bg-rose-50/60 text-center text-base font-semibold text-rose-600">
                          {detailError}
                        </td>
                      </tr>
                    ) : filteredCandidateRows.length > 0 ? (
                      filteredCandidateRows.map((candidate) => (
                        <tr key={candidate.examineeId} className="h-[4.5rem] text-base font-semibold text-slate-700">
                          <td className="rounded-l-2xl bg-white px-5 py-0">
                            <div className="flex min-w-0 items-baseline gap-3">
                              <p className="max-w-[42%] truncate text-xl font-extrabold text-slate-900">{candidate.name}</p>
                              <p className="min-w-0 flex-1 truncate text-base font-semibold text-slate-400">{candidate.email}</p>
                            </div>
                          </td>
                          <td className="bg-white px-5 py-0">
                            <span className={`inline-flex rounded-full px-3 py-1 text-base font-extrabold ${getVerdictClass('confirmed')}`}>
                              <AnimatedNumberText value={candidate.confirmedCount} />건
                            </span>
                          </td>
                          <td className="bg-white px-5 py-0">
                            <span className={`inline-flex rounded-full px-3 py-1 text-base font-extrabold ${getVerdictClass('falsePositive')}`}>
                              <AnimatedNumberText value={candidate.falsePositiveCount} />건
                            </span>
                          </td>
                          <td className="bg-white px-5 py-0">
                            <span className={`inline-flex rounded-full px-3 py-1 text-base font-extrabold ${getVerdictClass('pending')}`}>
                              <AnimatedNumberText value={candidate.pendingCount} />건
                            </span>
                          </td>
                          <td className="rounded-r-2xl bg-white px-5 py-0">
                            <button
                              type="button"
                              onClick={() => onOpenCandidateReport?.(selectedExam.id, String(candidate.examineeId))}
                              className="text-left font-bold text-sky-600 transition hover:text-sky-500"
                            >
                              보기
                            </button>
                          </td>
                        </tr>
                      ))
                    ) : (
                      <tr>
                        <td colSpan={5} className="h-80 rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 text-center text-base font-semibold text-slate-500">
                          표시할 응시자가 없습니다.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </section>
          </section>
        ) : (
          <section className="mt-3 flex min-h-0 flex-1 flex-col overflow-hidden rounded-[1.5rem] border border-slate-200 bg-white p-4 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
            <div className="flex shrink-0 flex-col gap-4 border-b border-slate-100 pb-4 md:flex-row md:items-end md:justify-between">
              <div>
                <p className="text-base font-extrabold text-blue-600">종료시험관리</p>
                <h1 className="mt-1 text-3xl font-black tracking-tight text-slate-950">종료된 시험 목록</h1>
              </div>
              <div className="grid w-full grid-cols-1 gap-3 sm:grid-cols-2 xl:w-[34rem]">
                <label>
                  <span className="mb-1.5 block text-sm font-extrabold text-slate-600">시험명</span>
                  <div className="relative">
                    <LuSearch className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                    <input
                      value={examTitleKeyword}
                      onChange={(event) => setExamTitleKeyword(event.target.value)}
                      placeholder="시험명 검색"
                      className="h-12 w-full rounded-xl border border-slate-200 bg-white pl-9 pr-3 text-base font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                    />
                  </div>
                </label>
                <label>
                  <span className="mb-1.5 block text-sm font-extrabold text-slate-600">날짜</span>
                  <input
                    type="date"
                    value={examDateKeyword}
                    onChange={(event) => setExamDateKeyword(event.target.value)}
                    className="h-12 w-full rounded-xl border border-slate-200 bg-white px-3 text-base font-semibold text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  />
                </label>
              </div>
            </div>

            <div ref={examListRef} className="min-h-0 flex-1 overflow-hidden pr-1">
              <table className="min-w-full table-fixed border-separate border-spacing-y-2 text-left">
                <colgroup>
                  <col className="w-[30%]" />
                  <col className="w-[15%]" />
                  <col className="w-[18%]" />
                  <col className="w-[13%]" />
                  <col className="w-[13%]" />
                  <col className="w-[11%]" />
                </colgroup>
                <thead className="sticky top-0 z-10">
                  <tr className="text-base font-extrabold text-slate-500">
                    <th className="rounded-l-2xl bg-slate-50 px-5 py-4">시험명</th>
                    <th className="bg-slate-50 px-5 py-4">날짜</th>
                    <th className="bg-slate-50 px-5 py-4">시험 시각</th>
                    <th className="bg-slate-50 px-5 py-4">총 인원수</th>
                    <th className="bg-slate-50 px-5 py-4">참가자수</th>
                    <th className="rounded-r-2xl bg-slate-50 px-5 py-4">상세보기</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredExams.length > 0 ? (
                    pagedExams.map((exam) => {
                      const metrics = examMetricsById[exam.id];

                      return (
                        <tr key={exam.id} className="h-[4.5rem] text-base font-semibold text-slate-700">
                          <td className="rounded-l-2xl bg-white px-5 py-0">
                            <p className="truncate text-xl font-extrabold text-slate-900">{exam.title}</p>
                          </td>
                          <td className="bg-white px-5 py-0">{formatExamDate(exam)}</td>
                          <td className="bg-white px-5 py-0">{formatExamTimeRange(exam)}</td>
                          <td className="bg-white px-5 py-0">
                            {metrics?.loading ? <LuLoader className="h-4 w-4 animate-spin text-slate-400" /> : <><AnimatedNumberText value={metrics?.totalCount ?? exam.applicants} />명</>}
                          </td>
                          <td className="bg-white px-5 py-0">
                            {metrics?.loading ? <LuLoader className="h-4 w-4 animate-spin text-slate-400" /> : <><AnimatedNumberText value={metrics?.participantCount ?? 0} />명</>}
                          </td>
                          <td className="rounded-r-2xl bg-white px-5 py-0">
                            <button
                              type="button"
                              onClick={() => setSelectedExamId(exam.id)}
                              className="text-left text-lg font-bold text-sky-600 transition hover:text-sky-500"
                            >
                              보기
                            </button>
                          </td>
                        </tr>
                      );
                    })
                  ) : (
                    <tr>
                      <td colSpan={6} className="h-96 rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 text-center text-base font-semibold text-slate-500">
                        조건에 맞는 종료 시험이 없습니다.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>

            <div className="mt-3 flex shrink-0 items-center justify-between gap-3 border-t border-slate-100 pt-3 text-base font-semibold text-slate-500">
              <span>
                총 <AnimatedNumberText value={filteredExams.length} />개 시험
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setExamListPage((page) => Math.max(1, page - 1))}
                  disabled={safeExamListPage === 1}
                  className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 text-base font-bold text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  <LuChevronLeft className="h-4 w-4" />
                  이전
                </button>
                <span className="min-w-16 text-center text-base font-extrabold text-slate-700">
                  <AnimatedNumberText value={safeExamListPage} /> / <AnimatedNumberText value={examListPageCount} />
                </span>
                <button
                  type="button"
                  onClick={() => setExamListPage((page) => Math.min(examListPageCount, page + 1))}
                  disabled={safeExamListPage === examListPageCount}
                  className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 text-base font-bold text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  다음
                  <LuChevronRight className="h-4 w-4" />
                </button>
              </div>
            </div>
          </section>
        )}
      </div>
    </main>
  );
}

function SummaryCard({
  icon: Icon,
  label,
  value,
  tone
}: {
  icon: typeof LuClipboardList;
  label: string;
  value: string;
  tone: 'danger' | 'muted' | 'warning' | 'primary';
}) {
  const toneMap = {
    danger: {
      iconBg: 'bg-rose-50',
      iconColor: 'text-rose-500',
      valueColor: 'text-rose-600'
    },
    muted: {
      iconBg: 'bg-slate-100',
      iconColor: 'text-slate-500',
      valueColor: 'text-slate-700'
    },
    warning: {
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-500',
      valueColor: 'text-amber-600'
    },
    primary: {
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600',
      valueColor: 'text-blue-600'
    }
  } satisfies Record<
    typeof tone,
    {
      iconBg: string;
      iconColor: string;
      valueColor: string;
    }
  >;
  const currentTone = toneMap[tone];

  return (
    <article className="rounded-2xl border border-slate-200 bg-white px-5 py-4 shadow-sm">
      <div className="flex items-center gap-4">
        <div className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-full ${currentTone.iconBg}`}>
          <Icon className={`h-6 w-6 ${currentTone.iconColor}`} />
        </div>
        <div>
          <p className="text-base font-semibold text-slate-600">{label}</p>
          <p className={`mt-0.5 text-3xl font-bold tracking-tight ${currentTone.valueColor}`}>
            <AnimatedNumberText value={value} />
          </p>
        </div>
      </div>
    </article>
  );
}
