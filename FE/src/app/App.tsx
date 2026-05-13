import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Navigate, Route, Routes, useNavigate, useParams, useSearchParams } from 'react-router-dom';

import { LandingPage } from '@components/landing/LandingPage';
import { ActiveExamManagementRoute } from '@/pages/active-exam-management/ActiveExamManagementRoute';
import { CreateExamPage, type CreateExamInitialCandidate, type CreateExamInitialDetail, type CreateExamPayload, type CreateExamSubmitResult } from '@/pages/create-exam/CreateExamPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { CandidateFinalReportPage } from '@/pages/final-report/CandidateFinalReportPage';
import { DetectionHistoryPage } from '@/pages/history/DetectionHistoryPage';
import { LiveCandidateReportRoute } from '@/pages/live-candidate-report/LiveCandidateReportRoute';
import { LoginPage } from '@/pages/login/LoginPage';
import { ManagedExamsPage } from '@/pages/managed-exams/ManagedExamsPage';
import { MonitoringPage } from '@/pages/monitoring/MonitoringPage';
import { ReportPage } from '@/pages/report/ReportPage';
import { SignUpPage } from '@/pages/signup/SignUpPage';
import { changeExamStatus, createExam, deleteExam, deleteExamExaminee, getExamCalendar, getExamCursorList, getExamDetail, getExamExaminees, getExamsByDate, getMe, login, logout, registerExamExaminee, reissueExamExamineePin, signUp, updateExam, updateExamExaminee, type ExamCalendarItemResponse, type ExamDetailResponse, type ExamInfoResponse, type ExamStatusCodeValue, type ExamStatusValue, type ProctorMeResponse } from '@shared/api';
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

function mapExamStatus(status: ExamInfoResponse['currentStatus'], scheduledStart: string, scheduledEnd: string): AppExam['status'] {
  const now = Date.now();
  const startTime = new Date(scheduledStart).getTime();
  const endTime = new Date(scheduledEnd).getTime();

  if (endTime < now && status !== 'CANCELLED') {
    return 'finished';
  }

  if (status === 'IN_PROGRESS') {
    return 'in-progress';
  }

  if (status === 'SCHEDULED') {
    if (startTime <= now && now <= endTime) {
      return 'in-progress';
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

function normalizeExamStatusByTime(exam: AppExam): AppExam['status'] {
  const now = Date.now();
  const startTime = toExamDateTime(exam.date, exam.time);
  const endTime = toExamDateTime(exam.date, exam.endTime);

  if (!Number.isFinite(startTime) || !Number.isFinite(endTime)) return exam.status;
  if (now >= endTime) return 'finished';
  if (exam.status === 'finished') return 'finished';
  if (now >= startTime) return 'in-progress';
  return 'scheduled';
}

function normalizeExamByTime(exam: AppExam): AppExam {
  const nextStatus = normalizeExamStatusByTime(exam);
  return nextStatus === exam.status ? exam : { ...exam, status: nextStatus };
}

function normalizeExamsByTime(exams: AppExam[]) {
  return exams.map(normalizeExamByTime);
}

const EXAM_STATUS_BY_DB_CODE: Record<ExamStatusCodeValue, ExamStatusValue> = {
  EXM_SCH: 'SCHEDULED',
  EXM_PRG: 'IN_PROGRESS',
  EXM_CMP: 'COMPLETED',
  EXM_CAN: 'CANCELLED'
};

function getBaseUiStatus(serverStatus: ExamStatusValue): AppExam['status'] {
  if (serverStatus === 'IN_PROGRESS') return 'in-progress';
  if (serverStatus === 'SCHEDULED') return 'scheduled';
  return 'finished';
}

function withServerStatus(exam: AppExam, serverStatus: ExamStatusValue): AppExam {
  return normalizeExamByTime({ ...exam, serverStatus, status: getBaseUiStatus(serverStatus) });
}

function updateExamServerStatus(exams: AppExam[], examId: string, serverStatus: ExamStatusValue) {
  return exams.map((exam) => (exam.id === examId ? withServerStatus(exam, serverStatus) : exam));
}

function getDueExamStatusSteps(exam: AppExam, now = Date.now()): ExamStatusCodeValue[] {
  if (!/^\d+$/.test(exam.id) || !exam.serverStatus || exam.serverStatus === 'COMPLETED' || exam.serverStatus === 'CANCELLED') return [];

  const startTime = toExamDateTime(exam.date, exam.time);
  const endTime = toExamDateTime(exam.date, exam.endTime);
  if (!Number.isFinite(startTime) || !Number.isFinite(endTime)) return [];

  if (now >= endTime) {
    if (exam.serverStatus === 'SCHEDULED') return ['EXM_PRG', 'EXM_CMP'];
    if (exam.serverStatus === 'IN_PROGRESS') return ['EXM_CMP'];
  }

  if (now >= startTime && exam.serverStatus === 'SCHEDULED') return ['EXM_PRG'];
  return [];
}

function mapExamInfoToAppExam(exam: ExamInfoResponse): AppExam {
  const [date, startTimeWithSeconds] = exam.scheduledStart.split('T');
  const [, endTimeWithSeconds] = exam.scheduledEnd.split('T');
  return {
    id: String(exam.examId),
    title: exam.title,
    date,
    time: startTimeWithSeconds.slice(0, 5),
    endTime: endTimeWithSeconds.slice(0, 5),
    status: mapExamStatus(exam.currentStatus, exam.scheduledStart, exam.scheduledEnd),
    serverStatus: exam.currentStatus,
    applicants: exam.examineeCount,
    alerts: 0
  };
}

function mapExamDetailToAppExam(exam: ExamDetailResponse): AppExam {
  const [date, startTimeWithSeconds] = exam.scheduledStart.split('T');
  const [, endTimeWithSeconds] = exam.scheduledEnd.split('T');
  return {
    id: String(exam.examId),
    title: exam.title,
    date,
    time: startTimeWithSeconds.slice(0, 5),
    endTime: endTimeWithSeconds.slice(0, 5),
    status: mapExamStatus(exam.currentStatus, exam.scheduledStart, exam.scheduledEnd),
    serverStatus: exam.currentStatus,
    applicants: 0,
    alerts: 0
  };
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
  const [exams, setExams] = useState<AppExam[]>([]);
  const [dashboardExams, setDashboardExams] = useState<AppExam[]>([]);
  const [dashboardCalendarItems, setDashboardCalendarItems] = useState<ExamCalendarItemResponse[]>([]);
  const [currentUser, setCurrentUser] = useState<CurrentUser | null>(null);
  const [authLoading, setAuthLoading] = useState(true);
  const statusSyncInFlightRef = useRef(new Set<string>());
  const statusSyncRetryAtRef = useRef(new Map<string, number>());

  const refreshCurrentUser = async () => {
    const user = await getMe();
    const nextUser = toCurrentUser(user);

    setCurrentUser(nextUser);
    syncStoredUser(nextUser);

    return user;
  };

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

    setExams(normalizeExamsByTime(loadedExams));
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

    setDashboardExams(normalizeExamsByTime(loadedExams));
  }, []);

  const refreshDashboardData = useCallback(async (date = getKoreaTodayKey()) => {
    await Promise.all([refreshDashboardCalendar(getYearMonthFromDateKey(date)), refreshDashboardDateExams(date)]);
  }, [refreshDashboardCalendar, refreshDashboardDateExams]);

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
  }, []);

  useEffect(() => {
    if (!currentUser) return;

    const intervalId = window.setInterval(() => {
      setExams((current) => normalizeExamsByTime(current));
      setDashboardExams((current) => normalizeExamsByTime(current));
    }, 10_000);

    return () => window.clearInterval(intervalId);
  }, [currentUser]);

  useEffect(() => {
    if (!currentUser) return;
    void syncDueExamStatuses([...exams, ...dashboardExams]);
  }, [currentUser, dashboardExams, exams, syncDueExamStatuses]);

  const handleCreateExam = async (payload: CreateExamPayload): Promise<CreateExamSubmitResult> => {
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
    await refreshExams();
    await refreshDashboardData(payload.date);

    return { createdExam };
  };

  const handleUpdateExam = async (examId: string, payload: CreateExamPayload) => {
    if (/^\d+$/.test(examId)) {
      await updateExam(examId, {
        title: payload.title,
        description: payload.description,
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

  const handleLogout = async () => {
    try {
      await logout();
    } catch {
      // Clear local auth state even if the server-side logout request fails.
    } finally {
      clearStoredAuth();
      setCurrentUser(null);
    }
  };

  return (
    <Routes>
      <Route path="/" element={<LandingRoute />} />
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
            />
          </ProtectedRoute>
        }
      />
      <Route
        path="/history"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <DetectionHistoryRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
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
        path="/exams"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <ManagedExamsRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/active-management"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <ActiveExamManagementPageRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/active-management"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <ActiveExamManagementPageRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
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
        path="/exams/:examId/report"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <HistoryReportRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/exams/:examId/report/:candidateId"
        element={
          <ProtectedRoute authLoading={authLoading} currentUser={currentUser}>
            <FinalCandidateReportRoute currentUser={currentUser} onLogout={handleLogout} onProfileRefresh={refreshCurrentUser} exams={exams} />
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
        await onLoginSuccess();
        navigate('/dashboard');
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
  onRefreshDashboardDateExams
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
}) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const selectedDate = searchParams.get('date') ?? getKoreaTodayKey();
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const activeExam = useMemo(() => exams.find((exam) => exam.status === 'in-progress') ?? null, [exams]);

  useEffect(() => {
    void onRefreshDashboardDateExams(selectedDate);
  }, [onRefreshDashboardDateExams, selectedDate]);

  useEffect(() => {
    void onRefreshDashboardCalendar(getYearMonthFromDateKey(selectedDate));
  }, [onRefreshDashboardCalendar, selectedDate]);

  const showToast = (message: string) => {
    setToastMessage(message);
    window.setTimeout(() => setToastMessage(null), 2600);
  };

  return (
    <>
      <DashboardPage
        exams={dashboardExams}
        summaryExams={exams}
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
            navigate(`/exams/${examId}/report`);
            return;
          }

          navigate(`/exams/${examId}/active-management`);
        }}
        onOpenHistoryReport={(examId) => navigate(`/exams/${examId}/report`)}
        onDeleteExam={async (examId) => {
          await onDeleteExam(examId);
          await Promise.all([onRefreshDashboardDateExams(selectedDate), onRefreshDashboardCalendar(getYearMonthFromDateKey(selectedDate))]);
        }}
        onGoToCreateExam={() => navigate('/exams/new')}
        onOpenDashboard={() => navigate('/dashboard')}
        onOpenExamList={() => navigate('/history')}
        onOpenManagedExams={() => navigate('/exams')}
        onOpenActiveExamManagement={() => {
          if (activeExam) {
            navigate(`/exams/${activeExam.id}/active-management`);
            return;
          }

          showToast('현재 진행중인 시험이 없습니다.');
        }}
      />

      {toastMessage ? (
        <div className="fixed right-6 top-20 z-[90] rounded-2xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-700 shadow-[0_18px_40px_rgba(15,23,42,0.14)]">
          {toastMessage}
        </div>
      ) : null}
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
  exams
}: {
  currentUser: CurrentUser | null;
  onLogout: () => Promise<void>;
  onProfileRefresh: () => Promise<ProctorMeResponse>;
  exams: AppExam[];
}) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);
  const activeExam = useMemo(() => exams.find((exam) => exam.status === 'in-progress') ?? null, [exams]);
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

function ManagedExamsRoute({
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

  return (
    <ManagedExamsPage
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      exams={exams}
      onBack={() => navigate('/dashboard')}
      onOpenHistoryReport={(examId) => navigate(`/exams/${examId}/report`)}
    />
  );
}

function DetectionHistoryRoute({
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
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const activeExam = useMemo(() => exams.find((exam) => exam.status === 'in-progress') ?? null, [exams]);

  const showToast = (message: string) => {
    setToastMessage(message);
    window.setTimeout(() => setToastMessage(null), 2600);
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
        onOpenActiveExamManagement={() => {
          if (activeExam) {
            navigate(`/exams/${activeExam.id}/active-management`);
            return;
          }

          navigate('/exams/active-management');
        }}
      />

      {toastMessage ? (
        <div className="fixed right-6 top-20 z-[90] rounded-2xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-700 shadow-[0_18px_40px_rgba(15,23,42,0.14)]">
          {toastMessage}
        </div>
      ) : null}
    </>
  );
}

function HistoryReportRoute({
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
    return <Navigate to="/exams" replace />;
  }

  return (
    <ReportPage
      exam={selectedExam}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onBack={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onOpenCandidateReport={(candidateId) => navigate(`/exams/${selectedExam.id}/report/${candidateId}`)}
    />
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
    return <Navigate to="/exams" replace />;
  }

  return (
    <CandidateFinalReportPage
      exam={selectedExam}
      candidateId={candidateId}
      userName={currentUser?.name}
      userEmail={currentUser?.email}
      userOrganization={currentUser?.organization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onBackToHistory={() => navigate(`/exams/${examId}/report`)}
      onOpenDashboard={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onOpenExamList={() => navigate('/history')}
    />
  );
}

function useSelectedExam(exams: AppExam[]) {
  const { examId } = useParams();

  return useMemo(() => exams.find((exam) => exam.id === examId) ?? null, [examId, exams]);
}
