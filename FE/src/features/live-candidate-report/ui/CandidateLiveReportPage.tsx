import type { AppExam } from '@shared/types/admin-mock';

import type { CandidateLiveReport, CandidateReportStat, CandidateScenarioRow, CandidateSummaryRow, CandidateTimelineItem } from '../model/types';

export function CandidateLiveReportPage({
  exam,
  candidateReport
}: {
  exam: AppExam;
  candidateReport: CandidateLiveReport | null;
}) {
  const statToneMap: Record<CandidateReportStat['tone'], string> = {
    primary: 'text-slate-900',
    danger: 'text-rose-600',
    warning: 'text-amber-500',
    success: 'text-emerald-600'
  };

  const timelineToneMap: Record<CandidateTimelineItem['tone'], { dot: string; badge: string; card: string; action: string }> = {
    danger: {
      dot: 'bg-rose-500',
      badge: 'bg-rose-50 text-rose-600',
      card: 'border-rose-100 bg-rose-50/40',
      action: 'text-rose-600'
    },
    warning: {
      dot: 'bg-amber-400',
      badge: 'bg-amber-50 text-amber-600',
      card: 'border-amber-100 bg-amber-50/35',
      action: 'text-amber-600'
    }
  };

  const summaryToneMap: Record<NonNullable<CandidateSummaryRow['tone']>, string> = {
    danger: 'text-rose-600',
    warning: 'text-amber-500',
    muted: 'text-slate-500'
  };

  const scenarioToneMap: Record<CandidateScenarioRow['intensity'], string> = {
    high: 'bg-amber-400',
    medium: 'bg-amber-300',
    low: 'bg-slate-200'
  };
  const examTitle = exam.title;

  if (!candidateReport) {
    return (
      <section className="rounded-[2rem] border border-slate-200 bg-white p-8">
        <p className="text-sm font-semibold text-slate-900">응시자 리포트 없음</p>
        <p className="mt-2 text-2xl font-semibold text-slate-900">선택한 응시자의 mock 리포트가 아직 준비되지 않았습니다.</p>
        <p className="mt-4 text-sm leading-7 text-slate-600">다음 단계에서 다른 응시자용 데이터도 확장할 수 있습니다. 현재는 이OO 응시자 상세 리포트만 와이어프레임 기준으로 구성했습니다.</p>
      </section>
    );
  }

  return (
    <div className="space-y-6">
      <span className="sr-only">{examTitle}</span>
      <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
        <div className="flex flex-col gap-5 xl:flex-row xl:items-start xl:justify-between">
          <div className="flex items-start gap-4">
            <div className="flex h-16 w-16 items-center justify-center rounded-full bg-sky-50 text-2xl font-semibold text-sky-700">
              {candidateReport.candidateBadge}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-3">
                <h2 className="text-3xl font-semibold tracking-tight text-slate-900">{candidateReport.candidateName}</h2>
                <span className="rounded-full bg-emerald-50 px-3 py-1 text-sm font-semibold text-emerald-700">{candidateReport.liveStatus}</span>
              </div>
              <p className="mt-2 text-sm text-slate-500">
                {candidateReport.examLabel} · {candidateReport.examWindow}
              </p>
            </div>
          </div>
          <div className="flex flex-wrap gap-2">
            {candidateReport.incidentBadges.map((badge) => (
              <span key={badge} className="rounded-full bg-amber-50 px-3 py-1 text-sm font-semibold text-amber-700">
                {badge}
              </span>
            ))}
          </div>
        </div>

        <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          {candidateReport.stats.map((stat) => (
            <article key={stat.label} className="rounded-[1.5rem] border border-slate-200 bg-slate-50 px-5 py-4">
              <p className="text-sm font-semibold text-slate-500">{stat.label}</p>
              <p className={`mt-3 text-3xl font-semibold tracking-tight ${statToneMap[stat.tone]}`}>{stat.value}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="grid gap-6 xl:grid-cols-[1.45fr_0.85fr]">
        <article className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
            <div>
              <h3 className="text-xl font-semibold text-slate-900">감지 타임라인</h3>
              <p className="mt-1 text-sm text-slate-500">감독 중 감지된 이벤트를 시간순으로 검토합니다.</p>
            </div>
            <div className="flex flex-wrap gap-2 text-xs font-semibold">
              <span className="rounded-full bg-sky-50 px-3 py-1 text-sky-700">전체</span>
              <span className="rounded-full bg-slate-100 px-3 py-1 text-slate-500">부정</span>
              <span className="rounded-full bg-slate-100 px-3 py-1 text-slate-500">의심</span>
            </div>
          </div>

          <div className="mt-5 space-y-4">
            {candidateReport.timeline.map((item) => {
              const tone = timelineToneMap[item.tone];

              return (
                <div key={item.id} className="relative pl-7">
                  <span className={`absolute left-0 top-7 h-3 w-3 rounded-full ${tone.dot}`} />
                  <div className="absolute left-[5px] top-10 h-[calc(100%-1rem)] w-px bg-slate-200" />
                  <div className={`rounded-[1.5rem] border p-4 ${tone.card}`}>
                    <div className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
                      <div className="flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${tone.badge}`}>{item.category}</span>
                          <h4 className="text-lg font-semibold text-slate-900">{item.title}</h4>
                        </div>
                        <p className="mt-3 text-sm leading-6 text-slate-600">{item.description}</p>
                        <p className="mt-2 text-sm font-semibold text-slate-500">{item.confidenceText}</p>
                      </div>
                      <span className="text-sm font-semibold text-slate-500">{item.time}</span>
                    </div>

                    <div className="mt-4 flex flex-col gap-4 sm:flex-row">
                      {item.imageUrl ? (
                        <img src={item.imageUrl} alt={item.title} className="h-28 w-40 rounded-2xl object-cover" />
                      ) : (
                        <div className="flex h-28 w-40 items-center justify-center rounded-2xl bg-slate-100 text-sm text-slate-400">이미지 없음</div>
                      )}
                      <div className="flex flex-wrap items-end gap-2">
                        {item.actions.map((action) => (
                          <button
                            key={action}
                            type="button"
                            className={`rounded-full border border-current/10 bg-white px-4 py-2 text-sm font-semibold ${tone.action}`}
                          >
                            {action}
                          </button>
                        ))}
                      </div>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </article>

        <div className="space-y-6">
          <article className="rounded-[2rem] border border-slate-200 bg-white p-6">
            <h3 className="text-xl font-semibold text-slate-900">처리 현황</h3>
            <div className="mt-5 space-y-4">
              {candidateReport.processingSummary.map((row) => (
                <div key={row.label} className="flex items-center justify-between text-sm">
                  <span className="font-semibold text-slate-500">{row.label}</span>
                  <span className={`font-semibold ${row.tone ? summaryToneMap[row.tone] : 'text-slate-900'}`}>{row.value}</span>
                </div>
              ))}
            </div>
          </article>

          <article className="rounded-[2rem] border border-slate-200 bg-white p-6">
            <h3 className="text-xl font-semibold text-slate-900">시나리오 분포</h3>
            <div className="mt-5 space-y-4">
              {candidateReport.scenarioDistribution.map((row) => (
                <div key={row.label}>
                  <div className="flex items-center justify-between text-sm">
                    <span className="font-semibold text-slate-600">{row.label}</span>
                    <span className="font-semibold text-slate-900">{row.count}건</span>
                  </div>
                  <div className="mt-2 h-2 rounded-full bg-slate-100">
                    <div
                      className={`h-2 rounded-full ${scenarioToneMap[row.intensity]}`}
                      style={{ width: `${Math.min(100, row.count * 28)}%` }}
                    />
                  </div>
                </div>
              ))}
            </div>
          </article>
        </div>
      </section>
    </div>
  );
}
