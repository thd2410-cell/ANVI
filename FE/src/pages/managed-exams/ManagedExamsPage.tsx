import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, PrimaryButton, SecondaryButton, StatusBadge } from '@shared/ui/admin-mock';

export function ManagedExamsPage({
  exams,
  onBack,
  onOpenHistoryReport
}: {
  exams: AppExam[];
  onBack: () => void;
  onOpenHistoryReport: (examId: string) => void;
}) {
  return (
    <AdminShell
      title="관리 시험 목록"
      subtitle="관리자가 주최한 예정 및 종료 시험을 확인합니다."
      actions={<SecondaryButton onClick={onBack}>대시보드로</SecondaryButton>}
    >
      <div className="space-y-4">
        {exams.map((exam) => (
          <div key={exam.id} className="rounded-[2rem] border border-slate-200 bg-white p-5">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-lg font-semibold">{exam.title}</p>
                <p className="mt-1 text-sm text-slate-500">
                  {exam.date} / {exam.time} / 경고 {exam.alerts}건
                </p>
              </div>
              <StatusBadge status={exam.status} />
            </div>
            <div className="mt-4 flex gap-3">
              <PrimaryButton onClick={() => onOpenHistoryReport(exam.id)}>이전 리포트 열기</PrimaryButton>
            </div>
          </div>
        ))}
      </div>
    </AdminShell>
  );
}
