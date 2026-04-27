import { ActiveExamManagementPage, getActiveExamManagementData } from '@features/active-exam-management';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, SecondaryButton } from '@shared/ui/admin-mock';

export function ActiveExamManagementRoute({
  exam,
  onBack,
  onOpenCandidateReport
}: {
  exam: AppExam | null;
  onBack: () => void;
  onOpenCandidateReport: (candidateId?: string) => void;
}) {
  return (
    <AdminShell
      title="진행중 시험 관리"
      subtitle={exam ? `${exam.title} 모니터링 및 응시자 관리` : '현재 선택된 진행중 시험이 없습니다.'}
      actions={<SecondaryButton onClick={onBack}>대시보드로</SecondaryButton>}
    >
      <ActiveExamManagementPage exam={exam} data={getActiveExamManagementData(exam?.id)} onOpenCandidateReport={onOpenCandidateReport} />
    </AdminShell>
  );
}
