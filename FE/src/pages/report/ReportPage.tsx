import type { AppExam, ExamReport } from '@shared/types/admin-mock';
import { AdminShell, SecondaryButton } from '@shared/ui/admin-mock';

export function ReportPage({
  title,
  exam,
  report,
  onBack
}: {
  title: string;
  exam: AppExam;
  report: ExamReport;
  onBack: () => void;
}) {
  return (
    <AdminShell title={title} subtitle={exam.title} actions={<SecondaryButton onClick={onBack}>돌아가기</SecondaryButton>}>
      <div className="grid gap-6 lg:grid-cols-[0.9fr_1.1fr]">
        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-semibold">요약</h2>
          <p className="mt-4 text-sm leading-7 text-slate-600">{report.summary}</p>
        </section>
        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-semibold">이벤트 목록</h2>
          <div className="mt-4 space-y-3">
            {report.events.map((event) => (
              <div key={`${event.time}-${event.label}`} className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3">
                <div className="flex items-center justify-between">
                  <p className="font-semibold text-slate-800">{event.label}</p>
                  <span className="text-xs text-slate-500">{event.time}</span>
                </div>
                <p className="mt-1 text-sm text-slate-600">{event.detail}</p>
              </div>
            ))}
          </div>
        </section>
      </div>
    </AdminShell>
  );
}
