import type { ProctorMeResponse } from '@shared/api';
import { AdminTopNav } from '@shared/ui/admin-mock';

export type FinalReportSummaryStat = {
  label: string;
  value: string;
  tone?: 'danger' | 'warning' | 'muted';
};

export type FinalReportScenarioRow = {
  label: string;
  count: number;
  widthPercent: number;
};

export type FinalReportEventRow = {
  id: string;
  time: string;
  scenario: string;
  verdict: string;
  confidence: string;
  resolution: 'confirmed' | 'pending' | 'false-positive';
};

export type CandidateFinalReport = {
  examId: string;
  examLabel: string;
  examWindow: string;
  candidateId: string;
  candidateName: string;
  candidateBadge: string;
  finalVerdict: string;
  summaryStats: FinalReportSummaryStat[];
  infoRows: Array<{ label: string; value: string }>;
  scenarioDistribution: FinalReportScenarioRow[];
  events: FinalReportEventRow[];
};

type CandidateFinalReportPageProps = {
  report: CandidateFinalReport | null;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBackToHistory?: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onDownloadPdf?: () => void;
};

function getStatToneClass(tone?: FinalReportSummaryStat['tone']) {
  if (tone === 'danger') {
    return 'text-rose-600';
  }

  if (tone === 'warning') {
    return 'text-amber-600';
  }

  if (tone === 'muted') {
    return 'text-slate-500';
  }

  return 'text-slate-900';
}

function getResolutionClass(resolution: FinalReportEventRow['resolution']) {
  if (resolution === 'confirmed') {
    return 'bg-rose-50 text-rose-700';
  }

  if (resolution === 'false-positive') {
    return 'bg-emerald-50 text-emerald-700';
  }

  return 'bg-slate-100 text-slate-500';
}

function getResolutionLabel(resolution: FinalReportEventRow['resolution']) {
  if (resolution === 'confirmed') {
    return '확정';
  }

  if (resolution === 'false-positive') {
    return '오탐';
  }

  return '미처리';
}

export function CandidateFinalReportPage({
  report,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onBackToHistory,
  onOpenDashboard,
  onOpenExamList,
  onDownloadPdf
}: CandidateFinalReportPageProps) {
  if (!report) {
    return (
      <main className="min-h-screen bg-[#f5f8ff] text-slate-950">
        <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />
        <div className="mx-auto mt-8 max-w-[1360px] px-6">
          <div className="rounded-[1.8rem] border border-slate-200 bg-white p-8 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
            <button
              type="button"
              onClick={onBackToHistory}
              className="text-sm font-semibold text-blue-600 transition hover:text-blue-500"
            >
              종료 시험 리포트로
            </button>
            <h1 className="mt-5 text-3xl font-black tracking-tight">개별 감독 리포트</h1>
            <p className="mt-2 text-sm font-semibold text-slate-500">선택한 응시자의 종료 후 리포트를 아직 준비하지 못했습니다.</p>
          </div>
        </div>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-[#f5f8ff] text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />
      <div className="mx-auto mt-8 max-w-[1360px] px-6">
        <button
          type="button"
          onClick={onBackToHistory}
          className="text-sm font-semibold text-blue-600 transition hover:text-blue-500"
        >
          종료 시험 리포트 &gt; {report.examLabel}
        </button>

        <section className="mt-5 flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
          <div className="flex items-start gap-4">
            <div className="flex h-16 w-16 items-center justify-center rounded-full bg-blue-50 text-2xl font-black text-blue-600">
              {report.candidateBadge}
            </div>
            <div>
              <h1 className="text-3xl font-black tracking-tight">{report.candidateName} 개별 감독 리포트</h1>
              <p className="mt-2 text-sm font-semibold text-slate-500">
                {report.examLabel} / {report.examWindow}
              </p>
            </div>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              onClick={onDownloadPdf}
              className="inline-flex h-12 items-center justify-center rounded-2xl border border-slate-200 bg-white px-5 text-sm font-bold text-slate-700 transition hover:bg-slate-50"
            >
              PDF 다운로드
            </button>
          </div>
        </section>

        <section className="mt-6 grid gap-6 xl:grid-cols-[1.15fr_0.85fr]">
          <article className="rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
            <h2 className="text-xl font-black">감독 결과 요약</h2>
            <div className="mt-5 grid gap-4 md:grid-cols-3">
              <div className="rounded-[1.4rem] border border-slate-200 bg-slate-50 px-5 py-4">
                <p className="text-sm font-extrabold text-slate-500">최종 판정</p>
                <p className="mt-3 text-xl font-black text-rose-600">{report.finalVerdict}</p>
              </div>
              {report.summaryStats.map((stat) => (
                <div key={stat.label} className="rounded-[1.4rem] border border-slate-200 bg-white px-5 py-4">
                  <p className="text-sm font-extrabold text-slate-500">{stat.label}</p>
                  <p className={`mt-3 text-3xl font-black ${getStatToneClass(stat.tone)}`}>{stat.value}</p>
                </div>
              ))}
            </div>
          </article>

          <article className="min-h-[22rem] rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
            <h2 className="text-xl font-black">시나리오 분포</h2>
            <div className="mt-5 flex h-[calc(100%-2.25rem)] flex-col justify-evenly gap-4">
              {report.scenarioDistribution.map((scenario) => (
                <div key={scenario.label}>
                  <div className="flex items-center justify-between text-sm font-bold text-slate-700">
                    <span>{scenario.label}</span>
                    <span>{scenario.count}건</span>
                  </div>
                  <div className="mt-2 h-2 rounded-full bg-slate-100">
                    <div className="h-2 rounded-full bg-amber-400" style={{ width: `${scenario.widthPercent}%` }} />
                  </div>
                </div>
              ))}
            </div>
          </article>
        </section>

        <section className="mt-6">
          <article className="rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
            <h2 className="text-xl font-black">응시 정보</h2>
            <div className="mt-5 grid gap-x-8 gap-y-4 md:grid-cols-2">
              {report.infoRows.map((row) => (
                <div key={row.label} className="flex items-center justify-between border-b border-slate-100 pb-3 text-sm">
                  <span className="font-bold text-slate-500">{row.label}</span>
                  <span className="font-bold text-slate-900">{row.value}</span>
                </div>
              ))}
            </div>
          </article>
        </section>

        <section className="mt-6 rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
          <h2 className="text-xl font-black">감지 이벤트 상세</h2>
          <div className="mt-5 scroll-smooth overflow-x-auto [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
            <table className="min-w-full border-separate border-spacing-y-2 text-left">
              <thead>
                <tr className="text-sm font-extrabold text-slate-500">
                  <th className="rounded-l-2xl bg-slate-50 px-5 py-4">시간</th>
                  <th className="bg-slate-50 px-5 py-4">시나리오</th>
                  <th className="bg-slate-50 px-5 py-4">AI 판단</th>
                  <th className="bg-slate-50 px-5 py-4">신뢰도</th>
                  <th className="rounded-r-2xl bg-slate-50 px-5 py-4">처리</th>
                </tr>
              </thead>
              <tbody>
                {report.events.map((event) => (
                  <tr key={event.id} className="text-sm font-semibold text-slate-700">
                    <td className="rounded-l-2xl bg-white px-5 py-4">{event.time}</td>
                    <td className="bg-white px-5 py-4">{event.scenario}</td>
                    <td className="bg-white px-5 py-4">{event.verdict}</td>
                    <td className="bg-white px-5 py-4">{event.confidence}</td>
                    <td className="rounded-r-2xl bg-white px-5 py-4">
                      <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getResolutionClass(event.resolution)}`}>
                        {getResolutionLabel(event.resolution)}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </main>
  );
}
