import { useMemo, useState } from 'react';

import { LandingPage } from '@components/landing/LandingPage';
import { ActiveExamManagementRoute } from '@/pages/active-exam-management/ActiveExamManagementRoute';
import { CreateExamPage, type CreateExamPayload } from '@/pages/create-exam/CreateExamPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { LiveCandidateReportRoute } from '@/pages/live-candidate-report/LiveCandidateReportRoute';
import { LoginPage } from '@/pages/login/LoginPage';
import { ManagedExamsPage } from '@/pages/managed-exams/ManagedExamsPage';
import { MonitoringPage } from '@/pages/monitoring/MonitoringPage';
import { initialExams, initialReports } from '@shared/mocks/adminFlow';
import { useAdminRouter } from '@shared/router/useAdminRouter';
import type { AppExam, ExamReport } from '@shared/types/admin-mock';

export function App() {
  const { route, navigate } = useAdminRouter();
  const [exams, setExams] = useState<AppExam[]>(initialExams);
  const [reports, setReports] = useState<Record<string, ExamReport>>(initialReports);

  const activeExam = useMemo(() => exams.find((exam) => exam.status === 'in-progress') ?? null, [exams]);

  const selectedExam = useMemo(() => {
    if (!('examId' in route) || !route.examId) {
      return null;
    }

    return exams.find((exam) => exam.id === route.examId) ?? null;
  }, [route, exams]);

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
    navigate({ name: 'dashboard', selectedDate: payload.date });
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
    navigate({ name: 'dashboard', selectedDate: payload.date });
  };

  if (route.name === 'landing') {
    return <LandingPage onLoginClick={() => navigate({ name: 'login' })} />;
  }

  if (route.name === 'login') {
    return <LoginPage onBackToLanding={() => navigate({ name: 'landing' })} onLoginSuccess={() => navigate({ name: 'dashboard' })} />;
  }

  if (route.name === 'dashboard') {
    return (
      <DashboardPage
        exams={exams}
        selectedDate={route.selectedDate}
        onSelectDate={(selectedDate) => navigate({ name: 'dashboard', selectedDate })}
        onOpenExam={(examId) => {
          const exam = exams.find((item) => item.id === examId);

          if (exam?.status === 'scheduled') {
            navigate({ name: 'edit-exam', examId });
            return;
          }

          navigate({ name: 'monitoring', examId });
        }}
        onOpenHistoryReport={(examId) => navigate({ name: 'history-report', examId })}
        onGoToCreateExam={() => navigate({ name: 'create-exam' })}
        onOpenManagedExams={() => navigate({ name: 'managed-exams' })}
        onOpenActiveExamManagement={() => navigate({ name: 'active-exam-management', examId: activeExam?.id })}
      />
    );
  }

  if (route.name === 'create-exam') {
    return <CreateExamPage onBack={() => navigate({ name: 'dashboard' })} onSubmit={handleCreateExam} />;
  }

  if (route.name === 'edit-exam' && selectedExam) {
    return (
      <CreateExamPage
        initialExam={selectedExam}
        onBack={() => navigate({ name: 'dashboard', selectedDate: selectedExam.date })}
        onSubmit={(payload) => handleUpdateExam(selectedExam.id, payload)}
      />
    );
  }

  if (route.name === 'active-exam-management') {
    const exam = selectedExam ?? activeExam;
    return (
      <ActiveExamManagementRoute
        exam={exam}
        onBack={() => navigate({ name: 'dashboard', selectedDate: exam?.date })}
        onOpenCandidateReport={(candidateId) => {
          if (exam) {
            navigate({ name: 'live-report', examId: exam.id, candidateId });
          }
        }}
      />
    );
  }

  if (route.name === 'monitoring' && selectedExam) {
    return (
      <MonitoringPage
        exam={selectedExam}
        onBack={() => navigate({ name: 'dashboard', selectedDate: selectedExam.date })}
        onDetail={() => navigate({ name: 'live-report', examId: selectedExam.id })}
      />
    );
  }

  if (route.name === 'live-report' && selectedExam) {
    return (
      <LiveCandidateReportRoute
        exam={selectedExam}
        candidateId={route.candidateId}
        onBack={() => navigate({ name: 'active-exam-management', examId: selectedExam.id })}
      />
    );
  }

  if (route.name === 'managed-exams') {
    return <ManagedExamsPage exams={exams} onBack={() => navigate({ name: 'dashboard' })} onOpenHistoryReport={(examId) => navigate({ name: 'history-report', examId })} />;
  }

  if (route.name === 'history-report' && selectedExam) {
    return (
      <ActiveExamManagementRoute
        exam={selectedExam}
        onBack={() => navigate({ name: 'dashboard', selectedDate: selectedExam.date })}
        onOpenCandidateReport={(candidateId) => navigate({ name: 'live-report', examId: selectedExam.id, candidateId })}
      />
    );
  }

  return <LandingPage onLoginClick={() => navigate({ name: 'login' })} />;
}
