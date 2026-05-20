import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Navigate, Route, Routes, useNavigate, useParams, useSearchParams } from 'react-router-dom';

import { LandingPage } from '@components/landing/LandingPage';
import { ActiveExamManagementRoute } from '@/pages/active-exam-management/ActiveExamManagementRoute';
import { CreateExamPage, type CreateExamInitialCandidate, type CreateExamInitialDetail, type CreateExamPayload, type CreateExamSubmitResult } from '@/pages/create-exam/CreateExamPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { DetectionHistoryPage } from '@/pages/history/DetectionHistoryPage';
import { LiveCandidateReportRoute } from '@/pages/live-candidate-report/LiveCandidateReportRoute';
import { LoginPage } from '@/pages/login/LoginPage';
import { MonitoringPage } from '@/pages/monitoring/MonitoringPage';
import { SignUpPage } from '@/pages/signup/SignUpPage';
import { VisualCheckMockPage } from '@/pages/visual-check-mock/VisualCheckMockPage';
import { AUTH_EXPIRED_EVENT, changeExamStatus, createExam, deleteExam, deleteExamExaminee, getExamCalendar, getExamCursorList, getExamDetail, getExamExaminees, getExamsByDate, getMe, login, logout, registerExamExaminee, reissueExamExamineePin, signUp, updateExam, updateExamExaminee, type ChangeExamStatusResponse, type ExamCalendarItemResponse, type ExamDetailResponse, type ExamInfoResponse, type ExamStatusCodeValue, type ExamStatusValue, type ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';

type CurrentUser = {
  proctorId: ProctorMeResponse['proctorId'];
  name: ProctorMeResponse['name'];
  admin: ProctorMeResponse['admin'];
  email: string | null;
  organization: string | null;
  phone: string | null;
  lastLoginAt: string | null;
};

function toCurrentUser(user: Pick<CurrentUser, 'proctorId' | 'name' | 'admin'> & Partial<CurrentUser>): CurrentUser {
  return {
    proctorId: user.proctorId,
    name: user.name,
    admin: user.admin,
    email: user.email ?? null,
    organization: user.organization ?? null,
    phone: user.phone ?? null,
    lastLoginAt: user.lastLoginAt ?? null
  };
}

function clearStoredAuth() {
  localStorage.removeItem('accessToken');
  localStorage.removeItem('proctorId');
  localStorage.removeItem('proctorName');
}

function syncStoredUser(user: CurrentUser) {
  localStorage.setItem('proctorId', String(user.proctorId));
  localStorage.setItem('proctorName', user.name);
}

function mapExamStatus(status: ExamInfoResponse['currentStatus'], scheduledStart: string, _scheduledEnd: string, admissionStartAt?: string | null): AppExam['status'] {
  const now = Date.now();
  const readinessTime = getReadinessTime(scheduledStart, admissionStartAt);

  if (status === 'IN_PROGRESS') {
    return 'in-progress';
  }

  if (status === 'SCHEDULED') {
    if (Number.isFinite(readinessTime) && readinessTime <= now) {
      return 'ready';
    }

    return 'scheduled';
  }

  return 'finished';
}

function toExamDateTime(date: string, time?: string) {
  if (!time) return Number.NaN;
  const normalizedTime = time.length === 5 ? `${time}:00` : time;
  return new Date(`${date}T${normalizedTime}`).getTime();
}

function getExamTimeRange(exam: AppExam) {
  const startTime = toExamDateTime(exam.date, exam.time);
  const endTime = toExamDateTime(exam.date, exam.endTime);
  const admissionStartAt = getKnownAdmissionStartAt(exam);
  const admissionStartTime = admissionStartAt ? new Date(admissionStartAt).getTime() : Number.NaN;
  const readinessTime = Number.isFinite(admissionStartTime) ? admissionStartTime : startTime;
  return { startTime, endTime, readinessTime };
}

function isExamCurrentlyActive(exam: AppExam, now = Date.now()) {
  if (exam.serverStatus === 'COMPLETED' || exam.serverStatus === 'CANCELLED') return false;

  const { readinessTime } = getExamTimeRange(exam);

  if (exam.serverStatus === 'IN_PROGRESS') {
    return true;
  }

  if (exam.serverStatus === 'SCHEDULED') {
    return Number.isFinite(readinessTime) && now >= readinessTime;
  }

  return exam.status === 'ready' || exam.status === 'in-progress';
}

function hasTerminalServerStatus(exam: AppExam) {
  return exam.serverStatus === 'COMPLETED' || exam.serverStatus === 'CANCELLED';
}

function normalizeExamStatusByTime(exam: AppExam): AppExam['status'] {
  const now = Date.now();
  const { readinessTime } = getExamTimeRange(exam);

  if (exam.serverStatus === 'COMPLETED' || exam.serverStatus === 'CANCELLED') return 'finished';
  if (exam.serverStatus === 'IN_PROGRESS') return 'in-progress';
  if (exam.serverStatus === 'SCHEDULED') return Number.isFinite(readinessTime) && now >= readinessTime ? 'ready' : 'scheduled';

  if (!Number.isFinite(readinessTime)) return exam.status;
  if (now >= readinessTime && exam.status === 'scheduled') return 'ready';
  return 'scheduled';
}

function normalizeExamByTime(exam: AppExam): AppExam {
  const nextStatus = normalizeExamStatusByTime(exam);
  return nextStatus === exam.status ? exam : { ...exam, status: nextStatus };
}

function normalizeExamsByTime(exams: AppExam[]) {
  let changed = false;
  const normalizedExams = exams.map((exam) => {
    const normalizedExam = normalizeExamByTime(exam);
    if (normalizedExam !== exam) {
      changed = true;
    }
    return normalizedExam;
  });

  return changed ? normalizedExams : exams;
}

function mergeExamLists(...examLists: AppExam[][]) {
  const merged = new Map<string, AppExam>();
  for (const exam of examLists.flat()) {
    const normalizedExam = normalizeExamByTime(exam);
    const existingExam = merged.get(exam.id);

    if (
      !existingExam ||
      (!hasTerminalServerStatus(existingExam) && hasTerminalServerStatus(normalizedExam)) ||
      (!hasTerminalServerStatus(existingExam) && isExamCurrentlyActive(normalizedExam) && !isExamCurrentlyActive(existingExam))
    ) {
      merged.set(exam.id, normalizedExam);
    }
  }
  return Array.from(merged.values());
}

function findActiveExam(...examLists: AppExam[][]) {
  const openExams = mergeExamLists(...examLists).filter((exam) => isExamCurrentlyActive(exam));
  return openExams.find((exam) => exam.status === 'in-progress') ?? openExams[0] ?? null;
}

const EXAM_STATUS_BY_DB_CODE: Record<ExamStatusCodeValue, ExamStatusValue> = {
  EXM_SCH: 'SCHEDULED',
  EXM_PRG: 'IN_PROGRESS',
  EXM_CMP: 'COMPLETED',
  EXM_CAN: 'CANCELLED'
};
const SCHEDULE_CONFLICT_CHECK_PAGE_SIZE = 50;
const SCHEDULE_CONFLICT_CHECK_MAX_PAGES = 10;
const EXAM_TIME_STATUS_SYNC_INTERVAL_MS = 1_000;
const EXPIRED_READY_EXAM_CLEANUP_INTERVAL_MS = 5_000;
const EXPIRED_READY_EXAM_CLEANUP_RETRY_MS = 30_000;
const EXPIRED_READY_EXAM_CLEANUP_TOAST_STORAGE_KEY = 'expiredReadyExamCleanupToast';
const examAdmissionStartAtCache = new Map<string, string | null>();

function getOptionalAdmissionStartAt(source: { admissionStartAt?: string | null }) {
  return Object.prototype.hasOwnProperty.call(source, 'admissionStartAt') ? source.admissionStartAt ?? null : undefined;
}

function cacheExamAdmissionStartAt(examId: number | string, admissionStartAt: string | null | undefined) {
  if (admissionStartAt !== undefined) {
    examAdmissionStartAtCache.set(String(examId), admissionStartAt);
  }
}

function getKnownAdmissionStartAt(exam: AppExam) {
  if (exam.admissionStartAt !== undefined) {
    return exam.admissionStartAt;
  }

  return examAdmissionStartAtCache.get(exam.id);
}

function getReadinessTime(scheduledStart: string, admissionStartAt?: string | null) {
  const startTime = new Date(scheduledStart).getTime();
  const admissionTime = admissionStartAt ? new Date(admissionStartAt).getTime() : Number.NaN;

  return Number.isFinite(admissionTime) ? admissionTime : startTime;
}

function getBaseUiStatus(serverStatus: ExamStatusValue, scheduledStart?: string, admissionStartAt?: string | null): AppExam['status'] {
  if (serverStatus === 'IN_PROGRESS') return 'in-progress';
  if (serverStatus !== 'SCHEDULED') return 'finished';

  const readinessTime = scheduledStart ? getReadinessTime(scheduledStart, admissionStartAt) : Number.NaN;
  return Number.isFinite(readinessTime) && Date.now() >= readinessTime ? 'ready' : 'scheduled';
}

function withServerStatus(exam: AppExam, serverStatus: ExamStatusValue): AppExam {
  return normalizeExamByTime({ ...exam, serverStatus, status: getBaseUiStatus(serverStatus, `${exam.date}T${exam.time}:00`, getKnownAdmissionStartAt(exam)) });
}

function updateExamServerStatus(exams: AppExam[], examId: string, serverStatus: ExamStatusValue) {
  return exams.map((exam) => (exam.id === examId ? withServerStatus(exam, serverStatus) : exam));
}

function getDueExamStatusSteps(exam: AppExam, now = Date.now()): ExamStatusCodeValue[] {
  void exam;
  void now;
  return [];
}

function mapExamInfoToAppExam(exam: ExamInfoResponse): AppExam {
  const [date, startTimeWithSeconds] = exam.scheduledStart.split('T');
  const [, endTimeWithSeconds] = exam.scheduledEnd.split('T');
  const admissionStartAt = getOptionalAdmissionStartAt(exam);
  cacheExamAdmissionStartAt(exam.examId, admissionStartAt);

  return {
    id: String(exam.examId),
    title: exam.title,
    date,
    time: startTimeWithSeconds.slice(0, 5),
    endTime: endTimeWithSeconds.slice(0, 5),
    admissionStartAt,
    status: mapExamStatus(exam.currentStatus, exam.scheduledStart, exam.scheduledEnd, admissionStartAt),
    serverStatus: exam.currentStatus,
    applicants: exam.examineeCount,
    alerts: 0
  };
}

function mapExamDetailToAppExam(exam: ExamDetailResponse): AppExam {
  const [date, startTimeWithSeconds] = exam.scheduledStart.split('T');
  const [, endTimeWithSeconds] = exam.scheduledEnd.split('T');
  cacheExamAdmissionStartAt(exam.examId, exam.admissionStartAt);

  return {
    id: String(exam.examId),
    title: exam.title,
    date,
    time: startTimeWithSeconds.slice(0, 5),
    endTime: endTimeWithSeconds.slice(0, 5),
    admissionStartAt: exam.admissionStartAt,
    status: mapExamStatus(exam.currentStatus, exam.scheduledStart, exam.scheduledEnd, exam.admissionStartAt),
    serverStatus: exam.currentStatus,
    applicants: 0,
    alerts: 0
  };
}

async function hydrateExamAdmissionStartAt(exams: AppExam[]) {
  const examsWithCachedAdmission = exams.map((exam) => {
    const cachedAdmissionStartAt = getKnownAdmissionStartAt(exam);
    return exam.admissionStartAt === undefined && cachedAdmissionStartAt !== undefined ? { ...exam, admissionStartAt: cachedAdmissionStartAt } : exam;
  });
  const examsNeedingDetail = examsWithCachedAdmission.filter((exam) => /^\d+$/.test(exam.id) && exam.serverStatus === 'SCHEDULED' && exam.admissionStartAt === undefined);

  if (examsNeedingDetail.length === 0) {
    return normalizeExamsByTime(examsWithCachedAdmission);
  }

  const results = await Promise.allSettled(examsNeedingDetail.map(async (exam) => [exam.id, (await getExamDetail(exam.id)).admissionStartAt] as const));
  const admissionStartAtByExamId = new Map<string, string | null>();

  results.forEach((result) => {
    if (result.status === 'fulfilled') {
      const [examId, admissionStartAt] = result.value;
      admissionStartAtByExamId.set(examId, admissionStartAt);
      cacheExamAdmissionStartAt(examId, admissionStartAt);
    }
  });

  return normalizeExamsByTime(
    examsWithCachedAdmission.map((exam) =>
      admissionStartAtByExamId.has(exam.id) ? { ...exam, admissionStartAt: admissionStartAtByExamId.get(exam.id) ?? null } : exam
    )
  );
}

function isScheduledExamForConflictCheck(exam: AppExam) {
  return exam.serverStatus === 'SCHEDULED' || (!exam.serverStatus && exam.status === 'scheduled');
}

function isExpiredUnstartedReadyExam(exam: AppExam, now = Date.now()) {
  if (!/^\d+$/.test(exam.id)) return false;
  if (exam.serverStatus !== 'SCHEDULED') return false;

  const { startTime, endTime } = getExamTimeRange(exam);
  return Number.isFinite(startTime) && Number.isFinite(endTime) && now >= startTime && now >= endTime;
}

function findExpiredUnstartedReadyExams(sourceExams: AppExam[], now = Date.now()) {
  const uniqueExams = Array.from(new Map(sourceExams.map((exam) => [exam.id, exam])).values());
  return uniqueExams.filter((exam) => isExpiredUnstartedReadyExam(exam, now));
}

function removeExamIds(sourceExams: AppExam[], examIds: Set<string>) {
  if (examIds.size === 0) return sourceExams;
  const filteredExams = sourceExams.filter((exam) => !examIds.has(exam.id));
  return filteredExams.length === sourceExams.length ? sourceExams : filteredExams;
}

function buildExpiredReadyExamCleanupMessage(deletedExams: AppExam[]) {
  if (deletedExams.length === 1) {
    return `시작되지 않은 준비 중 시험 "${deletedExams[0].title}"이 종료 시간을 지나 자동 삭제되었습니다.`;
  }

  return `시작되지 않은 준비 중 시험 ${deletedExams.length}개가 종료 시간을 지나 자동 삭제되었습니다.`;
}

function readStoredExpiredReadyExamCleanupToast() {
  try {
    return localStorage.getItem(EXPIRED_READY_EXAM_CLEANUP_TOAST_STORAGE_KEY);
  } catch {
    return null;
  }
}

function storeExpiredReadyExamCleanupToast(message: string) {
  try {
    localStorage.setItem(EXPIRED_READY_EXAM_CLEANUP_TOAST_STORAGE_KEY, message);
  } catch {
    // Toast persistence is best-effort only.
  }
}

function clearStoredExpiredReadyExamCleanupToast() {
  try {
    localStorage.removeItem(EXPIRED_READY_EXAM_CLEANUP_TOAST_STORAGE_KEY);
  } catch {
    // Toast persistence is best-effort only.
  }
}

function getExamTimeLabel(exam: AppExam) {
  return exam.endTime ? `${exam.time} ~ ${exam.endTime}` : exam.time;
}

function findScheduledExamConflict(sourceExams: AppExam[], payload: CreateExamPayload, excludeExamId?: string) {
  const nextStart = new Date(payload.scheduledStart).getTime();
  const nextEnd = new Date(payload.scheduledEnd).getTime();
  if (!Number.isFinite(nextStart) || !Number.isFinite(nextEnd)) {
    return null;
  }

  const uniqueExams = Array.from(new Map(sourceExams.map((exam) => [exam.id, exam])).values());
  return (
    uniqueExams.find((exam) => {
      if (excludeExamId && exam.id === excludeExamId) return false;
      if (!isScheduledExamForConflictCheck(exam)) return false;

      const existingStart = toExamDateTime(exam.date, exam.time);
      const existingEnd = toExamDateTime(exam.date, exam.endTime);
      if (!Number.isFinite(existingStart) || !Number.isFinite(existingEnd)) return false;

      return existingStart < nextEnd && existingEnd > nextStart;
    }) ?? null
  );
}

function buildScheduleConflictMessage(conflictExam: AppExam) {
  return `이미 예정된 시험과 시간이 겹칩니다. (${conflictExam.title}, ${conflictExam.date} ${getExamTimeLabel(conflictExam)})`;
}

async function fetchScheduledExamsForConflictCheck() {
  const loadedExams: AppExam[] = [];
  let cursor: string | null = null;
  let pageCount = 0;

  do {
    const response = await getExamCursorList({
      status: ['SCHEDULED'],
      cursor,
      limit: SCHEDULE_CONFLICT_CHECK_PAGE_SIZE
    });
    loadedExams.push(...response.items.map(mapExamInfoToAppExam));
    cursor = response.nextCursor;
    pageCount += 1;
  } while (cursor && pageCount < SCHEDULE_CONFLICT_CHECK_MAX_PAGES);

  return loadedExams;
}

function getKoreaTodayKey() {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Seoul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).formatToParts(new Date());
  const values = Object.fromEntries(parts.map((part) => [part.type, part.value]));

  return `${values.year}-${values.month}-${values.day}`;
}

function getYearMonthFromDateKey(dateKey: string) {
  return dateKey.slice(0, 7);
}

function AuthLoadingScreen() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-6">
      <div className="rounded-[2rem] border border-slate-200 bg-white px-8 py-7 text-center shadow-[0_24px_60px_rgba(15,23,42,0.08)]">
        <p className="text-lg font-black tracking-tight text-slate-900">인증 정보를 확인하는 중입니다.</p>
        <p className="mt-2 text-sm font-semibold text-slate-500">잠시만 기다려주세요.</p>
      </div>
    </div>
  );
}

function CenterNoticeToast({ message }: { message: string }) {
  return (
    <div className="pointer-events-none fixed inset-0 z-[90] flex items-center justify-center px-6">
      <div className="w-full max-w-xl rounded-[2rem] border border-slate-200 bg-white px-8 py-7 text-center shadow-[0_30px_90px_rgba(15,23,42,0.22)]">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-blue-50 text-3xl font-black text-blue-600">!</div>
        <p className="mt-5 text-2xl font-black tracking-tight text-slate-950">{message}</p>
      </div>
    </div>
  );
}

function ProtectedRoute({
  authLoading,
  currentUser,
  children
}: {
  authLoading: boolean;
  currentUser: CurrentUser | null;
  children: React.ReactNode;
}) {
  if (authLoading) {
    return <AuthLoadingScreen />;
  }

  if (!currentUser) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
}

function PublicOnlyRoute({
  authLoading,
  currentUser,
  children
}: {
  authLoading: boolean;
  currentUser: CurrentUser | null;
  children: React.ReactNode;
}) {
  if (authLoading) {
    return <AuthLoadingScreen />;
  }

  if (currentUser) {
    return <Navigate to="/dashboard" replace />;
  }

  return <>{children}</>;
}

export function App() {
  const navigate = useNavigate();
  const [exams, setExams] = useState<AppExam[]>([]);
  const [dashboardExams, setDashboardExams] = useState<AppExam[]>([]);
  const [dashboardCalendarItems, setDashboardCalendarItems] = useState<ExamCalendarItemResponse[]>([]);
  const [currentUser, setCurrentUser] = useState<CurrentUser | null>(null);
  const [authLoading, setAuthLoading] = useState(true);
  const [dashboardToastMessage, setDashboardToastMessage] = useState<string | null>(() => readStoredExpiredReadyExamCleanupToast());
  const statusSyncInFlightRef = useRef(new Set<string>());
  const statusSyncRetryAtRef = useRef(new Map<string, number>());
  const expiredReadyExamCleanupInFlightRef = useRef(new Set<string>());
  const expiredReadyExamCleanupRetryAtRef = useRef(new Map<string, number>());

  const refreshCurrentUser = useCallback(async () => {
    const user = await getMe();
    const nextUser = toCurrentUser(user);

    setCurrentUser(nextUser);
    syncStoredUser(nextUser);

    return user;
  }, []);

  const refreshExams = useCallback(async () => {
    const loadedExams: AppExam[] = [];
    let cursor: string | null = null;
    let pageCount = 0;

    do {
      const response = await getExamCursorList({ cursor, limit: 50 });
      loadedExams.push(...response.items.map(mapExamInfoToAppExam));
      cursor = response.nextCursor;
      pageCount += 1;
    } while (cursor && pageCount < 5);

    setExams(await hydrateExamAdmissionStartAt(loadedExams));
  }, []);

  const refreshDashboardCalendar = useCallback(async (yearMonth: string) => {
    const response = await getExamCalendar(yearMonth);
    setDashboardCalendarItems(response.items);
  }, []);

  const refreshDashboardDateExams = useCallback(async (date: string) => {
    const loadedExams: AppExam[] = [];
    let page = 0;
    let isLast = false;

    do {
      const response = await getExamsByDate({ date, page, size: 50 });
      loadedExams.push(...response.exams.map(mapExamInfoToAppExam));
      isLast = response.isLast;
      page += 1;
    } while (!isLast && page < 10);

    setDashboardExams(await hydrateExamAdmissionStartAt(loadedExams));
  }, []);

  const refreshDashboardData = useCallback(async (date = getKoreaTodayKey()) => {
    await Promise.all([refreshDashboardCalendar(getYearMonthFromDateKey(date)), refreshDashboardDateExams(date)]);
  }, [refreshDashboardCalendar, refreshDashboardDateExams]);

  useEffect(() => {
    const handleAuthExpired = () => {
      clearStoredAuth();
      setCurrentUser(null);
      setExams([]);
      setDashboardExams([]);
      setDashboardCalendarItems([]);
      setDashboardToastMessage(null);
      navigate('/login', { replace: true });
    };

    window.addEventListener(AUTH_EXPIRED_EVENT, handleAuthExpired);

    return () => {
      window.removeEventListener(AUTH_EXPIRED_EVENT, handleAuthExpired);
    };
  }, [navigate]);

  const cleanupExpiredReadyExams = useCallback(async (sourceExams: AppExam[]) => {
    const now = Date.now();
    const expiredExams = findExpiredUnstartedReadyExams(sourceExams, now);
    const deletedExams: AppExam[] = [];

    for (const exam of expiredExams) {
      const retryAt = expiredReadyExamCleanupRetryAtRef.current.get(exam.id) ?? 0;
      if (expiredReadyExamCleanupInFlightRef.current.has(exam.id) || retryAt > now) continue;

      expiredReadyExamCleanupInFlightRef.current.add(exam.id);
      try {
        await deleteExam(exam.id);
        expiredReadyExamCleanupRetryAtRef.current.delete(exam.id);
        deletedExams.push(exam);
      } catch {
        expiredReadyExamCleanupRetryAtRef.current.set(exam.id, Date.now() + EXPIRED_READY_EXAM_CLEANUP_RETRY_MS);
      } finally {
        expiredReadyExamCleanupInFlightRef.current.delete(exam.id);
      }
    }

    if (deletedExams.length === 0) return;

    const deletedExamIds = new Set(deletedExams.map((exam) => exam.id));
    const toastMessage = buildExpiredReadyExamCleanupMessage(deletedExams);
    setExams((current) => removeExamIds(current, deletedExamIds));
    setDashboardExams((current) => removeExamIds(current, deletedExamIds));
    storeExpiredReadyExamCleanupToast(toastMessage);
    setDashboardToastMessage(toastMessage);
    await Promise.allSettled([refreshExams(), refreshDashboardData()]);
  }, [refreshDashboardData, refreshExams]);

  const syncDueExamStatuses = useCallback(async (sourceExams: AppExam[]) => {
    const uniqueExams = Array.from(new Map(sourceExams.map((exam) => [exam.id, exam])).values());
    const now = Date.now();

    for (const exam of uniqueExams) {
      const steps = getDueExamStatusSteps(exam, now);

      for (const code of steps) {
        const syncKey = `${exam.id}:${code}`;
        const retryAt = statusSyncRetryAtRef.current.get(syncKey) ?? 0;
        if (statusSyncInFlightRef.current.has(syncKey) || retryAt > Date.now()) continue;

        statusSyncInFlightRef.current.add(syncKey);
        try {
          const response = await changeExamStatus(exam.id, code);
          const serverStatus = EXAM_STATUS_BY_DB_CODE[response.statusCode];
          const responseExamId = String(response.examId);
          statusSyncRetryAtRef.current.delete(syncKey);
          setExams((current) => updateExamServerStatus(current, responseExamId, serverStatus));
          setDashboardExams((current) => updateExamServerStatus(current, responseExamId, serverStatus));
        } catch {
          statusSyncRetryAtRef.current.set(syncKey, Date.now() + 30_000);
          void refreshExams();
          void refreshDashboardData();
          break;
        } finally {
          statusSyncInFlightRef.current.delete(syncKey);
        }
      }
    }
  }, [refreshDashboardData, refreshExams]);

  useEffect(() => {
    const accessToken = localStorage.getItem('accessToken');

    if (!accessToken) {
      setAuthLoading(false);
      return;
    }

    let isMounted = true;

    void refreshCurrentUser()
      .then(async () => {
        if (!isMounted) {
          return;
        }

        try {
          await Promise.all([refreshExams(), refreshDashboardData()]);
        } catch {
          if (!isMounted) {
            return;
          }

          setExams([]);
        }
      })
      .catch(() => {
        if (!isMounted) {
          return;
        }

        clearStoredAuth();
        setCurrentUser(null);
      })
      .finally(() => {
        if (!isMounted) {
          return;
        }

        setAuthLoading(false);
      });

    return () => {
      isMounted = false;
    };
  }, [refreshCurrentUser, refreshDashboardData, refreshExams]);

  useEffect(() => {
    if (!currentUser) return;

    const storedToastMessage = readStoredExpiredReadyExamCleanupToast();
    if (storedToastMessage) {
      setDashboardToastMessage(storedToastMessage);
    }
  }, [currentUser]);

  useEffect(() => {
    if (!currentUser) return;

    const syncTimeDerivedStatuses = () => {
      setExams((current) => normalizeExamsByTime(current));
      setDashboardExams((current) => normalizeExamsByTime(current));
    };

    syncTimeDerivedStatuses();
    const intervalId = window.setInterval(syncTimeDerivedStatuses, EXAM_TIME_STATUS_SYNC_INTERVAL_MS);

    return () => window.clearInterval(intervalId);
  }, [currentUser]);

  useEffect(() => {
    if (!currentUser) return;

    const cleanupExpiredExams = () => {
      void cleanupExpiredReadyExams([...exams, ...dashboardExams]);
    };

    cleanupExpiredExams();
    const intervalId = window.setInterval(cleanupExpiredExams, EXPIRED_READY_EXAM_CLEANUP_INTERVAL_MS);

    return () => window.clearInterval(intervalId);
  }, [cleanupExpiredReadyExams, currentUser, dashboardExams, exams]);

  useEffect(() => {
    if (!currentUser) return;
    void syncDueExamStatuses([...exams, ...dashboardExams]);
  }, [currentUser, dashboardExams, exams, syncDueExamStatuses]);

  const handleCreateExam = async (payload: CreateExamPayload): Promise<CreateExamSubmitResult> => {
    const scheduledExams = await fetchScheduledExamsForConflictCheck();
    const conflictExam = findScheduledExamConflict([...exams, ...dashboardExams, ...scheduledExams], payload);
    if (conflictExam) {
      throw new Error(buildScheduleConflictMessage(conflictExam));
    }

    // CreateExamPage에서 넘긴 폼 값을 백엔드 시험 생성 API 스펙으로 변환한다.
    const createdExam = await createExam({
      title: payload.title,
      description: payload.description,
      admissionStartAt: payload.admissionStartAt,
      scheduledStart: payload.scheduledStart,
      scheduledEnd: payload.scheduledEnd,
      durationMinutes: payload.durationMinutes,
      maxExaminees: payload.maxExaminees,
      examinees: payload.examinees
    });
    cacheExamAdmissionStartAt(createdExam.examId, payload.admissionStartAt);
    await refreshExams();
    await refreshDashboardData(payload.date);

    return { createdExam };
  };

  const handleUpdateExam = async (examId: string, payload: CreateExamPayload) => {
    const scheduledExams = await fetchScheduledExamsForConflictCheck();
    const conflictExam = findScheduledExamConflict([...exams, ...dashboardExams, ...scheduledExams], payload, examId);
    if (conflictExam) {
      throw new Error(buildScheduleConflictMessage(conflictExam));
    }

    if (/^\d+$/.test(examId)) {
      cacheExamAdmissionStartAt(examId, payload.admissionStartAt);
      await updateExam(examId, {
        title: payload.title,
        description: payload.description,
        admissionStartAt: payload.admissionStartAt,
        scheduledStart: payload.scheduledStart,
        scheduledEnd: payload.scheduledEnd,
        durationMinutes: payload.durationMinutes,
        maxExaminees: payload.maxExaminees
      });

      await Promise.all(payload.deletedExamineeIds.map((examineeId) => deleteExamExaminee(examineeId)));
      await Promise.all(
        payload.examinees
          .filter((examinee): examinee is { examineeId: number; name: string; email: string } => examinee.examineeId !== undefined)
          .map((examinee) =>
            updateExamExaminee(examinee.examineeId, {
              name: examinee.name,
              email: examinee.email
            })
          )
      );
      await Promise.all(
        payload.examinees
          .filter((examinee) => examinee.examineeId === undefined)
          .map((examinee) =>
            registerExamExaminee(examId, {
              name: examinee.name,
              email: examinee.email
            })
          )
      );
      await refreshExams();
      await refreshDashboardData(payload.date);
      return;
    }

    setExams((current) =>
      current.map((exam) =>
        exam.id === examId
          ? {
              ...exam,
              title: payload.title,
              date: payload.date,
              time: payload.time,
              endTime: payload.endTime,
              applicants: payload.examinees.length
            }
          : exam
      )
    );
  };

  const handleDeleteExam = async (examId: string) => {
    if (/^\d+$/.test(examId)) {
      await deleteExam(examId);
      await refreshExams();
    }
  };

  const handleChangeExamStatus = async (examId: string, code: ExamStatusCodeValue): Promise<ChangeExamStatusResponse> => {
    if (code === 'EXM_PRG') {
      const activeExam = mergeExamLists(exams, dashboardExams).find((exam) => exam.id !== examId && exam.status === 'in-progress');
      if (activeExam) {
        throw new Error(`이미 진행 중인 시험이 있습니다. (${activeExam.title})`);
      }
    }

    const response = await changeExamStatus(examId, code);
    const serverStatus = EXAM_STATUS_BY_DB_CODE[response.statusCode];
    const responseExamId = String(response.examId);
    setExams((current) => updateExamServerStatus(current, responseExamId, serverStatus));
    setDashboardExams((current) => updateExamServerStatus(current, responseExamId, serverStatus));
    await Promise.all([refreshExams(), refreshDashboardData()]);
    return response;
  };

  const handleLogout = async () => {
    try {
      await logout();
    } catch {
      // Clear local auth state even if the server-side logout request fails.
    } finally {
      clearStoredAuth();
      setCurrentUser(null);
      setExams([]);
      setDashboardExams([]);
      setDashboardCalendarItems([]);
      setDashboardToastMessage(null);
    }
  };

  return (
    <Routes>
      <Route path="/" element={<LandingRoute />} />
      <Route path="/visual-check-mock" element={<VisualCheckMockPage />} />
      <Route
        path="/login"
        element={
          <PublicOnlyRoute authLoading={authLoading} currentUser={currentUser}>
            <LoginRoute
              setCurrentUser={setCurrentUser}
              onLoginSuccess={async () => {
                await Promise.all([refreshExams(), refreshDashboardData()]);
              }}
            />
          </PublicOnlyRoute>
        }
      />
      <Route
        path="/signup"
        element={
          <PublicOnlyRoute authLoading={authLoading} currentUser={currentUser}>
            <SignUpRoute />
          </PublicOnlyRoute>
        }
      />
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <DashboardRoute
              currentUser={currentUser}
              exams={exams}
              dashboardExams={dashboardExams}
              dashboardCalendarItems={dashboardCalendarItems}
              onLogout={handleLogout}
              onProfileRefresh={refreshCurrentUser}
              onDeleteExam={handleDeleteExam}
              onRefreshDashboardCalendar={refreshDashboardCalendar}
              onRefreshDashboardDateExams={refreshDashboardDateExams}
              pendingToastMessage={dashboardToastMessage}
              onToastShown={() => {
                clearStoredExpiredReadyExamCleanupToast();
                setDashboardToastMessage(null);
              }}
            />
          </ProtectedRoute>
        }
      />
      <Route
        path="/history"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <DetectionHistoryRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={mergeExamLists(exams, dashboardExams)} dashboardExams={dashboardExams} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/new"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            {/* 새 시험 생성 페이지에서 onSubmit을 통해 handleCreateExam으로 연결된다. */}
            <CreateExamRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} onCreateExam={handleCreateExam} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/edit"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <EditExamRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} onUpdateExam={handleUpdateExam} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/active-management"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <ActiveExamManagementPageRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={mergeExamLists(exams, dashboardExams)} onChangeExamStatus={handleChangeExamStatus} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/active-management"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <ActiveExamManagementPageRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={mergeExamLists(exams, dashboardExams)} onChangeExamStatus={handleChangeExamStatus} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/monitoring"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <MonitoringRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/live-report"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <LiveReportRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/report/:candidateId"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <FinalCandidateReportRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={mergeExamLists(exams, dashboardExams)} />
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

function LandingRoute() {
  const navigate = useNavigate();

  return <LandingPage onLoginClick={() => navigate('/login')} />;
}

function LoginRoute({
  setCurrentUser,
  onLoginSuccess
}: {
  setCurrentUser: (user: CurrentUser | null) => void;
  onLoginSuccess: () => Promise<void>;
}) {
  const navigate = useNavigate();

  return (
    <LoginPage
      onBackToLanding={() => navigate('/')}
      onLogin={async (payload) => {
        const result = await login(payload);
        localStorage.setItem('accessToken', result.accessToken);
        localStorage.setItem('proctorId', String(result.proctorId));
        localStorage.setItem('proctorName', result.name);
        setCurrentUser(toCurrentUser(result));
        navigate('/dashboard');
        void onLoginSuccess().catch(() => {
          // Initial dashboard data refresh must not turn a successful login into a failed login.
        });
      }}
      onSignUp={() => navigate('/signup')}
    />
  );
}

function SignUpRoute() {
  const navigate = useNavigate();

  return (
    <SignUpPage
      onBack={() => navigate('/login')}
      onSubmit={async (payload) => {
        await signUp(payload);
        navigate('/login');
      }}
    />
  );
}

function DashboardRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams,
  dashboardExams,
  dashboardCalendarItems,
  onDeleteExam,
  onRefreshDashboardCalendar,
  onRefreshDashboardDateExams,
  pendingToastMessage,
  onToastShown
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
  dashboardExams: AppExam[];
  dashboardCalendarItems: ExamCalendarItemResponse[];
  onDeleteExam: (examId: string) => Promise<void>;
  onRefreshDashboardCalendar: (yearMonth: string) => Promise<void>;
  onRefreshDashboardDateExams: (date: string) => Promise<void>;
  pendingToastMessage: string | null;
  onToastShown: () => void;
}) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const selectedDate = searchParams.get('date') ?? getKoreaTodayKey();
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [centerNoticeMessage, setCenterNoticeMessage] = useState<string | null>(null);
  const mergedDashboardExams = useMemo(() => mergeExamLists(exams, dashboardExams), [dashboardExams, exams]);
  const activeExam = useMemo(() => findActiveExam(mergedDashboardExams), [mergedDashboardExams]);

  useEffect(() => {
    void onRefreshDashboardDateExams(selectedDate);
  }, [onRefreshDashboardDateExams, selectedDate]);

  useEffect(() => {
    void onRefreshDashboardCalendar(getYearMonthFromDateKey(selectedDate));
  }, [onRefreshDashboardCalendar, selectedDate]);

  const showToast = useCallback((message: string) => {
    setToastMessage(message);
    window.setTimeout(() => setToastMessage(null), 2600);
  }, []);

  const showCenterNotice = useCallback((message: string) => {
    setCenterNoticeMessage(message);
    window.setTimeout(() => setCenterNoticeMessage(null), 2600);
  }, []);

  useEffect(() => {
    if (!pendingToastMessage) return;

    showToast(pendingToastMessage);
    onToastShown();
  }, [onToastShown, pendingToastMessage, showToast]);

  return (
    <>
        <DashboardPage
        exams={dashboardExams}
        summaryExams={mergedDashboardExams}
        calendarItems={dashboardCalendarItems}
        userName={currentUser?.name}
        userEmail={currentUser?.email}
        userOrganization={currentUser?.organization}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
        selectedDate={selectedDate}
        onSelectDate={(selectedDate) => navigate(`/dashboard?date=${selectedDate}`)}
        onVisibleMonthChange={(yearMonth) => {
          void onRefreshDashboardCalendar(yearMonth);
        }}
        onOpenExam={(examId) => {
          const exam = dashboardExams.find((item) => item.id === examId) ?? exams.find((item) => item.id === examId);

          if (exam?.status === 'scheduled') {
            navigate(`/exams/${examId}/edit`);
            return;
          }

          if (exam?.status === 'finished') {
            navigate(`/history?examId=${examId}`);
            return;
          }

          navigate(`/exams/${examId}/active-management`);
        }}
        onOpenHistoryReport={(examId) => navigate(`/history?examId=${examId}`)}
        onDeleteExam={async (examId) => {
          await onDeleteExam(examId);
          await Promise.all([onRefreshDashboardDateExams(selectedDate), onRefreshDashboardCalendar(getYearMonthFromDateKey(selectedDate))]);
        }}
        onGoToCreateExam={() => navigate('/exams/new')}
        onOpenDashboard={() => navigate('/dashboard')}
        onOpenExamList={() => navigate('/history')}
        onOpenActiveExamManagement={() => {
          if (activeExam) {
            navigate(`/exams/${activeExam.id}/active-management`);
            return;
          }

          showCenterNotice('현재 진행 중인 시험이 없습니다.');
        }}
      />

      {toastMessage ? (
        <div className="fixed right-6 top-20 z-[90] rounded-2xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-700 shadow-[0_18px_40px_rgba(15,23,42,0.14)]">
          {toastMessage}
        </div>
      ) : null}
      {centerNoticeMessage ? <CenterNoticeToast message={centerNoticeMessage} /> : null}
    </>
  );
}

function CreateExamRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  onCreateExam
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  onCreateExam: (payload: CreateExamPayload) => Promise<CreateExamSubmitResult>;
}) {
  const navigate = useNavigate();

  return (
    <CreateExamPage
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onBack={() => navigate('/dashboard')}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      // 페이지 내부 submitExam()에서 호출하는 실제 시험 생성 핸들러
      onSubmit={onCreateExam}
    />
  );
}

function EditExamRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams,
  onUpdateExam
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
  onUpdateExam: (examId: string, payload: CreateExamPayload) => Promise<void>;
}) {
  const navigate = useNavigate();
  const { examId } = useParams();
  const selectedExam = useSelectedExam(exams);
  const [detailedExam, setDetailedExam] = useState<AppExam | null>(null);
  const [initialDetail, setInitialDetail] = useState<CreateExamInitialDetail | null>(null);
  const [initialCandidates, setInitialCandidates] = useState<CreateExamInitialCandidate[] | null>(null);
  const [editDataLoading, setEditDataLoading] = useState(false);
  const [editDataLoadFailed, setEditDataLoadFailed] = useState(false);

  useEffect(() => {
    const targetExamId = selectedExam?.id ?? examId;

    if (!targetExamId) {
      return;
    }

    if (!/^\d+$/.test(targetExamId)) {
      setDetailedExam(null);
      setInitialDetail(null);
      setInitialCandidates(null);
      setEditDataLoading(false);
      setEditDataLoadFailed(false);
      return;
    }

    let isMounted = true;

    setDetailedExam(null);
    setInitialDetail(null);
    setInitialCandidates(null);
    setEditDataLoading(true);
    setEditDataLoadFailed(false);

    const loadEditData = async () => {
      const detail = await getExamDetail(targetExamId);
      const loadedCandidates: CreateExamInitialCandidate[] = [];
      let page = 0;
      let isLast = false;

      do {
        const response = await getExamExaminees(targetExamId, { page, size: 100 });
        loadedCandidates.push(...response.examinees.map((candidate) => ({ examineeId: candidate.examineeId, name: candidate.name, email: candidate.email })));
        isLast = response.isLast;
        page += 1;
      } while (!isLast && page < 10);

      if (isMounted) {
        setDetailedExam({
          ...mapExamDetailToAppExam(detail),
          applicants: loadedCandidates.length
        });
        setInitialDetail({
          description: detail.description,
          admissionStartAt: detail.admissionStartAt,
          maxExaminees: detail.maxExaminees
        });
        setInitialCandidates(loadedCandidates);
      }
    };

    void loadEditData()
      .catch(() => {
        if (isMounted) {
          setEditDataLoadFailed(true);
          setInitialCandidates([]);
        }
      })
      .finally(() => {
        if (isMounted) {
          setEditDataLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [examId, selectedExam]);

  if (!selectedExam && !detailedExam) {
    if (examId && /^\d+$/.test(examId) && editDataLoading && !editDataLoadFailed) {
      return <AuthLoadingScreen />;
    }

    return <Navigate to="/dashboard" replace />;
  }

  const formExam = detailedExam ?? selectedExam;

  if (!formExam) {
    return <Navigate to="/dashboard" replace />;
  }

  if (/^\d+$/.test(formExam.id) && editDataLoading && !editDataLoadFailed) {
    return <AuthLoadingScreen />;
  }

  return (
    <CreateExamPage
      key={formExam.id}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      initialExam={formExam}
      initialDetail={initialDetail}
      initialCandidates={initialCandidates ?? undefined}
      onBack={() => navigate(`/dashboard?date=${formExam.date}`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onReissueCandidatePin={reissueExamExamineePin}
      onSubmit={async (payload) => {
        await onUpdateExam(formExam.id, payload);
        navigate(`/dashboard?date=${payload.date}`);
      }}
    />
  );
}

function ActiveExamManagementPageRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams,
  onChangeExamStatus
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
  onChangeExamStatus: (examId: string, code: ExamStatusCodeValue) => Promise<ChangeExamStatusResponse>;
}) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);
  const activeExam = useMemo(() => findActiveExam(exams), [exams]);
  const exam = selectedExam ?? activeExam;

  if (selectedExam?.status === 'finished') {
    return <Navigate to={`/history?examId=${selectedExam.id}`} replace />;
  }

  return (
    <ActiveExamManagementRoute
      exam={exam}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onBack={() => navigate(exam?.date ? `/dashboard?date=${exam.date}` : '/dashboard')}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onChangeExamStatus={onChangeExamStatus}
      onOpenCandidateReport={(candidateId) => {
        if (exam) {
          navigate(candidateId ? `/exams/${exam.id}/live-report?candidateId=${candidateId}` : `/exams/${exam.id}/live-report`);
        }
      }}
    />
  );
}

function MonitoringRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
}) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);

  if (!selectedExam) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <MonitoringPage
      exam={selectedExam}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onBack={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onDetail={() => navigate(`/exams/${selectedExam.id}/live-report`)}
    />
  );
}

function LiveReportRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
}) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const selectedExam = useSelectedExam(exams);
  const exam = selectedExam;

  if (!exam) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <LiveCandidateReportRoute
      exam={exam}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      candidateId={searchParams.get('candidateId') ?? undefined}
      onBack={() => navigate(`/exams/${exam.id}/active-management`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
    />
  );
}

function DetectionHistoryRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams,
  dashboardExams
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
  dashboardExams: AppExam[];
}) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const initialExamId = searchParams.get('examId');
  const [centerNoticeMessage, setCenterNoticeMessage] = useState<string | null>(null);
  const activeExam = useMemo(() => findActiveExam(dashboardExams, exams), [dashboardExams, exams]);

  const showCenterNotice = (message: string) => {
    setCenterNoticeMessage(message);
    window.setTimeout(() => setCenterNoticeMessage(null), 2600);
  };

  return (
    <>
      <DetectionHistoryPage
        exams={exams}
        userName={currentUser?.name}
        userEmail={currentUser?.email}
        userOrganization={currentUser?.organization}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
        onBackHome={() => navigate('/dashboard')}
        onOpenDashboard={() => navigate('/dashboard')}
        onOpenExamList={() => navigate('/history')}
        initialExamId={initialExamId}
        onOpenCandidateReport={(examId, candidateId) => navigate(`/exams/${examId}/report/${candidateId}`)}
        onOpenActiveExamManagement={() => {
          if (activeExam) {
            navigate(`/exams/${activeExam.id}/active-management`);
            return;
          }

          showCenterNotice('현재 진행 중인 시험이 없습니다.');
        }}
      />

      {centerNoticeMessage ? <CenterNoticeToast message={centerNoticeMessage} /> : null}
    </>
  );
}

function FinalCandidateReportRoute({
  currentUser,
  onLogout,
  onProfileRefresh,
  exams
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
}) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);
  const { examId, candidateId } = useParams();

  if (!selectedExam || !examId || !candidateId) {
    return <Navigate to="/history" replace />;
  }

  return (
    <LiveCandidateReportRoute
      exam={selectedExam}
      candidateId={candidateId}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onBack={() => navigate(`/history?examId=${examId}`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      realtime={false}
      showStatusBadges={false}
      parentCrumbs={[
        { label: '종료시험관리', onClick: () => navigate('/history') },
        { label: '시험 상세', onClick: () => navigate(`/history?examId=${examId}`) }
      ]}
      currentLabel="개별 감독 리포트"
    />
  );
}

function useSelectedExam(exams: AppExam[]) {
  const { examId } = useParams();

  return useMemo(() => exams.find((exam) => exam.id === examId) ?? null, [examId, exams]);
}
