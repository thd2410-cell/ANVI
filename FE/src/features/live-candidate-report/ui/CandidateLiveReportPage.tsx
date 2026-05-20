import { useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import type { AppExam } from '@shared/types/admin-mock';
import { LuActivity, LuCircleCheck, LuClipboardList, LuClock3, LuShieldAlert } from 'react-icons/lu';
import { AnimatedNumberText } from '@shared/ui/AnimatedNumberText';
import { ImagePreviewModal } from '@shared/ui/ImagePreviewModal';

import type { CandidateLiveReport, CandidateReportStat, CandidateScenarioRow, CandidateSummaryRow, CandidateTimelineItem } from '../model/types';

type TimelineVerdict = 'false-positive' | 'confirmed';
const TIMELINE_ACTIONS = ['오탐 처리', '부정 확정'];

function toTimelineVerdict(verdict: boolean | null | undefined): TimelineVerdict | null {
  if (verdict === true) return 'confirmed';
  if (verdict === false) return 'false-positive';
  return null;
}

export function CandidateLiveReportPage({
  exam,
  candidateReport,
  onUpdateVerdict,
  showStatusBadges = true
}: {
  exam: AppExam;
  candidateReport: CandidateLiveReport | null;
  onUpdateVerdict?: (logId: number, verdict: boolean) => Promise<void> | void;
  showStatusBadges?: boolean;
}) {
  const timelineItemRefs = useRef<Record<string, HTMLDivElement | null>>({});
  const timelineListRef = useRef<HTMLDivElement>(null);
  const [timelineVerdicts, setTimelineVerdicts] = useState<Record<string, TimelineVerdict>>({});
  const [updatingTimelineItemId, setUpdatingTimelineItemId] = useState<string | null>(null);
  const [pendingVerdictChange, setPendingVerdictChange] = useState<{ item: CandidateTimelineItem; action: string } | null>(null);
  const [previewImage, setPreviewImage] = useState<{ imageUrl: string; alt: string } | null>(null);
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

  const getConfidenceToneClass = (confidenceText: string) => {
    const confidence = Number(confidenceText.match(/(\d+(?:\.\d+)?)%/)?.[1] ?? Number.NaN);
    if (!Number.isFinite(confidence)) {
      return 'bg-slate-100 text-slate-600 ring-slate-200';
    }

    if (confidence >= 90) {
      return 'bg-rose-50 text-rose-700 ring-rose-100';
    }

    if (confidence >= 75) {
      return 'bg-amber-50 text-amber-700 ring-amber-100';
    }

    return 'bg-emerald-50 text-emerald-700 ring-emerald-100';
  };

  const getOrderedActions = (actions: string[]) => [...actions].sort((action) => (action.includes('오탐') ? -1 : 1));
  const getActionButtonClass = (action: string) => {
    if (action.includes('오탐')) {
      return 'border-slate-200 bg-slate-100 text-slate-700 hover:bg-slate-200';
    }

    if (action.includes('부정')) {
      return 'border-rose-200 bg-rose-50 text-rose-700 hover:bg-rose-100';
    }

    return 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50';
  };
  const getVerdictBadge = (verdict: TimelineVerdict) =>
    verdict === 'false-positive'
      ? { label: '오탐', className: 'border-slate-200 bg-slate-100 text-slate-700' }
      : { label: '부정', className: 'border-rose-200 bg-rose-50 text-rose-700' };
  const handleResolveTimelineItem = async (item: CandidateTimelineItem, action: string) => {
    const nextVerdict: TimelineVerdict = action.includes('오탐') ? 'false-positive' : 'confirmed';
    const previousVerdict = timelineVerdicts[item.id];

    setTimelineVerdicts((current) => ({
      ...current,
      [item.id]: nextVerdict
    }));
    setUpdatingTimelineItemId(item.id);

    try {
      if (item.logId !== undefined && onUpdateVerdict) {
        await onUpdateVerdict(item.logId, nextVerdict === 'confirmed');
      }
    } catch (error) {
      setTimelineVerdicts((current) => {
        const next = { ...current };
        if (previousVerdict) {
          next[item.id] = previousVerdict;
        } else {
          delete next[item.id];
        }
        return next;
      });
      throw error;
    } finally {
      setUpdatingTimelineItemId(null);
    }
  };
  const handleConfirmVerdictChange = async () => {
    if (!pendingVerdictChange) {
      return;
    }

    const { item, action } = pendingVerdictChange;
    setPendingVerdictChange(null);
    await handleResolveTimelineItem(item, action);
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
      .filter((item) => !(timelineVerdicts[item.id] ?? toTimelineVerdict(item.verdict)))
      .map((item) => ({
        ...item,
        confidence: Number(item.confidenceText.match(/(\d+)%/)?.[1] ?? 0)
      }))
      .sort((left, right) => right.confidence - left.confidence) ?? [];
  const handleFocusTimelineEvent = (eventId: string) => {
    timelineItemRefs.current[eventId]?.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'start' });
  };

  const liveStatusBadgeClass =
    candidateReport?.liveStatusTone === 'connected'
      ? 'bg-emerald-50 text-emerald-700'
      : 'bg-slate-100 text-slate-600';

  if (!candidateReport) {
    return (
      <section className="rounded-[2rem] border border-slate-200 bg-white p-8">
        <p className="text-base font-semibold text-slate-900">응시자 리포트 없음</p>
        <p className="mt-2 text-2xl font-semibold text-slate-900">선택한 응시자의 리포트 데이터가 없습니다.</p>
        <p className="mt-4 text-base leading-7 text-slate-600">응시자 현황에서 실제 응시자를 선택해 주세요.</p>
      </section>
    );
  }

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-3">
      <span className="sr-only">{examTitle}</span>
      <section className="rounded-[1.5rem] border border-slate-200 bg-white p-4">
        <div className="flex flex-col gap-3 xl:flex-row xl:items-start xl:justify-between">
          <div className="flex items-start gap-4">
            <div className="flex h-16 w-16 items-center justify-center rounded-full bg-sky-50 text-2xl font-bold text-sky-700">
              {candidateReport.candidateBadge}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-3">
                <h2 className="text-3xl font-black tracking-tight text-slate-900">{candidateReport.candidateName}</h2>
                {showStatusBadges ? <span className={`rounded-full px-3 py-1 text-base font-bold ${liveStatusBadgeClass}`}>{candidateReport.liveStatus}</span> : null}
              </div>
              <p className="mt-2 text-base font-semibold text-slate-500">
                {candidateReport.examLabel} · {candidateReport.examWindow}
              </p>
            </div>
          </div>
          {showStatusBadges ? (
            <div className="flex flex-wrap gap-2">
              {candidateReport.incidentBadges.map((badge) => (
                <span key={badge} className="rounded-full bg-amber-50 px-3 py-1 text-base font-bold text-amber-700">
                  <AnimatedNumberText value={badge} />
                </span>
              ))}
            </div>
          ) : null}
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
                    <p className="truncate text-base font-semibold text-slate-500">{stat.label}</p>
                    <p className={`mt-1 text-3xl font-bold tracking-tight ${tone.valueColor}`}>
                      <AnimatedNumberText value={stat.value} />
                    </p>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      </section>

      <section className="flex min-h-0 flex-1">
        <article className="flex min-h-0 flex-1 flex-col overflow-hidden rounded-[1.5rem] border border-slate-200 bg-white p-4">
          <div className="flex shrink-0 flex-col gap-4 md:flex-row md:items-center md:justify-between">
            <div>
              <h3 className="text-2xl font-black text-slate-900">감지 타임라인</h3>
            </div>
            <div className="hidden">
              <span className="rounded-full bg-sky-50 px-3 py-1 text-sky-700">전체</span>
              <span className="rounded-full bg-slate-100 px-3 py-1 text-slate-500">부정</span>
              <span className="rounded-full bg-slate-100 px-3 py-1 text-slate-500">의심</span>
            </div>
          </div>

          <div
            ref={timelineListRef}
            className="relative mt-4 flex min-h-0 flex-1 items-stretch scroll-smooth gap-4 overflow-x-auto pb-2 pl-6 pr-4 pt-12 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
            onWheel={(event) => {
              const container = timelineListRef.current;
              if (!container || Math.abs(event.deltaX) > Math.abs(event.deltaY)) {
                return;
              }

              event.preventDefault();
              container.scrollBy({ left: event.deltaY, behavior: 'smooth' });
            }}
          >
            {candidateReport.timeline.length === 0 ? (
              <div className="flex min-w-full flex-1 items-center justify-center rounded-[1.5rem] border border-dashed border-slate-200 bg-slate-50 px-6 text-center">
                <p className="text-2xl font-black text-slate-900">감지로그가 없습니다</p>
              </div>
            ) : null}
            <AnimatePresence initial={false}>
              {candidateReport.timeline.map((item) => {
                const tone = timelineToneMap[item.tone];
                const verdict = timelineVerdicts[item.id] ?? toTimelineVerdict(item.verdict);
                const verdictBadge = verdict ? getVerdictBadge(verdict) : null;
                const isUpdating = updatingTimelineItemId === item.id;

                return (
                  <motion.div
                    key={item.id}
                    layout
                    initial={{ opacity: 0, x: 32, scale: 0.97 }}
                    animate={{ opacity: 1, x: 0, scale: 1 }}
                    exit={{ opacity: 0, x: -24, scale: 0.97 }}
                    transition={{ duration: 0.26, ease: 'easeOut', layout: { duration: 0.3, ease: 'easeOut' } }}
                    ref={(node) => {
                      timelineItemRefs.current[item.id] = node;
                    }}
                    className="relative flex h-full w-[24rem] shrink-0 flex-col"
                  >
                  <span className={`absolute -top-[35px] left-0 z-10 h-3.5 w-3.5 rounded-full border-2 border-white ${tone.dot} shadow-sm`} />
                  <span className="absolute -top-[2.75rem] left-5 z-10 whitespace-nowrap text-base font-bold text-slate-500">{item.time}</span>
                  <div className={`relative flex h-full min-h-0 flex-col overflow-hidden rounded-[1.5rem] border p-4 ${tone.card}`}>
                    {verdictBadge ? (
                      <span className={`absolute right-4 top-4 rounded-full border px-3 py-1 text-base font-black ${verdictBadge.className}`}>
                        {verdictBadge.label}
                      </span>
                    ) : null}
                    <div className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
                      <div className="min-w-0 flex-1 pr-14">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className={`rounded-full px-2.5 py-1 text-base font-bold ${tone.badge}`}>{item.category}</span>
                        </div>
                        <h4 className="mt-1.5 text-xl font-black text-slate-900">{item.title}</h4>
                        <p className="mt-2 min-h-[4.5rem] text-base font-semibold leading-6 text-slate-600">{item.description}</p>
                        <p className={`mt-1 inline-flex rounded-full px-3 py-1 text-base font-bold ring-1 ${getConfidenceToneClass(item.confidenceText)}`}>
                          <AnimatedNumberText value={item.confidenceText} />
                        </p>
                      </div>
                      <div className="hidden">
                        {getOrderedActions(item.actions).map((action) => (
                          <button
                            key={action}
                            type="button"
                            className={`rounded-full border px-4 py-2 text-base font-semibold transition ${getActionButtonClass(action)}`}
                          >
                            {action}
                          </button>
                        ))}
                      </div>
                    </div>

                    <div className="mt-2 flex min-h-0 flex-1 flex-col gap-3">
                      <div className="flex min-h-10 flex-wrap justify-end gap-2">
                        {item.logId !== undefined ? (
                          <>
                          {getOrderedActions(TIMELINE_ACTIONS).map((action) => {
                            const actionVerdict: TimelineVerdict = action.includes('오탐') ? 'false-positive' : 'confirmed';

                            return (
                            <button
                              key={action}
                              type="button"
                              onClick={() => {
                                if (verdict) {
                                  setPendingVerdictChange({ item, action });
                                  return;
                                }

                                void handleResolveTimelineItem(item, action);
                              }}
                              disabled={isUpdating || verdict === actionVerdict}
                              className={`rounded-full border px-4 py-2 text-base font-bold transition disabled:cursor-not-allowed disabled:opacity-55 ${getActionButtonClass(action)}`}
                            >
                              {action}
                            </button>
                            );
                          })}
                          </>
                        ) : null}
                      </div>
                      {item.imageUrl ? (
                        <button
                          type="button"
                          onClick={() => setPreviewImage({ imageUrl: item.imageUrl!, alt: `${item.title} 감지 이미지` })}
                          className="flex min-h-[12rem] w-full flex-1 cursor-zoom-in items-center justify-center overflow-hidden rounded-2xl border border-dashed border-slate-300 bg-slate-100 text-base font-semibold text-slate-400"
                          aria-label={`${item.title} 감지 이미지 크게 보기`}
                        >
                          <img src={item.imageUrl} alt={`${item.title} 감지 이미지`} className="h-full w-full object-cover" loading="lazy" />
                        </button>
                      ) : (
                        <div className="flex min-h-[12rem] w-full flex-1 items-center justify-center overflow-hidden rounded-2xl border border-dashed border-slate-300 bg-slate-100 text-base font-semibold text-slate-400">이미지 없음</div>
                      )}
                    </div>
                  </div>
                  </motion.div>
                );
              })}
            </AnimatePresence>
            {candidateReport.timeline.length > 0 ? (
              <div
                className="pointer-events-none absolute left-6 top-5 h-px bg-slate-200"
                style={{ width: `calc(${candidateReport.timeline.length} * 24rem + ${Math.max(candidateReport.timeline.length - 1, 0)} * 1rem)` }}
              />
            ) : null}
          </div>
        </article>

        <div className="hidden">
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
                      <span className="text-base font-bold text-slate-600">{row.label}</span>
                    </div>
                    <span className={`text-lg font-black ${tone.value}`}>
                      <AnimatedNumberText value={row.value} />
                    </span>
                  </div>
                );
              })}
            </div>
          </article>

          <article className="flex min-h-0 flex-1 flex-col rounded-[1.5rem] border border-slate-200 bg-white p-3">
            <div className="shrink-0">
              <h3 className="text-lg font-semibold text-slate-900">미확인 이벤트</h3>
            </div>
            <div className="mt-2 min-h-0 flex-1 scroll-smooth space-y-1 overflow-y-auto pr-1 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
              {unconfirmedEvents.map((event) => {
                const tone = timelineToneMap[event.tone];

                return (
                  <button
                    key={event.id}
                    type="button"
                    onClick={() => handleFocusTimelineEvent(event.id)}
                    className="w-full rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-left transition hover:bg-slate-100"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2">
                          <span className={`h-1.5 w-1.5 shrink-0 rounded-full ${tone.dot}`} />
                          <p className="truncate text-sm font-bold text-slate-900">{event.title}</p>
                        </div>
                        <p className="mt-0.5 truncate text-[10px] font-semibold text-slate-500">{event.time} · {event.category}</p>
                      </div>
                      <span className={`shrink-0 rounded-full px-1.5 py-0.5 text-[10px] font-black ring-1 ${getConfidenceToneClass(`${event.confidence}%`)}`}>
                        <AnimatedNumberText value={`${event.confidence}%`} />
                      </span>
                    </div>
                    <div className="hidden">
                      <button
                        type="button"
                        onClick={() => handleFocusTimelineEvent(event.id)}
                        className="rounded-full bg-blue-600 px-2 py-0.5 text-[10px] font-bold text-white transition hover:bg-blue-500"
                      >
                        확인하기
                      </button>
                    </div>
                  </button>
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
                      <span className="text-base font-black text-slate-900"><AnimatedNumberText value={`${row.percent}%`} /></span>
                    </div>
                  </div>
                  <div className="mt-3 w-full min-w-0 text-center">
                    <p className="truncate text-base font-bold text-slate-700">{row.label}</p>
                    <p className="mt-0.5 text-sm font-black text-slate-500"><AnimatedNumberText value={row.count} />건</p>
                  </div>
                </div>
              ))}
            </div>
            <div className="hidden">
              <div className="relative flex h-40 w-40 items-center justify-center rounded-full" style={{ background: scenarioChartBackground }}>
                <div className="flex h-24 w-24 flex-col items-center justify-center rounded-full bg-white shadow-sm">
                  <span className="text-sm font-bold text-slate-500">전체</span>
                  <span className="text-2xl font-black text-slate-900"><AnimatedNumberText value={scenarioTotal} />건</span>
                </div>
              </div>
              <div className="grid w-full grid-cols-1 gap-2">
                {scenarioChartSegments.map((row) => (
                  <div key={row.label} className="flex items-center justify-between rounded-2xl bg-slate-50 px-3 py-2 text-sm">
                    <div className="flex min-w-0 items-center gap-2">
                      <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ backgroundColor: row.color }} />
                      <span className="truncate font-semibold text-slate-600">{row.label}</span>
                    </div>
                    <span className="shrink-0 font-black text-slate-900"><AnimatedNumberText value={row.count} />건</span>
                  </div>
                ))}
              </div>
            </div>
            <div className="hidden">
              {candidateReport.scenarioDistribution.map((row) => (
                <div key={row.label}>
                  <div className="flex items-center justify-between text-sm">
                    <span className="font-semibold text-slate-600">{row.label}</span>
                    <span className="font-semibold text-slate-900"><AnimatedNumberText value={row.count} />건</span>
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

      {pendingVerdictChange ? (
        <div className="fixed inset-0 z-[80] flex items-center justify-center bg-slate-950/55 px-6 py-8">
          <div className="w-full max-w-md overflow-hidden rounded-[1.5rem] bg-white shadow-[0_30px_90px_rgba(15,23,42,0.24)]">
            <div className="border-b border-slate-100 px-6 py-5">
              <p className="text-base font-bold text-blue-600">판단 변경</p>
              <h3 className="mt-1 text-xl font-black text-slate-950">{pendingVerdictChange.action}로 변경하시겠습니까?</h3>
              <p className="mt-2 text-base font-semibold leading-6 text-slate-500">
                {pendingVerdictChange.item.title} 감지 이벤트의 처리 상태가 변경됩니다.
              </p>
            </div>
            <div className="flex justify-end gap-3 px-6 py-5">
              <button
                type="button"
                onClick={() => setPendingVerdictChange(null)}
                className="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-base font-black text-slate-700 transition hover:bg-slate-50"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void handleConfirmVerdictChange()}
                className="rounded-xl bg-blue-600 px-4 py-2.5 text-base font-black text-white transition hover:bg-blue-700"
              >
                확인
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {previewImage ? <ImagePreviewModal imageUrl={previewImage.imageUrl} alt={previewImage.alt} onClose={() => setPreviewImage(null)} /> : null}
    </div>
  );
}
