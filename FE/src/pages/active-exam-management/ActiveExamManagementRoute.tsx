import { ActiveExamManagementPage, useActiveExamManagementData } from '@features/active-exam-management';
import { LuChevronRight } from 'react-icons/lu';
import { updateDetectionLogVerdict, type ChangeExamStatusResponse, type ExamStatusCodeValue, type ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav } from '@shared/ui/admin-mock';

export function ActiveExamManagementRoute({
  exam,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onOpenCandidateReport,
  onOpenDashboard,
  onOpenExamList,
  onChangeExamStatus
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
  onChangeExamStatus: (examId: string, code: ExamStatusCodeValue) => Promise<ChangeExamStatusResponse>;
}) {
  const { data, refreshData } = useActiveExamManagementData(exam);

  const changeStatus = async (code: ExamStatusCodeValue) => {
    if (!exam) {
      return null;
    }

    const response = await onChangeExamStatus(exam.id, code);
    await refreshData('REST API');
    return response;
  };

  return (
    <main className="flex h-screen flex-col overflow-hidden bg-[#f4f8fc] text-slate-900">
      <AdminTopNav
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
      />

      <div className="mx-auto flex min-h-0 w-full max-w-[1360px] flex-1 flex-col overflow-hidden px-6 py-4">
        <div className="mb-3 flex h-5 shrink-0 items-center gap-2 text-sm font-semibold leading-none">
          <button type="button" onClick={onOpenDashboard} className="text-slate-500 transition hover:text-blue-600">
            감독관 홈
          </button>
          <LuChevronRight className="h-4 w-4 text-slate-300" />
          <button type="button" className="text-blue-600">
            진행 중 시험
          </button>
        </div>
        <ActiveExamManagementPage
          exam={exam}
          data={data}
          onOpenCandidateReport={onOpenCandidateReport}
          onStartExam={() => changeStatus('EXM_PRG')}
          onEndExam={() => changeStatus('EXM_CMP')}
          onUpdateAlertVerdict={async (logId, verdict) => {
            await updateDetectionLogVerdict(logId, verdict);
            await refreshData('REST API');
          }}
        />
      </div>
    </main>
  );
}
