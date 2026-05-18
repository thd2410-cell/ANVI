import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

export function MonitoringPage({
  exam,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onBack,
  onDetail
}: {
  exam: AppExam;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBack: () => void;
  onDetail: () => void;
}) {
  return (
    <AdminShell
      title="시험 모니터링"
      subtitle={`${exam.title} 시험의 실시간 상태를 확인합니다.`}
      userName={userName}
      userEmail={userEmail}
      userOrganization={userOrganization}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
      actions={
        <>
          <SecondaryButton onClick={onBack}>시험 관리로 돌아가기</SecondaryButton>
          <PrimaryButton onClick={onDetail}>리포트 보기</PrimaryButton>
        </>
      }
    >
      <div className="grid min-h-0 flex-1 grid-rows-[minmax(0,1fr)] gap-6 lg:grid-cols-[1.1fr_0.9fr]">
        <section className="min-h-0 rounded-[2rem] border border-slate-200 bg-white p-6">
          <div className="grid gap-4 md:grid-cols-2">
            {['A', 'B'].map((room) => (
              <div key={room} className="rounded-2xl bg-slate-900 p-4">
                <div className="aspect-video rounded-xl bg-slate-800" />
                <p className="mt-3 text-base font-semibold text-white">모니터링 화면 {room}</p>
              </div>
            ))}
          </div>
        </section>
        <section className="min-h-0 rounded-[2rem] border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-semibold">모니터링 이벤트</h2>
          <div className="mt-4 space-y-3">
            {['응시자 접속 상태 정상', '최근 감지 이벤트 없음', '시험 화면 기록 중'].map((item) => (
              <div key={item} className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3 text-base text-slate-700">
                {item}
              </div>
            ))}
          </div>
        </section>
      </div>
    </AdminShell>
  );
}
