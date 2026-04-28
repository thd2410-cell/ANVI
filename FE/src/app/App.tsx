import { useMemo, useState } from 'react';
import { Navigate, Route, Routes, useNavigate, useParams, useSearchParams } from 'react-router-dom';

import { LandingPage } from '@components/landing/LandingPage';
import { ActiveExamManagementRoute } from '@/pages/active-exam-management/ActiveExamManagementRoute';
import { CreateExamPage, type CreateExamPayload } from '@/pages/create-exam/CreateExamPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { LiveCandidateReportRoute } from '@/pages/live-candidate-report/LiveCandidateReportRoute';
import { LoginPage } from '@/pages/login/LoginPage';
import { ManagedExamsPage } from '@/pages/managed-exams/ManagedExamsPage';
import { MonitoringPage } from '@/pages/monitoring/MonitoringPage';
import { initialExams, initialReports } from '@shared/mocks/adminFlow';
import type { AppExam, ExamReport } from '@shared/types/admin-mock';

export function App() {
  const [exams, setExams] = useState<AppExam[]>(initialExams);
  const [reports, setReports] = useState<Record<string, ExamReport>>(initialReports);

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
      <Route path="/dashboard" element={<DashboardRoute exams={exams} />} />
      <Route path="/exams/new" element={<CreateExamRoute onCreateExam={handleCreateExam} />} />
      <Route path="/exams/:examId/edit" element={<EditExamRoute exams={exams} onUpdateExam={handleUpdateExam} />} />
      <Route path="/exams" element={<ManagedExamsRoute exams={exams} />} />
      <Route path="/exams/active-management" element={<ActiveExamManagementPageRoute exams={exams} />} />
      <Route path="/exams/:examId/active-management" element={<ActiveExamManagementPageRoute exams={exams} />} />
      <Route path="/exams/:examId/monitoring" element={<MonitoringRoute exams={exams} />} />
      <Route path="/exams/:examId/live-report" element={<LiveReportRoute exams={exams} />} />
      <Route path="/exams/:examId/report" element={<HistoryReportRoute exams={exams} />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

function LandingRoute() {
  const navigate = useNavigate();

  return <LandingPage onLoginClick={() => navigate('/login')} />;
}

function LoginRoute() {
  const navigate = useNavigate();

  return <LoginPage onBackToLanding={() => navigate('/')} onLoginSuccess={() => navigate('/dashboard')} />;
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

        navigate(`/exams/${examId}/monitoring`);
      }}
      onOpenHistoryReport={(examId) => navigate(`/exams/${examId}/report`)}
      onGoToCreateExam={() => navigate('/exams/new')}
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
    />
  );
}

function ManagedExamsRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();

  return <ManagedExamsPage exams={exams} onBack={() => navigate('/dashboard')} onOpenHistoryReport={(examId) => navigate(`/exams/${examId}/report`)} />;
}

function HistoryReportRoute({ exams }: { exams: AppExam[] }) {
  const navigate = useNavigate();
  const selectedExam = useSelectedExam(exams);

  if (!selectedExam) {
    return <Navigate to="/exams" replace />;
  }

  return (
    <ActiveExamManagementRoute
      exam={selectedExam}
      onBack={() => navigate(`/dashboard?date=${selectedExam.date}`)}
      onOpenCandidateReport={(candidateId) => navigate(candidateId ? `/exams/${selectedExam.id}/live-report?candidateId=${candidateId}` : `/exams/${selectedExam.id}/live-report`)}
    />
  );
}

function useSelectedExam(exams: AppExam[]) {
  const { examId } = useParams();

  return useMemo(() => exams.find((exam) => exam.id === examId) ?? null, [examId, exams]);
}
