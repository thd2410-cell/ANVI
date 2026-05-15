import { useCallback, useEffect, useRef, useState } from 'react';

import {
  getDetectionLogDetail,
  getDetectionLogs,
  getExamineeDashboard,
  getExamineeDetail,
  getExamineeStatusHistory,
  subscribeExamEvents,
  updateDetectionLogVerdict,
  type DetectionLogDetailResponse,
  type DetectionLogInfoResponse,
  type ExamineeDashboardResponse,
  type ExamineeDetailResponse,
  type ExamineeStatusHistoryResponse
} from '@shared/api';
import { getVlmDisplayContent } from '@shared/utils/vlm';
import type { AppExam } from '@shared/types/admin-mock';

import type { CandidateLiveReport, CandidateScenarioRow, CandidateTimelineItem } from './types';

const LIVE_REFRESH_DELAY_MS = 350;
const DETECTION_LOG_PAGE_SIZE = 100;

export function useCandidateLiveReport(exam: AppExam | null | undefined, candidateId?: string, options?: { mockTimeline?: boolean }) {
  const [candidateReport, setCandidateReport] = useState<CandidateLiveReport | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState(false);
  const refreshTimerRef = useRef<number | null>(null);
  const mockTimeline = options?.mockTimeline ?? false;

  const clearRefreshTimer = useCallback(() => {
    if (refreshTimerRef.current !== null) {
      window.clearTimeout(refreshTimerRef.current);
      refreshTimerRef.current = null;
    }
  }, []);

  const refreshReport = useCallback(async () => {
    if (!exam || !candidateId || !/^\d+$/.test(candidateId)) {
      setCandidateReport(null);
      setLoadError(false);
      setIsLoading(false);
      return;
    }

    setIsLoading(true);
    try {
      const [dashboard, detail, statusHistory, detectionLogs] = await Promise.all([
        getExamineeDashboard(candidateId),
        getExamineeDetail(candidateId),
        getExamineeStatusHistory(candidateId),
        getDetectionLogs({ examineeId: candidateId, page: 0, size: DETECTION_LOG_PAGE_SIZE })
      ]);

      const detectionDetailByLogId = await loadDetectionLogDetailMap(detectionLogs.logs);

      setCandidateReport(buildCandidateLiveReport(dashboard, detail, statusHistory, detectionLogs.logs, detectionDetailByLogId, exam, mockTimeline));
      setLoadError(false);
    } catch {
      setCandidateReport(null);
      setLoadError(true);
    } finally {
      setIsLoading(false);
    }
  }, [candidateId, exam, mockTimeline]);

  const scheduleRefresh = useCallback(() => {
    clearRefreshTimer();
    refreshTimerRef.current = window.setTimeout(() => {
      void refreshReport();
    }, LIVE_REFRESH_DELAY_MS);
  }, [clearRefreshTimer, refreshReport]);

  useEffect(() => {
    void refreshReport();
  }, [refreshReport]);

  useEffect(() => {
    if (!exam?.id || !candidateId || !/^\d+$/.test(exam.id)) {
      return;
    }

    const unsubscribe = subscribeExamEvents(exam.id, {
      onEvent: (event) => {
        const eventExamineeId = event.data.examineeId;
        if (eventExamineeId === undefined || String(eventExamineeId) === candidateId) {
          scheduleRefresh();
        }
      },
      onError: () => setLoadError(true)
    });

    return () => {
      clearRefreshTimer();
      unsubscribe();
    };
  }, [candidateId, clearRefreshTimer, exam?.id, scheduleRefresh]);

  const setVerdict = useCallback(
    async (logId: number, verdict: boolean) => {
      await updateDetectionLogVerdict(logId, verdict);
      await refreshReport();
    },
    [refreshReport]
  );

  return { candidateReport, isLoading, loadError, refreshReport, setVerdict };
}

async function loadDetectionLogDetailMap(detectionLogs: DetectionLogInfoResponse[]) {
  const logsNeedingDetail = detectionLogs.filter((log) => !log.vlmResult);
  const results = await Promise.allSettled(logsNeedingDetail.map(async (log) => [log.logId, await getDetectionLogDetail(log.logId)] as const));
  const detailByLogId = new Map<number, DetectionLogDetailResponse>();

  results.forEach((result) => {
    if (result.status === 'fulfilled') {
      detailByLogId.set(result.value[0], result.value[1]);
    }
  });

  return detailByLogId;
}

function buildCandidateLiveReport(
  dashboard: ExamineeDashboardResponse,
  detail: ExamineeDetailResponse,
  statusHistory: ExamineeStatusHistoryResponse,
  detectionLogs: DetectionLogInfoResponse[],
  detectionDetailByLogId: Map<number, DetectionLogDetailResponse>,
  fallbackExam: AppExam,
  mockTimeline = false
): CandidateLiveReport {
  const cheatingCount = dashboard.detectionStats.byType.cheating;
  const suspiciousCount = dashboard.detectionStats.byType.suspicious;
  const totalCount = dashboard.detectionStats.total;
  const statusLabel = formatExamineeStatus(detail.currentStatus || dashboard.examinee.currentStatus, dashboard.examinee.deviceConnectionStatus);
  const disconnectedCount = statusHistory.statusHistory.filter((item) => {
    const normalized = normalizeStatusCode(item.code);
    return normalized.includes('DISCONNECTED') || normalized.includes('TKR_DIS');
  }).length;

  const timeline = detectionLogs
    .map((log) => mapTimelineItem(log, detectionDetailByLogId.get(log.logId)))
    .sort((left, right) => right.sortTime - left.sortTime)
    .map(({ sortTime: _sortTime, ...item }) => item);

  return {
    candidateId: String(dashboard.examinee.examineeId),
    candidateName: detail.name || dashboard.examinee.name,
    candidateBadge: getCandidateBadge(detail.name || dashboard.examinee.name),
    examLabel: dashboard.exam.title || fallbackExam.title,
    examWindow: `${formatDateTime(dashboard.exam.scheduledStart, fallbackExam.time)} - ${formatClock(dashboard.exam.scheduledEnd, fallbackExam.endTime ?? '')}`,
    liveStatus: statusLabel,
    incidentBadges: buildIncidentBadges(cheatingCount, suspiciousCount, statusLabel, disconnectedCount),
    stats: [
      { label: '접속 시간', value: formatClock(dashboard.examinee.connectedAt, '-'), tone: 'primary' },
      { label: '감독 시간', value: formatDurationFrom(dashboard.examinee.connectedAt ?? dashboard.exam.scheduledStart), tone: 'primary' },
      { label: '총 감지', value: `${totalCount}건`, tone: totalCount > 0 ? 'danger' : 'success' },
      { label: '연결 상태', value: statusLabel, tone: statusLabel.includes('끊김') ? 'danger' : 'success' }
    ],
    timeline: timeline.length === 0 && mockTimeline ? [buildMockTimelineItem()] : timeline,
    processingSummary: [
      { label: '전체 감지', value: `${totalCount}건` },
      { label: '부정 확정', value: `${dashboard.detectionStats.byVerdict.confirmed}건`, tone: 'danger' },
      { label: '오탐 처리', value: `${dashboard.detectionStats.byVerdict.falsePositive}건`, tone: 'muted' },
      { label: '미처리', value: `${dashboard.detectionStats.byVerdict.pending}건`, tone: 'warning' }
    ],
    scenarioDistribution: buildScenarioDistribution(dashboard.detectionStats.byVlmScenario)
  };
}

function buildMockTimelineItem(): CandidateTimelineItem {
  return {
    id: 'mock-detection-log',
    category: '부정행위',
    title: '확인용 감지 이벤트',
    time: new Intl.DateTimeFormat('ko-KR', {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false
    }).format(new Date()),
    description: 'UI 확인을 위한 임시 감지 타임라인입니다. 실제 서버 데이터에는 저장되지 않습니다.',
    confidenceText: '신뢰도 95%',
    tone: 'danger',
    actions: ['오탐 처리', '부정 확정'],
    verdict: null
  };
}

function mapTimelineItem(log: DetectionLogInfoResponse, detail?: DetectionLogDetailResponse): CandidateTimelineItem & { sortTime: number } {
  const isCheating = log.detectionType === 'CHEATING';
  const scenario = formatScenario(log.vlmScenario);
  const vlmContent = getVlmDisplayContent(log.vlmResult ?? detail?.vlmResult, scenario);

  return {
    id: `log-${log.logId}`,
    logId: log.logId,
    category: isCheating ? '부정행위' : '의심행동',
    title: vlmContent.title,
    time: formatClock(log.detectedAt, '--:--'),
    description: vlmContent.description || vlmContent.title,
    confidenceText: formatConfidence(log.confidence),
    imageUrl: detail?.imageUrl ?? log.imageUrl ?? undefined,
    tone: isCheating ? 'danger' : 'warning',
    actions: log.verdict === null ? ['오탐 처리', '부정 확정'] : [],
    verdict: log.verdict,
    sortTime: new Date(log.detectedAt).getTime()
  };
}

function buildIncidentBadges(cheatingCount: number, suspiciousCount: number, statusLabel: string, disconnectedCount: number) {
  const badges: string[] = [];

  if (cheatingCount > 0) badges.push(`부정행위 ${cheatingCount}건`);
  if (suspiciousCount > 0) badges.push(`의심행동 ${suspiciousCount}건`);
  if (statusLabel.includes('끊김') || disconnectedCount > 0) badges.push(`연결 끊김 ${disconnectedCount || 1}회`);

  return badges.length > 0 ? badges : ['정상'];
}

function buildScenarioDistribution(rows: Array<{ code: string; count: number }>): CandidateScenarioRow[] {
  return rows.map((row) => ({
    label: formatScenario(row.code),
    count: row.count,
    intensity: row.count >= 3 ? 'high' : row.count >= 2 ? 'medium' : 'low'
  }));
}

function normalizeStatusCode(status: string | null | undefined) {
  return String(status ?? '').trim().toUpperCase();
}

function formatExamineeStatus(status: string, deviceConnectionStatus?: string | null) {
  const normalized = normalizeStatusCode(status);
  const deviceStatus = normalizeStatusCode(deviceConnectionStatus);

  if (normalized.includes('DISCONNECTED') || normalized.includes('TKR_DIS') || deviceStatus.includes('DISCONNECTED')) return '연결 끊김';
  if (normalized.includes('CONNECTED') || normalized.includes('TKR_CON') || deviceStatus.includes('CONNECTED')) return '접속중';
  if (normalized.includes('COMPLETED') || normalized.includes('TKR_CMP')) return '완료';
  if (normalized.includes('ABSENT') || normalized.includes('TKR_ABS')) return '결시';
  if (normalized.includes('PAUSED') || normalized.includes('TKR_PAU')) return '일시중지';

  return '대기중';
}

function getCandidateBadge(name: string) {
  return name.trim().slice(0, 1) || '?';
}

function formatDateTime(iso: string | null | undefined, fallbackTime: string) {
  const date = new Date(String(iso ?? ''));
  if (Number.isNaN(date.getTime())) return fallbackTime || '--:--';

  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(date);
}

function formatClock(iso: string | null | undefined, fallback: string) {
  const date = new Date(String(iso ?? ''));
  if (Number.isNaN(date.getTime())) return fallback;

  return new Intl.DateTimeFormat('ko-KR', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  }).format(date);
}

function formatDurationFrom(iso: string | null | undefined) {
  const startTime = new Date(String(iso ?? '')).getTime();
  if (!Number.isFinite(startTime)) return '-';

  const elapsedMs = Math.max(0, Date.now() - startTime);
  const hours = Math.floor(elapsedMs / 3_600_000);
  const minutes = Math.floor((elapsedMs % 3_600_000) / 60_000);

  return hours <= 0 ? `${minutes}분` : `${hours}시간 ${minutes}분`;
}

function formatConfidence(confidence: number | string | null) {
  if (confidence === null || confidence === undefined) return '신뢰도 -';

  const numericConfidence = typeof confidence === 'number' ? confidence : Number(confidence);
  if (!Number.isFinite(numericConfidence)) return '신뢰도 -';

  const percent = numericConfidence <= 1 ? numericConfidence * 100 : numericConfidence;
  return `신뢰도 ${Math.round(percent)}%`;
}

function formatScenario(scenario: string) {
  return scenario || '감지 이벤트';
}
