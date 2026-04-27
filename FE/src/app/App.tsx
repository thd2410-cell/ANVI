import { useMemo, useState } from 'react';

import { LandingPage } from '@components/landing/LandingPage';
import { ActiveExamManagementRoute } from '@/pages/active-exam-management/ActiveExamManagementRoute';
import { CreateExamPage, type CreateExamPayload } from '@/pages/create-exam/CreateExamPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { LiveCandidateReportRoute } from '@/pages/live-candidate-report/LiveCandidateReportRoute';
import { LoginPage } from '@/pages/login/LoginPage';
import { ManagedExamsPage } from '@/pages/managed-exams/ManagedExamsPage';
import { MonitoringPage } from '@/pages/monitoring/MonitoringPage';
import { ReportPage } from '@/pages/report/ReportPage';
import { initialExams, initialReports } from '@shared/mocks/adminFlow';
import type { AppExam, ExamReport } from '@shared/types/admin-mock';
import { useAdminRouter } from '@shared/router/useAdminRouter';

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
        summary: '시험이 생성되었습니다. 시험 시작 후 모니터링 이벤트가 표시됩니다.',
        events: [{ time: payload.time, label: '시험 생성', detail: '관리자가 새 시험 세션을 생성했습니다.' }]
      }
    }));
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
        onOpenExam={(examId) => navigate({ name: 'monitoring', examId })}
        onGoToCreateExam={() => navigate({ name: 'create-exam' })}
        onOpenManagedExams={() => navigate({ name: 'managed-exams' })}
        onOpenActiveExamManagement={() => navigate({ name: 'active-exam-management', examId: activeExam?.id })}
      />
    );
  }

  if (route.name === 'create-exam') {
    return <CreateExamPage onBack={() => navigate({ name: 'dashboard' })} onSubmit={handleCreateExam} />;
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
    return (
      <ManagedExamsPage
        exams={exams}
        onBack={() => navigate({ name: 'dashboard' })}
        onOpenHistoryReport={(examId) => navigate({ name: 'history-report', examId })}
      />
    );
  }

  if (route.name === 'history-report' && selectedExam) {
    return (
      <ReportPage
        title="이전 시험 리포트"
        exam={selectedExam}
        report={reports[selectedExam.id]}
        onBack={() => navigate({ name: 'managed-exams' })}
      />
    );
  }

  return <LandingPage onLoginClick={() => navigate({ name: 'login' })} />;
}
