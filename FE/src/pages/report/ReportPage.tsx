import { useEffect, useState } from 'react';

import {
  getDetectionLogs,
  getExamDashboard,
  getExamExaminees,
  type DetectionLogInfoResponse,
  type ExamDashboardResponse,
  type ExamExamineeInfoResponse,
  type ProctorMeResponse
} from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, SecondaryButton, StatusBadge } from '@shared/ui/admin-mock';

type ReportCandidateRow = {
  id: string;
  candidateId: string;
  name: string;
  statusLabel: string;
  statusTone: 'danger' | 'warning' | 'success' | 'muted';
  statusCount?: string;
  detectionCount: string;
};

type ExamReportPageData = {
  examLabel: string;
  examWindow: string;
  completedAt: string;
  stats: Array<{ label: string; value: number; tone: 'primary' | 'success' | 'danger' | 'warning' | 'muted' }>;
  candidates: ReportCandidateRow[];
};

export function ReportPage({
  exam,
  userName,
  userEmail,
  userOrganization,
  onBack,
  onOpenCandidateReport,
  onOpenDashboard,
  onOpenExamList,
  onLogout,
  onProfileRefresh
}: {
  exam: AppExam;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onBack: () => void;
  onOpenCandidateReport: (candidateId: string) => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
}) {
  const { data, isLoading, loadError, reload } = useExamReportPageData(exam);

  return (
    <AdminShell
      title="시험 종료 리포트"
      subtitle={exam.title}
      userName={userName}
      userEmail={userEmail}
      userOrganization={userOrganization}
      actions={<SecondaryButton onClick={onBack}>돌아가기</SecondaryButton>}
      onOpenDashboard={onOpenDashboard}
      onOpenExamList={onOpenExamList}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
    >
      {isLoading && !data ? (
        <EmptyState title="종료 리포트 데이터를 불러오는 중입니다." />
      ) : loadError && !data ? (
        <EmptyState title="종료 리포트 데이터를 불러오지 못했습니다.">
          <button type="button" onClick={reload} className="mt-5 rounded-xl bg-sky-600 px-5 py-3 text-sm font-bold text-white transition hover:bg-sky-500">
            다시 불러오기
          </button>
        </EmptyState>
      ) : data ? (
        <ReportContent data={data} exam={exam} onOpenCandidateReport={onOpenCandidateReport} />
      ) : (
        <EmptyState title="표시할 종료 리포트 데이터가 없습니다." />
      )}
    </AdminShell>
  );
}

function EmptyState({ title, children }: { title: string; children?: React.ReactNode }) {
  return (
    <section className="rounded-[2rem] border border-slate-200 bg-white p-8 text-center">
      <p className="text-2xl font-semibold text-slate-900">{title}</p>
      {children}
    </section>
  );
}

function ReportContent({
  data,
  exam,
  onOpenCandidateReport
}: {
  data: ExamReportPageData;
  exam: AppExam;
  onOpenCandidateReport: (candidateId: string) => void;
}) {
  return (
    <div className="space-y-6">
      <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
        <div className="flex flex-col gap-5 xl:flex-row xl:items-start xl:justify-between">
          <div>
            <div className="flex flex-wrap items-center gap-3">
              <h2 className="text-3xl font-semibold tracking-tight text-slate-900">{data.examLabel}</h2>
              <StatusBadge status={exam.status} />
            </div>
            <p className="mt-3 text-sm text-slate-500">{exam.date} / 응시자 {exam.applicants}명 / 감지 {exam.alerts}건</p>
          </div>
          <div className="flex flex-wrap gap-6 text-sm text-slate-500">
            <div>
              <p className="font-semibold text-slate-400">시험 시간</p>
              <p className="mt-1 text-lg font-semibold text-slate-800">{data.examWindow}</p>
            </div>
            <div>
              <p className="font-semibold text-slate-400">종료 시각</p>
              <p className="mt-1 text-lg font-semibold text-slate-800">{data.completedAt}</p>
            </div>
          </div>
        </div>

        <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-5">
          {data.stats.map((stat) => (
            <article key={stat.label} className="rounded-[1.5rem] border border-slate-200 bg-slate-50 px-5 py-4">
              <p className="text-sm font-semibold text-slate-500">{stat.label}</p>
              <p className={`mt-3 text-4xl font-semibold tracking-tight ${getStatToneClass(stat.tone)}`}>{stat.value}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
        <h3 className="text-xl font-semibold text-slate-900">응시자 현황</h3>
        <div className="mt-5 overflow-hidden rounded-[1.5rem] border border-slate-200">
          <div className="grid grid-cols-[0.6fr_1.4fr_1.4fr_0.9fr_0.8fr] bg-slate-50 px-5 py-4 text-sm font-semibold text-slate-500">
            <span>#</span><span>응시자</span><span>상태</span><span>감지</span><span>상세</span>
          </div>
          <div className="divide-y divide-slate-200">
            {data.candidates.length === 0 ? (
              <div className="bg-white px-5 py-10 text-center text-sm font-semibold text-slate-500">등록된 응시자가 없습니다.</div>
            ) : (
              data.candidates.map((candidate) => (
                <div key={candidate.candidateId} className="grid grid-cols-[0.6fr_1.4fr_1.4fr_0.9fr_0.8fr] items-center px-5 py-4 text-sm">
                  <span className="font-semibold text-slate-500">{candidate.id}</span>
                  <span className="font-semibold text-slate-900">{candidate.name}</span>
                  <span className={`font-semibold ${getStatusToneClass(candidate.statusTone)}`}>{candidate.statusLabel}{candidate.statusCount ? ` ${candidate.statusCount}` : ''}</span>
                  <span className="font-semibold text-slate-700">{candidate.detectionCount}</span>
                  <button type="button" onClick={() => onOpenCandidateReport(candidate.candidateId)} className="text-left font-semibold text-sky-600 transition hover:text-sky-500">보기</button>
                </div>
              ))
            )}
          </div>
        </div>
      </section>
    </div>
  );
}

function useExamReportPageData(exam: AppExam) {
  const [data, setData] = useState<ExamReportPageData | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      if (!/^\d+$/.test(exam.id)) {
        setData(null);
        return;
      }
      setIsLoading(true);
      try {
        const [dashboard, examinees, logs] = await Promise.all([
          getExamDashboard(exam.id),
          loadExamExaminees(exam.id),
          loadExamDetectionLogs(exam.id)
        ]);
        if (!cancelled) {
          setData(buildReportData(exam, dashboard, examinees, logs));
          setLoadError(false);
        }
      } catch {
        if (!cancelled) {
          setData(null);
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
  }, [exam, reloadKey]);

  return { data, isLoading, loadError, reload: () => setReloadKey((current) => current + 1) };
}

async function loadExamExaminees(examId: string) {
  const examinees: ExamExamineeInfoResponse[] = [];
  for (let page = 0; page < 20; page += 1) {
    const response = await getExamExaminees(examId, { page, size: 100 });
    examinees.push(...response.examinees);
    if (response.isLast || page + 1 >= response.totalPages) break;
  }
  return examinees;
}

async function loadExamDetectionLogs(examId: string) {
  const logs: DetectionLogInfoResponse[] = [];
  for (let page = 0; page < 20; page += 1) {
    const response = await getDetectionLogs({ examId, page, size: 100 });
    logs.push(...response.logs);
    if (response.isLast || response.last || page + 1 >= response.totalPages) break;
  }
  return logs;
}

function buildReportData(
  fallbackExam: AppExam,
  dashboard: ExamDashboardResponse,
  examinees: ExamExamineeInfoResponse[],
  logs: DetectionLogInfoResponse[]
): ExamReportPageData {
  const logsByExaminee = new Map<number, DetectionLogInfoResponse[]>();
  for (const log of logs) logsByExaminee.set(log.examineeId, [...(logsByExaminee.get(log.examineeId) ?? []), log]);

  return {
    examLabel: dashboard.exam.title || fallbackExam.title,
    examWindow: `${formatClock(dashboard.exam.scheduledStart, fallbackExam.time)} - ${formatClock(dashboard.exam.scheduledEnd, fallbackExam.endTime ?? '')}`,
    completedAt: formatClock(dashboard.exam.scheduledEnd, fallbackExam.endTime ?? '--:--'),
    stats: [
      { label: '전체 응시자', value: dashboard.examineeCounts.total, tone: 'primary' },
      { label: '정상 종료', value: dashboard.examineeCounts.completed, tone: 'success' },
      { label: '부정 확정', value: dashboard.detectionCounts.confirmed, tone: 'danger' },
      { label: '의심 행위', value: dashboard.detectionCounts.suspicious, tone: 'warning' },
      { label: '총 감지', value: dashboard.detectionCounts.total, tone: 'muted' }
    ],
    candidates: examinees.map((examinee, index) => mapCandidateRow(examinee, index, logsByExaminee.get(examinee.examineeId) ?? []))
  };
}

function mapCandidateRow(examinee: ExamExamineeInfoResponse, index: number, logs: DetectionLogInfoResponse[]): ReportCandidateRow {
  const confirmedCount = logs.filter((log) => log.verdict === true).length;
  const pendingCount = logs.filter((log) => log.verdict === null).length;
  const detectionCount = logs.length || examinee.detectionStats.cheating + examinee.detectionStats.suspicious;

  if (confirmedCount > 0) {
    return { id: String(index + 1).padStart(2, '0'), candidateId: String(examinee.examineeId), name: examinee.name, statusLabel: '부정 확정', statusTone: 'danger', statusCount: `${confirmedCount}건`, detectionCount: `${detectionCount}건` };
  }
  if (pendingCount > 0 || detectionCount > 0) {
    return { id: String(index + 1).padStart(2, '0'), candidateId: String(examinee.examineeId), name: examinee.name, statusLabel: '검토 필요', statusTone: 'warning', statusCount: `${pendingCount || detectionCount}건`, detectionCount: `${detectionCount}건` };
  }
  return { id: String(index + 1).padStart(2, '0'), candidateId: String(examinee.examineeId), name: examinee.name, statusLabel: '정상', statusTone: 'success', detectionCount: '0건' };
}

function getStatusToneClass(tone: ReportCandidateRow['statusTone']) {
  if (tone === 'danger') return 'text-rose-600';
  if (tone === 'warning') return 'text-amber-500';
  if (tone === 'success') return 'text-emerald-600';
  return 'text-slate-500';
}

function getStatToneClass(tone: ExamReportPageData['stats'][number]['tone']) {
  if (tone === 'danger') return 'text-rose-600';
  if (tone === 'warning') return 'text-amber-500';
  if (tone === 'success') return 'text-emerald-600';
  if (tone === 'muted') return 'text-slate-500';
  return 'text-sky-600';
}

function formatClock(iso: string, fallback: string) {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return fallback || '--:--';
  return new Intl.DateTimeFormat('ko-KR', { hour: '2-digit', minute: '2-digit', hour12: false }).format(date);
}
