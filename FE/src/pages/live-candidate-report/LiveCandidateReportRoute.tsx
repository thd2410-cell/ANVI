import { CandidateLiveReportPage, getCandidateLiveReport } from '@features/live-candidate-report';
import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, SecondaryButton } from '@shared/ui/admin-mock';

export function LiveCandidateReportRoute({
  exam,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  candidateId,
  onBack,
  onOpenDashboard,
  onOpenExamList
}: {
  exam: AppExam;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  candidateId?: string;
  onBack: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
}) {
  return (
    <AdminShell
      title="실시간 시험 리포트"
      subtitle={exam.title}
      userName={userName}
      userEmail={userEmail}
      userOrganization={userOrganization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      actions={<SecondaryButton onClick={onBack}>진행중인 시험 관리로</SecondaryButton>}
      onOpenDashboard={onOpenDashboard}
      onOpenExamList={onOpenExamList}
    >
      <button type="button" onClick={onBack} className="mb-5 text-sm font-semibold text-sky-600 transition hover:text-sky-500">
        진행중인 시험 관리로
      </button>
      <CandidateLiveReportPage exam={exam} candidateReport={getCandidateLiveReport(exam.id, candidateId)} />
    </AdminShell>
  );
}
