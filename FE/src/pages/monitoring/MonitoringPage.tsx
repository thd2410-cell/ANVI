import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

export function MonitoringPage({
  exam,
  onBack,
  onDetail
}: {
  exam: AppExam;
  onBack: () => void;
  onDetail: () => void;
}) {
  return (
    <AdminShell
      title="실시간 모니터링"
      subtitle={`${exam.title} 모니터링 화면`}
      actions={
        <>
          <SecondaryButton onClick={onBack}>대시보드로</SecondaryButton>
          <PrimaryButton onClick={onDetail}>실시간 리포트 열기</PrimaryButton>
        </>
      }
    >
      <div className="grid gap-6 lg:grid-cols-[1.1fr_0.9fr]">
        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div className="grid gap-4 md:grid-cols-2">
            {['응시자 A', '응시자 B'].map((label) => (
              <div key={label} className="rounded-2xl bg-slate-900 p-4">
                <div className="aspect-video rounded-xl bg-slate-800" />
                <p className="mt-3 text-sm font-semibold text-white">{label}</p>
              </div>
            ))}
          </div>
        </section>
        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-semibold">모니터링 이벤트</h2>
          <div className="mt-4 space-y-3">
            {['본인 인증 신뢰도 경고', '5초 동안 시험 화면 이탈', '오디오 모델이 배경 음성 감지'].map((item) => (
              <div key={item} className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-700">
                {item}
              </div>
            ))}
          </div>
        </section>
      </div>
    </AdminShell>
  );
}
