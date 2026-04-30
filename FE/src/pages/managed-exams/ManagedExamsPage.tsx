import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, PrimaryButton, SecondaryButton, StatusBadge } from '@shared/ui/admin-mock';

export function ManagedExamsPage({
  exams,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onBack,
  onOpenHistoryReport
}: {
  exams: AppExam[];
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBack: () => void;
  onOpenHistoryReport: (examId: string) => void;
}) {
  const sortedExams = [...exams].sort((a, b) => `${b.date} ${b.time}`.localeCompare(`${a.date} ${a.time}`));

  return (
    <AdminShell
      title="전체 시험 목록"
      subtitle="계정에 연결된 예정, 진행, 종료 시험을 확인합니다."
      userName={userName}
      userEmail={userEmail}
      userOrganization={userOrganization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      actions={<SecondaryButton onClick={onBack}>시험 관리로 돌아가기</SecondaryButton>}
    >
      <div className="space-y-4">
        {sortedExams.map((exam) => (
          <div key={exam.id} className="rounded-[2rem] border border-slate-200 bg-white p-5">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-lg font-semibold">{exam.title}</p>
                <p className="mt-1 text-sm text-slate-500">
                  {exam.date} · {exam.time} · 응시자 {exam.applicants}명 · 감지 {exam.alerts}건
                </p>
              </div>
              <StatusBadge status={exam.status} />
            </div>
            <div className="mt-4 flex gap-3">
              <PrimaryButton onClick={() => onOpenHistoryReport(exam.id)}>리포트 보기</PrimaryButton>
            </div>
          </div>
        ))}
      </div>
    </AdminShell>
  );
}
