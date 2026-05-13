import { useEffect, useState } from 'react';

import {
  getDetectionLogs,
  getExamineeDashboard,
  getExamineeDetail,
  type DetectionLogInfoResponse,
  type ExamineeDashboardResponse,
  type ExamineeDetailResponse,
  type ProctorMeResponse
} from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav } from '@shared/ui/admin-mock';

type CandidateFinalReport = {
  examLabel: string;
  examWindow: string;
  candidateName: string;
  candidateBadge: string;
  finalVerdict: string;
  confirmedCount: number;
  pendingCount: number;
  falsePositiveCount: number;
  events: Array<{
    id: string;
    time: string;
    scenario: string;
    type: string;
    confidence: string;
    resolution: 'confirmed' | 'pending' | 'false-positive';
  }>;
  infoRows: Array<{ label: string; value: string }>;
};

type CandidateFinalReportPageProps = {
  exam: AppExam;
  candidateId: string;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBackToHistory?: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
};

export function CandidateFinalReportPage({
  exam,
  candidateId,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onBackToHistory,
  onOpenDashboard,
  onOpenExamList
}: CandidateFinalReportPageProps) {
  const { report, isLoading, loadError, reload } = useCandidateFinalReport(exam, candidateId);

  return (
    <main className="min-h-screen bg-[#f5f8ff] text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />
      <div className="mx-auto mt-8 max-w-[1360px] px-6">
        <button type="button" onClick={onBackToHistory} className="text-sm font-semibold text-blue-600 transition hover:text-blue-500">
          종료 시험 리포트로
        </button>

        {isLoading && !report ? (
          <Panel title="개별 감독 리포트" message="응시자 리포트 데이터를 불러오는 중입니다." />
        ) : loadError && !report ? (
          <Panel title="개별 감독 리포트" message="응시자 리포트 데이터를 불러오지 못했습니다.">
            <button type="button" onClick={reload} className="mt-5 rounded-xl bg-sky-600 px-5 py-3 text-sm font-bold text-white transition hover:bg-sky-500">
              다시 불러오기
            </button>
          </Panel>
        ) : report ? (
          <ReportContent report={report} />
        ) : (
          <Panel title="개별 감독 리포트" message="표시할 응시자 리포트 데이터가 없습니다." />
        )}
      </div>
    </main>
  );
}

function Panel({ title, message, children }: { title: string; message: string; children?: React.ReactNode }) {
  return (
    <section className="mt-5 rounded-[1.8rem] border border-slate-200 bg-white p-8 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
      <h1 className="text-3xl font-black tracking-tight">{title}</h1>
      <p className="mt-2 text-sm font-semibold text-slate-500">{message}</p>
      {children}
    </section>
  );
}

function ReportContent({ report }: { report: CandidateFinalReport }) {
  return (
    <div>
      <section className="mt-5 flex items-start gap-4">
        <div className="flex h-16 w-16 items-center justify-center rounded-full bg-blue-50 text-2xl font-black text-blue-600">
          {report.candidateBadge}
        </div>
        <div>
          <h1 className="text-3xl font-black tracking-tight">{report.candidateName} 개별 감독 리포트</h1>
          <p className="mt-2 text-sm font-semibold text-slate-500">{report.examLabel} / {report.examWindow}</p>
        </div>
      </section>

      <section className="mt-6 grid gap-4 md:grid-cols-4">
        <SummaryCard label="최종 판정" value={report.finalVerdict} tone={report.finalVerdict.includes('확정') ? 'danger' : undefined} />
        <SummaryCard label="부정 확정" value={`${report.confirmedCount}건`} tone="danger" />
        <SummaryCard label="미처리" value={`${report.pendingCount}건`} tone="warning" />
        <SummaryCard label="오탐 처리" value={`${report.falsePositiveCount}건`} />
      </section>

      <section className="mt-6 rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
        <h2 className="text-xl font-black">응시 정보</h2>
        <div className="mt-5 grid gap-x-8 gap-y-4 md:grid-cols-2">
          {report.infoRows.map((row) => (
            <div key={row.label} className="flex items-center justify-between border-b border-slate-100 pb-3 text-sm">
              <span className="font-bold text-slate-500">{row.label}</span>
              <span className="font-bold text-slate-900">{row.value}</span>
            </div>
          ))}
        </div>
      </section>

      <section className="mt-6 rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
        <h2 className="text-xl font-black">감지 이벤트 상세</h2>
        {report.events.length === 0 ? (
          <div className="mt-5 flex min-h-48 items-center justify-center rounded-2xl bg-slate-50 text-sm font-bold text-slate-500">감지된 이벤트가 없습니다.</div>
        ) : (
          <div className="mt-5 overflow-x-auto">
            <table className="min-w-full text-left text-sm">
              <thead className="text-slate-500">
                <tr>
                  <th className="px-4 py-3">시간</th>
                  <th className="px-4 py-3">시나리오</th>
                  <th className="px-4 py-3">유형</th>
                  <th className="px-4 py-3">신뢰도</th>
                  <th className="px-4 py-3">처리</th>
                </tr>
              </thead>
              <tbody>
                {report.events.map((event) => (
                  <tr key={event.id} className="border-t border-slate-100 font-semibold text-slate-700">
                    <td className="px-4 py-3">{event.time}</td>
                    <td className="px-4 py-3">{event.scenario}</td>
                    <td className="px-4 py-3">{event.type}</td>
                    <td className="px-4 py-3">{event.confidence}</td>
                    <td className="px-4 py-3">{getResolutionLabel(event.resolution)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

function SummaryCard({ label, value, tone }: { label: string; value: string; tone?: 'danger' | 'warning' }) {
  const color = tone === 'danger' ? 'text-rose-600' : tone === 'warning' ? 'text-amber-600' : 'text-slate-900';
  return (
    <article className="rounded-[1.4rem] border border-slate-200 bg-white px-5 py-4 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
      <p className="text-sm font-extrabold text-slate-500">{label}</p>
      <p className={`mt-3 text-2xl font-black ${color}`}>{value}</p>
    </article>
  );
}

function useCandidateFinalReport(exam: AppExam, candidateId: string) {
  const [report, setReport] = useState<CandidateFinalReport | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      if (!/^\d+$/.test(candidateId)) {
        setReport(null);
        return;
      }

      setIsLoading(true);
      try {
        const [dashboard, detail, logs] = await Promise.all([
          getExamineeDashboard(candidateId),
          getExamineeDetail(candidateId),
          loadDetectionLogs(candidateId)
        ]);

        if (!cancelled) {
          setReport(buildReport(exam, dashboard, detail, logs));
          setLoadError(false);
        }
      } catch {
        if (!cancelled) {
          setReport(null);
          setLoadError(true);
        }
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, [candidateId, exam, reloadKey]);

  return { report, isLoading, loadError, reload: () => setReloadKey((current) => current + 1) };
}

async function loadDetectionLogs(examineeId: string) {
  const logs: DetectionLogInfoResponse[] = [];
  for (let page = 0; page < 20; page += 1) {
    const response = await getDetectionLogs({ examineeId, page, size: 100 });
    logs.push(...response.logs);
    if (response.isLast || response.last || page + 1 >= response.totalPages) break;
  }
  return logs;
}

function buildReport(
  fallbackExam: AppExam,
  dashboard: ExamineeDashboardResponse,
  detail: ExamineeDetailResponse,
  logs: DetectionLogInfoResponse[]
): CandidateFinalReport {
  const confirmedCount = logs.filter((log) => log.verdict === true).length;
  const falsePositiveCount = logs.filter((log) => log.verdict === false).length;
  const pendingCount = logs.filter((log) => log.verdict === null).length;

  return {
    examLabel: dashboard.exam.title || fallbackExam.title,
    examWindow: `${formatClock(dashboard.exam.scheduledStart, fallbackExam.time)} ~ ${formatClock(dashboard.exam.scheduledEnd, fallbackExam.endTime ?? '')}`,
    candidateName: detail.name || dashboard.examinee.name,
    candidateBadge: (detail.name || dashboard.examinee.name).slice(0, 1) || '?',
    finalVerdict: confirmedCount > 0 ? '부정행위 확정' : pendingCount > 0 ? '검토 필요' : '정상 종료',
    confirmedCount,
    pendingCount,
    falsePositiveCount,
    infoRows: [
      { label: '응시자', value: detail.name || dashboard.examinee.name },
      { label: '이메일', value: detail.email || '-' },
      { label: '시험명', value: dashboard.exam.title || fallbackExam.title },
      { label: '시험 시간', value: `${formatClock(dashboard.exam.scheduledStart, fallbackExam.time)} ~ ${formatClock(dashboard.exam.scheduledEnd, fallbackExam.endTime ?? '')}` },
      { label: '현재 상태', value: formatStatus(detail.currentStatus || dashboard.examinee.currentStatus) },
      { label: '총 감지', value: `${logs.length}건` },
      { label: '사전점검', value: detail.precheck?.allPassed ? '통과' : '미통과/미완료' }
    ],
    events: logs
      .map((log) => ({
        id: `log-${log.logId}`,
        time: formatClock(log.detectedAt, '--:--'),
        scenario: log.vlmScenario || '감지 이벤트',
        type: log.detectionType === 'CHEATING' ? '부정행위' : '의심행동',
        confidence: formatConfidence(log.confidence),
        resolution: log.verdict === true ? 'confirmed' as const : log.verdict === false ? 'false-positive' as const : 'pending' as const,
        sortTime: new Date(log.detectedAt).getTime()
      }))
      .sort((left, right) => right.sortTime - left.sortTime)
      .map(({ sortTime: _sortTime, ...event }) => event)
  };
}

function getResolutionLabel(resolution: CandidateFinalReport['events'][number]['resolution']) {
  if (resolution === 'confirmed') return '확정';
  if (resolution === 'false-positive') return '오탐';
  return '미처리';
}

function formatStatus(status: string) {
  const normalized = status.toUpperCase();
  if (normalized.includes('CONNECTED') || normalized.includes('TKR_CON')) return '접속중';
  if (normalized.includes('DISCONNECTED') || normalized.includes('TKR_DIS')) return '연결 끊김';
  if (normalized.includes('COMPLETED') || normalized.includes('TKR_CMP')) return '완료';
  if (normalized.includes('ABSENT') || normalized.includes('TKR_ABS')) return '결시';
  return '대기';
}

function formatConfidence(confidence: number | string | null) {
  if (confidence === null || confidence === undefined) return '-';
  const numericConfidence = typeof confidence === 'number' ? confidence : Number(confidence);
  if (!Number.isFinite(numericConfidence)) return '-';
  const percent = numericConfidence <= 1 ? numericConfidence * 100 : numericConfidence;
  return `${Math.round(percent)}%`;
}

function formatClock(iso: string | null | undefined, fallback: string) {
  const date = new Date(String(iso ?? ''));
  if (Number.isNaN(date.getTime())) return fallback;
  return new Intl.DateTimeFormat('ko-KR', { hour: '2-digit', minute: '2-digit', hour12: false }).format(date);
}
