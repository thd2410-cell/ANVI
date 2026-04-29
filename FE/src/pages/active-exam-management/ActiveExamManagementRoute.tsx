import { ActiveExamManagementPage, getActiveExamManagementData } from '@features/active-exam-management';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, SecondaryButton } from '@shared/ui/admin-mock';

export function ActiveExamManagementRoute({
  exam,
  onBack,
  onOpenCandidateReport,
  onOpenDashboard,
  onOpenExamList
}: {
  exam: AppExam | null;
  onBack: () => void;
  onOpenCandidateReport: (candidateId?: string) => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
}) {
  return (
    <AdminShell
      title="진행중인 시험 관리"
      subtitle={exam ? `${exam.title}의 응시자 상태와 실시간 알림을 확인합니다.` : '현재 선택된 진행중 시험이 없습니다.'}
      actions={<SecondaryButton onClick={onBack}>대시보드로</SecondaryButton>}
      onOpenDashboard={onOpenDashboard}
      onOpenExamList={onOpenExamList}
    >
      <ActiveExamManagementPage exam={exam} data={getActiveExamManagementData(exam?.id)} onOpenCandidateReport={onOpenCandidateReport} />
    </AdminShell>
  );
}
