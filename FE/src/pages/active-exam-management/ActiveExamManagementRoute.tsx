import { ActiveExamManagementPage, getActiveExamManagementData } from '@features/active-exam-management';
import { LuChevronRight } from 'react-icons/lu';
import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell } from '@shared/ui/admin-mock';

export function ActiveExamManagementRoute({
  exam,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onOpenCandidateReport,
  onOpenDashboard,
  onOpenExamList
}: {
  exam: AppExam | null;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBack: () => void;
  onOpenCandidateReport: (candidateId?: string) => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
}) {
  return (
    <AdminShell
      title="진행중인 시험 관리"
      subtitle={exam ? `${exam.title}의 응시자 상태와 실시간 알림을 확인합니다.` : '현재 선택된 진행중 시험이 없습니다.'}
      userName={userName}
      userEmail={userEmail}
      userOrganization={userOrganization}
      contentClassName="mx-auto flex h-[calc(100vh-56px)] max-w-7xl flex-col overflow-hidden px-5 py-4 md:px-8"
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      onOpenDashboard={onOpenDashboard}
      onOpenExamList={onOpenExamList}
    >
      <div className="mb-3 flex shrink-0 items-center gap-2 text-sm font-semibold">
        <button type="button" onClick={onOpenDashboard} className="text-slate-500 transition hover:text-blue-600">
          감독관 홈
        </button>
        <LuChevronRight className="h-4 w-4 text-slate-300" />
        <button type="button" className="text-blue-600">
          진행중시험
        </button>
      </div>
      <ActiveExamManagementPage exam={exam} data={getActiveExamManagementData(exam?.id)} onOpenCandidateReport={onOpenCandidateReport} />
    </AdminShell>
  );
}
