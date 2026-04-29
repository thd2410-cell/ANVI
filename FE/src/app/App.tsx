import { useMemo, useState } from 'react';
import { Navigate, Route, Routes, useNavigate, useParams, useSearchParams } from 'react-router-dom';

import { LandingPage } from '@components/landing/LandingPage';
import { ActiveExamManagementRoute } from '@/pages/active-exam-management/ActiveExamManagementRoute';
import { CreateExamPage, type CreateExamPayload } from '@/pages/create-exam/CreateExamPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { CandidateFinalReportPage, type CandidateFinalReport } from '@/pages/final-report/CandidateFinalReportPage';
import { DetectionHistoryPage } from '@/pages/history/DetectionHistoryPage';
import { LiveCandidateReportRoute } from '@/pages/live-candidate-report/LiveCandidateReportRoute';
import { LoginPage } from '@/pages/login/LoginPage';
import { ManagedExamsPage } from '@/pages/managed-exams/ManagedExamsPage';
import { MonitoringPage } from '@/pages/monitoring/MonitoringPage';
import { ReportPage } from '@/pages/report/ReportPage';
import { SignUpPage } from '@/pages/signup/SignUpPage';
import { login, signUp } from '@shared/api';
import { initialExams, initialReports } from '@shared/mocks/adminFlow';
import type { AppExam, ExamReport } from '@shared/types/admin-mock';

export function App() {
  const [exams, setExams] = useState<AppExam[]>(initialExams);
  const [, setReports] = useState<Record<string, ExamReport>>(initialReports);

  const handleCreateExam = (payload: CreateExamPayload) => {
    const newExam: AppExam = {
      id: `exam-${Date.now()}`,
      title: payload.title,
      date: payload.date,
      time: payload.time,
      status: 'scheduled',
      applicants: payload.applicants,
      alerts: 0
    };

    setExams((current) => [newExam, ...current]);
    setReports((current) => ({
      ...current,
      [newExam.id]: {
        summary: 'New exam session has been created.',
        events: [{ time: payload.time, label: 'Exam created', detail: 'The administrator created a new exam session.' }]
      }
    }));
  };

  const handleUpdateExam = (examId: string, payload: CreateExamPayload) => {
    setExams((current) =>
      current.map((exam) =>
        exam.id === examId
          ? {
              ...exam,
              title: payload.title,
              date: payload.date,
              time: payload.time,
              applicants: payload.applicants
            }
          : exam
      )
    );
  };

  return (
    <Routes>
      <Route path="/" element={<LandingRoute />} />
      <Route path="/login" element={<LoginRoute />} />
      <Route path="/signup" element={<SignUpRoute />} />
      <Route path="/dashboard" element={<DashboardRoute exams={exams} />} />
      <Route path="/history" element={<DetectionHistoryRoute />} />
      <Route path="/exams/new" element={<CreateExamRoute onCreateExam={handleCreateExam} />} />
      <Route path="/exams/:examId/edit" element={<EditExamRoute exams={exams} onUpdateExam={handleUpdateExam} />} />
      <Route path="/exams" element={<ManagedExamsRoute exams={exams} />} />
      <Route path="/exams/active-management" element={<ActiveExamManagementPageRoute exams={exams} />} />
      <Route path="/exams/:examId/active-management" element={<ActiveExamManagementPageRoute exams={exams} />} />
      <Route path="/exams/:examId/monitoring" element={<MonitoringRoute exams={exams} />} />
      <Route path="/exams/:examId/live-report" element={<LiveReportRoute exams={exams} />} />
      <Route path="/exams/:examId/report" element={<HistoryReportRoute exams={exams} />} />
      <Route path="/exams/:examId/report/:candidateId" element={<FinalCandidateReportRoute exams={exams} />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

const finalCandidateReports: Record<string, Record<string, CandidateFinalReport>> = {
  'exam-3': {
    'candidate-lee': {
      examId: 'exam-3',
      examLabel: '프론트엔드 화면 구현 평가',
      examWindow: '2026.04.24 15:30 ~ 17:00',
      candidateId: 'candidate-lee',
      candidateName: '이OO',
      candidateBadge: '이',
      finalVerdict: '부정행위 의심',
      summaryStats: [
        { label: '부정 확정', value: '2건', tone: 'danger' },
        { label: '의심 행위', value: '3건', tone: 'warning' }
      ],
      infoRows: [
        { label: '응시자', value: '이OO' },
        { label: '시험명', value: '프론트엔드 화면 구현 평가' },
        { label: '시험 일시', value: '2026.04.24' },
        { label: '시험 시간', value: '15:30 ~ 17:00' },
        { label: '응시 시간', value: '13:52' },
        { label: '감독 시간', value: '1시간 48분' },
        { label: '연결 끊김', value: '0회' },
        { label: '총 감지', value: '5건' }
      ],
      scenarioDistribution: [
        { label: '휴대폰 사용', count: 1, widthPercent: 45 },
        { label: '시선 이탈', count: 2, widthPercent: 72 },
        { label: '다른 사람 등장', count: 1, widthPercent: 45 },
        { label: '응시자 이탈', count: 1, widthPercent: 45 }
      ],
      events: [
        { id: 'final-1', time: '14:25:03', scenario: '휴대폰 사용', verdict: '부정 행위 확정', confidence: '92%', resolution: 'confirmed' },
        { id: 'final-2', time: '14:22:17', scenario: '시선 이탈', verdict: '의심 행위', confidence: '71%', resolution: 'pending' },
        { id: 'final-3', time: '14:18:42', scenario: '시선 이탈', verdict: '의심 행위', confidence: '63%', resolution: 'false-positive' },
        { id: 'final-4', time: '14:10:55', scenario: '다른 사람 등장', verdict: '부정 행위 확정', confidence: '88%', resolution: 'confirmed' },
        { id: 'final-5', time: '14:05:31', scenario: '응시자 이탈', verdict: '의심 행위', confidence: '67%', resolution: 'pending' }
      ]
    }
  }
};

function LandingRoute() {
  const navigate = useNavigate();

  return <LandingPage onLoginClick={() => navigate('/login')} />;
}

function LoginRoute() {
  const navigate = useNavigate();

  return (
    <LoginPage
      onBackToLanding={() => navigate('/')}
      onLogin={async (payload) => {
        const result = await login(payload);
        localStorage.setItem('accessToken', result.accessToken);
        localStorage.setItem('proctorId', String(result.proctorId));
        localStorage.setItem('proctorName', result.name);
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

function DashboardRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const activeExam = useMemo(() => exams.find((exam) => exam.status === 'in-progress') ?? null, [exams]);

  return (
    <DashboardPage
      exams={exams}
      selectedDate={searchParams.get('date') ?? undefined}
      onSelectDate={(selectedDate) => navigate(`/dashboard?date=${selectedDate}`)}
      onOpenExam={(examId) => {
        const exam = exams.find((item) => item.id === examId);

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
      onGoToCreateExam={() => navigate('/exams/new')}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onOpenManagedExams={() => navigate('/exams')}
      onOpenActiveExamManagement={() => navigate(activeExam ? `/exams/${activeExam.id}/active-management` : '/exams/active-management')}
    />
  );
}

function CreateExamRoute({ onCreateExam }: { onCreateExam: (payload: CreateExamPayload) => void }) {
  const navigate = useNavigate();

  return (
    <CreateExamPage
      onBack={() => navigate('/dashboard')}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onSubmit={(payload) => {
        onCreateExam(payload);
        navigate(`/dashboard?date=${payload.date}`);
      }}
    />
  );
}

function EditExamRoute({ exams, onUpdateExam }: { exams: AppExam[]; onUpdateExam: (examId: string, payload: CreateExamPayload) => void }) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);

  if (!selectedExam) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <CreateExamPage
      initialExam={selectedExam}
      onBack={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onSubmit={(payload) => {
        onUpdateExam(selectedExam.id, payload);
        navigate(`/dashboard?date=${payload.date}`);
      }}
    />
  );
}

function ActiveExamManagementPageRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);
  const activeExam = useMemo(() => exams.find((exam) => exam.status === 'in-progress') ?? null, [exams]);
  const exam = selectedExam ?? activeExam;

  return (
    <ActiveExamManagementRoute
      exam={exam}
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

function MonitoringRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);

  if (!selectedExam) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <MonitoringPage
      exam={selectedExam}
      onBack={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onDetail={() => navigate(`/exams/${selectedExam.id}/live-report`)}
    />
  );
}

function LiveReportRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const selectedExam = useSelectedExam(exams);

  if (!selectedExam) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <LiveCandidateReportRoute
      exam={selectedExam}
      candidateId={searchParams.get('candidateId') ?? undefined}
      onBack={() => navigate(`/exams/${selectedExam.id}/active-management`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
    />
  );
}

function ManagedExamsRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();

  return <ManagedExamsPage exams={exams} onBack={() => navigate('/dashboard')} onOpenHistoryReport={(examId) => navigate(`/exams/${examId}/report`)} />;
}

function DetectionHistoryRoute() {
  const navigate = useNavigate();

  return (
    <DetectionHistoryPage
      onBackHome={() => navigate('/dashboard')}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onOpenDetail={() => undefined}
      onDownloadExcel={() => undefined}
    />
  );
}

function HistoryReportRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);

  if (!selectedExam) {
    return <Navigate to="/exams" replace />;
  }

  return (
    <ReportPage
      exam={selectedExam}
      onBack={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onOpenDashboard={() => navigate('/dashboard')}
      onOpenExamList={() => navigate('/history')}
      onOpenCandidateReport={(candidateId) => navigate(`/exams/${selectedExam.id}/report/${candidateId}`)}
    />
  );
}

function FinalCandidateReportRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);
  const { examId, candidateId } = useParams();

  if (!selectedExam || !examId || !candidateId) {
    return <Navigate to="/exams" replace />;
  }

  return (
    <CandidateFinalReportPage
      report={finalCandidateReports[examId]?.[candidateId] ?? null}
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
