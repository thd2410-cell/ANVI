import { CandidateLiveReportPage, useCandidateLiveReport } from '@features/live-candidate-report';
import { LuChevronRight } from 'react-icons/lu';
import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav } from '@shared/ui/admin-mock';

export function LiveCandidateReportRoute({
  exam,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  candidateId,
  onBack,
  onOpenDashboard,
  onOpenExamList,
  parentCrumbs,
  realtime = true,
  showStatusBadges = true,
  backLabel = '진행 중 시험',
  currentLabel = '실시간 리포트'
}: {
  exam: AppExam;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  candidateId?: string;
  onBack: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  parentCrumbs?: Array<{ label: string; onClick?: () => void }>;
  realtime?: boolean;
  showStatusBadges?: boolean;
  backLabel?: string;
  currentLabel?: string;
}) {
  const { candidateReport, isLoading, loadError, refreshReport, setVerdict } = useCandidateLiveReport(exam, candidateId, { realtime });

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
        <div className="mb-3 flex h-6 shrink-0 items-center gap-2 text-base font-bold leading-none">
          <button type="button" onClick={onOpenDashboard} className="text-slate-500 transition hover:text-blue-600">
            감독관 홈
          </button>
          <LuChevronRight className="h-4 w-4 text-slate-300" />
          {parentCrumbs ? (
            parentCrumbs.map((crumb) => (
              <div key={crumb.label} className="flex items-center gap-2">
                {crumb.onClick ? (
                  <button type="button" onClick={crumb.onClick} className="text-slate-500 transition hover:text-blue-600">
                    {crumb.label}
                  </button>
                ) : (
                  <span className="text-slate-500">{crumb.label}</span>
                )}
                <LuChevronRight className="h-4 w-4 text-slate-300" />
              </div>
            ))
          ) : (
            <>
              <button type="button" onClick={onBack} className="text-slate-500 transition hover:text-blue-600">
                {backLabel}
              </button>
              <LuChevronRight className="h-4 w-4 text-slate-300" />
            </>
          )}
          <span className="text-blue-600">{currentLabel}</span>
        </div>
        {isLoading && !candidateReport ? (
          <section className="flex min-h-0 flex-1 items-center justify-center rounded-[2rem] border border-slate-200 bg-white p-8 text-center">
            <div>
              <p className="text-base font-bold text-slate-500">응시자 상세 정보를 불러오는 중입니다.</p>
              <p className="mt-2 text-2xl font-black text-slate-900">잠시만 기다려주세요.</p>
            </div>
          </section>
        ) : loadError && !candidateReport ? (
          <section className="flex min-h-0 flex-1 items-center justify-center rounded-[2rem] border border-slate-200 bg-white p-8 text-center">
            <div>
              <p className="text-base font-bold text-rose-600">응시자 상세 정보를 불러오지 못했습니다.</p>
              <button type="button" onClick={() => void refreshReport()} className="mt-5 rounded-xl bg-sky-600 px-5 py-3 text-base font-bold text-white transition hover:bg-sky-500">
                다시 불러오기
              </button>
            </div>
          </section>
        ) : (
          <CandidateLiveReportPage exam={exam} candidateReport={candidateReport} onUpdateVerdict={setVerdict} showStatusBadges={showStatusBadges} />
        )}
      </div>
    </main>
  );
}
