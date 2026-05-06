import { useRef } from 'react';
import type { AppExam } from '@shared/types/admin-mock';
import { LuActivity, LuCircleCheck, LuClipboardList, LuClock3, LuShieldAlert } from 'react-icons/lu';

import type { CandidateLiveReport, CandidateReportStat, CandidateScenarioRow, CandidateSummaryRow, CandidateTimelineItem } from '../model/types';

export function CandidateLiveReportPage({
  exam,
  candidateReport
}: {
  exam: AppExam;
  candidateReport: CandidateLiveReport | null;
}) {
  const timelineItemRefs = useRef<Record<string, HTMLDivElement | null>>({});
  const statToneMap: Record<
    CandidateReportStat['tone'],
    {
      icon: typeof LuClock3;
      iconBg: string;
      iconColor: string;
      valueColor: string;
    }
  > = {
    primary: {
      icon: LuClock3,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600',
      valueColor: 'text-slate-900'
    },
    danger: {
      icon: LuShieldAlert,
      iconBg: 'bg-rose-50',
      iconColor: 'text-rose-500',
      valueColor: 'text-rose-600'
    },
    warning: {
      icon: LuActivity,
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-500',
      valueColor: 'text-amber-600'
    },
    success: {
      icon: LuCircleCheck,
      iconBg: 'bg-emerald-50',
      iconColor: 'text-emerald-600',
      valueColor: 'text-emerald-600'
    }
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

  const summaryToneMap: Record<
    NonNullable<CandidateSummaryRow['tone']>,
    { icon: typeof LuClipboardList; iconBg: string; iconColor: string; value: string }
  > = {
    danger: {
      icon: LuShieldAlert,
      iconBg: 'bg-rose-50',
      iconColor: 'text-rose-500',
      value: 'text-rose-600'
    },
    warning: {
      icon: LuClock3,
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-500',
      value: 'text-amber-600'
    },
    muted: {
      icon: LuCircleCheck,
      iconBg: 'bg-slate-100',
      iconColor: 'text-slate-500',
      value: 'text-slate-700'
    }
  };
  const defaultSummaryTone = {
    icon: LuClipboardList,
    iconBg: 'bg-blue-50',
    iconColor: 'text-blue-600',
    value: 'text-blue-600'
  };

  const scenarioToneMap: Record<CandidateScenarioRow['intensity'], string> = {
    high: 'bg-amber-400',
    medium: 'bg-amber-300',
    low: 'bg-slate-200'
  };
  const examTitle = exam.title;
  const scenarioTotal = candidateReport?.scenarioDistribution.reduce((total, row) => total + row.count, 0) ?? 0;
  const scenarioChartColors = ['#2563EB', '#F59E0B', '#EF4444', '#64748B'];
  const scenarioChartSegments =
    scenarioTotal > 0
      ? candidateReport?.scenarioDistribution.map((row, index) => ({
          ...row,
          color: scenarioChartColors[index % scenarioChartColors.length],
          percent: Math.round((row.count / scenarioTotal) * 100)
        })) ?? []
      : [];
  const scenarioChartBackground =
    scenarioChartSegments.length > 0
      ? `conic-gradient(${scenarioChartSegments.map((segment) => `${segment.color} 0% ${segment.percent}%`).join(', ')})`
      : '#E2E8F0';
  const unconfirmedEvents =
    candidateReport?.timeline
      .map((item) => ({
        ...item,
        confidence: Number(item.confidenceText.match(/(\d+)%/)?.[1] ?? 0)
      }))
      .sort((left, right) => right.confidence - left.confidence) ?? [];
  const handleFocusTimelineEvent = (eventId: string) => {
    timelineItemRefs.current[eventId]?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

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
    <div className="flex min-h-0 flex-1 flex-col gap-3">
      <span className="sr-only">{examTitle}</span>
      <section className="rounded-[1.5rem] border border-slate-200 bg-white p-4">
        <div className="flex flex-col gap-3 xl:flex-row xl:items-start xl:justify-between">
          <div className="flex items-start gap-4">
            <div className="flex h-14 w-14 items-center justify-center rounded-full bg-sky-50 text-xl font-semibold text-sky-700">
              {candidateReport.candidateBadge}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-3">
                <h2 className="text-2xl font-semibold tracking-tight text-slate-900">{candidateReport.candidateName}</h2>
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

        <div className="mt-4 grid gap-3 md:grid-cols-2 xl:grid-cols-4">
          {candidateReport.stats.map((stat) => {
            const tone = statToneMap[stat.tone];
            const Icon = tone.icon;

            return (
              <article key={stat.label} className="rounded-2xl border border-slate-200 bg-white px-5 py-4 shadow-sm">
                <div className="flex items-center gap-4">
                  <div className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-full ${tone.iconBg}`}>
                    <Icon className={`h-6 w-6 ${tone.iconColor}`} />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-500">{stat.label}</p>
                    <p className={`mt-1 text-2xl font-bold tracking-tight ${tone.valueColor}`}>{stat.value}</p>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      </section>

      <section className="grid min-h-0 flex-1 gap-3 xl:grid-cols-[1.45fr_0.85fr]">
        <article className="flex min-h-0 flex-col rounded-[1.5rem] border border-slate-200 bg-white p-4">
          <div className="flex shrink-0 flex-col gap-4 md:flex-row md:items-center md:justify-between">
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

          <div className="mt-5 min-h-0 flex-1 space-y-4 overflow-y-auto pr-1">
            {candidateReport.timeline.map((item) => {
              const tone = timelineToneMap[item.tone];

              return (
                <div
                  key={item.id}
                  ref={(node) => {
                    timelineItemRefs.current[item.id] = node;
                  }}
                  className="relative scroll-mt-2 pl-7"
                >
                  <span className={`absolute left-0 top-1.5 h-3 w-3 rounded-full ${tone.dot}`} />
                  <div className="absolute left-[5px] top-5 h-[calc(100%-0.25rem)] w-px bg-slate-200" />
                  <div className="mb-2 text-sm font-bold text-slate-500">{item.time}</div>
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
                      <div className="hidden">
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

                    <div className="mt-4 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
                      <div className="flex h-28 w-40 shrink-0 items-center justify-center rounded-2xl border border-dashed border-slate-300 bg-slate-100 text-sm font-semibold text-slate-400">
                        이미지 없음
                      </div>
                      <div className="flex flex-wrap justify-end gap-2">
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

        <div className="flex min-h-0 flex-col gap-3 overflow-hidden">
          <article className="shrink-0 rounded-[1.5rem] border border-slate-200 bg-white p-4">
            <h3 className="text-xl font-semibold text-slate-900">처리 현황</h3>
            <div className="mt-5 space-y-3">
              {candidateReport.processingSummary.map((row) => {
                const tone = row.tone ? summaryToneMap[row.tone] : defaultSummaryTone;
                const Icon = tone.icon;

                return (
                  <div key={row.label} className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white px-4 py-3">
                    <div className="flex items-center gap-3">
                      <div className={`flex h-10 w-10 items-center justify-center rounded-full ${tone.iconBg}`}>
                        <Icon className={`h-5 w-5 ${tone.iconColor}`} />
                      </div>
                      <span className="text-sm font-bold text-slate-600">{row.label}</span>
                    </div>
                    <span className={`text-lg font-black ${tone.value}`}>{row.value}</span>
                  </div>
                );
              })}
            </div>
          </article>

          <article className="flex min-h-0 flex-1 flex-col rounded-[1.5rem] border border-slate-200 bg-white p-4">
            <div className="shrink-0">
              <h3 className="text-xl font-semibold text-slate-900">미확인 이벤트</h3>
            </div>
            <div className="mt-4 min-h-0 flex-1 space-y-2 overflow-y-auto pr-1">
              {unconfirmedEvents.map((event) => {
                const tone = timelineToneMap[event.tone];

                return (
                  <div key={event.id} className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3">
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0">
                        <div className="flex items-center gap-2">
                          <span className={`h-2.5 w-2.5 shrink-0 rounded-full ${tone.dot}`} />
                          <p className="truncate text-sm font-bold text-slate-900">{event.title}</p>
                        </div>
                        <p className="mt-1 text-xs font-semibold text-slate-500">{event.time} · {event.category}</p>
                      </div>
                      <span className="shrink-0 rounded-full bg-white px-2.5 py-1 text-xs font-black text-blue-600">{event.confidence}%</span>
                    </div>
                    <div className="mt-3 flex justify-end">
                      <button
                        type="button"
                        onClick={() => handleFocusTimelineEvent(event.id)}
                        className="rounded-full bg-blue-600 px-3 py-1.5 text-xs font-bold text-white transition hover:bg-blue-500"
                      >
                        확인하기
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </article>

          <article className="hidden">
            <h3 className="text-xl font-semibold text-slate-900">시나리오 분포</h3>
            <div className="mt-4 grid min-h-0 flex-1 grid-cols-2 gap-3">
              {scenarioChartSegments.map((row) => (
                <div key={row.label} className="flex min-h-0 flex-col items-center justify-center rounded-2xl bg-slate-50 px-3 py-3">
                  <div
                    className="relative flex h-20 w-20 shrink-0 items-center justify-center rounded-full"
                    style={{ background: `conic-gradient(${row.color} 0% ${row.percent}%, #E2E8F0 ${row.percent}% 100%)` }}
                  >
                    <div className="flex h-12 w-12 items-center justify-center rounded-full bg-white shadow-sm">
                      <span className="text-sm font-black text-slate-900">{row.percent}%</span>
                    </div>
                  </div>
                  <div className="mt-3 w-full min-w-0 text-center">
                    <p className="truncate text-sm font-bold text-slate-700">{row.label}</p>
                    <p className="mt-0.5 text-xs font-black text-slate-500">{row.count}건</p>
                  </div>
                </div>
              ))}
            </div>
            <div className="hidden">
              <div className="relative flex h-40 w-40 items-center justify-center rounded-full" style={{ background: scenarioChartBackground }}>
                <div className="flex h-24 w-24 flex-col items-center justify-center rounded-full bg-white shadow-sm">
                  <span className="text-xs font-bold text-slate-500">전체</span>
                  <span className="text-2xl font-black text-slate-900">{scenarioTotal}건</span>
                </div>
              </div>
              <div className="grid w-full grid-cols-1 gap-2">
                {scenarioChartSegments.map((row) => (
                  <div key={row.label} className="flex items-center justify-between rounded-2xl bg-slate-50 px-3 py-2 text-sm">
                    <div className="flex min-w-0 items-center gap-2">
                      <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ backgroundColor: row.color }} />
                      <span className="truncate font-semibold text-slate-600">{row.label}</span>
                    </div>
                    <span className="shrink-0 font-black text-slate-900">{row.count}건</span>
                  </div>
                ))}
              </div>
            </div>
            <div className="hidden">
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
