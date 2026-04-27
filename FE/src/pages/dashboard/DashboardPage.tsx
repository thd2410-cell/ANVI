import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, PrimaryButton, SecondaryButton, StatusBadge } from '@shared/ui/admin-mock';

export function DashboardPage({
  exams,
  selectedDate,
  onSelectDate,
  onOpenExam,
  onGoToCreateExam,
  onOpenManagedExams,
  onOpenActiveExamManagement
}: {
  exams: AppExam[];
  selectedDate?: string;
  onSelectDate: (date: string) => void;
  onOpenExam: (examId: string) => void;
  onGoToCreateExam: () => void;
  onOpenManagedExams: () => void;
  onOpenActiveExamManagement: () => void;
}) {
  const activeDate = selectedDate ?? exams[0]?.date ?? new Date().toISOString().slice(0, 10);
  const dates = Array.from(new Set(exams.map((exam) => exam.date))).sort();
  const examsOfDay = exams.filter((exam) => exam.date === activeDate);

  return (
    <AdminShell
      title="홈 대시보드"
      subtitle="시험 생성, 일정 확인, 모니터링 및 리포트 진입을 관리합니다."
      actions={
        <>
          <SecondaryButton onClick={onOpenActiveExamManagement}>진행중 시험 관리</SecondaryButton>
          <SecondaryButton onClick={onOpenManagedExams}>관리 시험 목록</SecondaryButton>
          <PrimaryButton onClick={onGoToCreateExam}>새 시험 생성</PrimaryButton>
        </>
      }
    >
      <div className="grid gap-6 lg:grid-cols-[0.95fr_1.05fr]">
        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold">시험 캘린더</h2>
            <span className="text-sm text-slate-500">생성된 시험 날짜가 여기에 표시됩니다.</span>
          </div>
          <div className="mt-5 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {dates.map((date) => (
              <button
                key={date}
                type="button"
                onClick={() => onSelectDate(date)}
                className={`rounded-2xl border px-4 py-4 text-left transition ${
                  activeDate === date ? 'border-sky-300 bg-sky-50' : 'border-slate-200 bg-slate-50 hover:bg-white'
                }`}
              >
                <p className="text-xs uppercase tracking-[0.2em] text-slate-400">{date}</p>
                <p className="mt-2 text-sm font-semibold text-slate-800">
                  {exams.filter((exam) => exam.date === date).length}개 시험
                </p>
              </button>
            ))}
          </div>
          <div className="mt-6 rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <p className="text-sm font-semibold text-slate-800">{activeDate} 시험</p>
            <div className="mt-3 space-y-3">
              {examsOfDay.length > 0 ? (
                examsOfDay.map((exam) => (
                  <button
                    key={exam.id}
                    type="button"
                    onClick={() => onOpenExam(exam.id)}
                    className="flex w-full items-center justify-between rounded-2xl border border-slate-200 bg-white px-4 py-3 text-left"
                  >
                    <div>
                      <p className="font-semibold">{exam.title}</p>
                      <p className="mt-1 text-sm text-slate-500">
                        {exam.time} / 응시자 {exam.applicants}명
                      </p>
                    </div>
                    <StatusBadge status={exam.status} />
                  </button>
                ))
              ) : (
                <p className="text-sm text-slate-500">해당 날짜에 등록된 시험이 없습니다.</p>
              )}
            </div>
          </div>
        </section>

        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-semibold">최근 시험</h2>
          <div className="mt-5 space-y-3">
            {exams.map((exam) => (
              <div key={exam.id} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <p className="font-semibold text-slate-900">{exam.title}</p>
                    <p className="mt-1 text-sm text-slate-500">
                      {exam.date} / {exam.time} / 응시자 {exam.applicants}명
                    </p>
                  </div>
                  <StatusBadge status={exam.status} />
                </div>
                <div className="mt-4 flex gap-3">
                  <PrimaryButton onClick={() => onOpenExam(exam.id)}>모니터링 열기</PrimaryButton>
                </div>
              </div>
            ))}
          </div>
        </section>
      </div>
    </AdminShell>
  );
}
