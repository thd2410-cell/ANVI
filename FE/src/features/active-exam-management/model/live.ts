import { useCallback, useEffect, useRef, useState } from 'react';

import {
  getDetectionLogDetail,
  getDetectionLogs,
  getExamDashboard,
  getExamDetail,
  getExamExaminees,
  getExamStatusHistory,
  getExamineeDashboard,
  subscribeExamEvents,
  type DetectionLogDetailResponse,
  type DetectionLogInfoResponse,
  type ExamDashboardResponse,
  type ExamExamineeInfoResponse,
  type ExamStatusHistoryResponse,
  type ExamSseEvent
} from '@shared/api';
import { getVlmDisplayContent } from '@shared/utils/vlm';
import type { AppExam } from '@shared/types/admin-mock';

import type { ActiveExamAlert, ActiveExamCandidateRow, ActiveExamManagementData } from './types';

const EXAMINEE_PAGE_SIZE = 100;
const MAX_EXAMINEE_PAGES = 20;
const DEVICE_STATUS_BATCH_SIZE = 8;
const LIVE_REFRESH_DELAY_MS = 350;

export function useActiveExamManagementData(exam?: AppExam | null) {
  const [data, setData] = useState<ActiveExamManagementData | null>(null);
  const [loadError, setLoadError] = useState(false);
  const refreshTimerRef = useRef<number | null>(null);
  const examId = exam?.id ?? null;

  const clearRefreshTimer = useCallback(() => {
    if (refreshTimerRef.current !== null) {
      window.clearTimeout(refreshTimerRef.current);
      refreshTimerRef.current = null;
    }
  }, []);

  const refreshData = useCallback(
    async (sourceLabel = 'REST API') => {
      if (!examId || !/^\d+$/.test(examId)) {
        setData(null);
        setLoadError(false);
        return;
      }

      try {
        const [dashboard, examinees, detectionLogs, statusHistory, examDetail] = await Promise.all([
          getExamDashboard(examId),
          loadExamExaminees(examId),
          getDetectionLogs({ examId, verdict: 'pending', page: 0, size: 20 }),
          getExamStatusHistory(examId),
          getExamDetail(examId).catch(() => null)
        ]);

        const [detectionDetailByLogId, examineesWithDeviceStatus] = await Promise.all([
          loadDetectionLogDetailMap(detectionLogs.logs),
          loadExamineeDeviceStatuses(examinees)
        ]);

        setData(buildLiveData(dashboard, examineesWithDeviceStatus, detectionLogs.logs, detectionDetailByLogId, statusHistory, examDetail?.durationMinutes, exam, sourceLabel));
        setLoadError(false);
      } catch {
        setLoadError(true);
      }
    },
    [exam, examId]
  );

  const scheduleRefresh = useCallback(
    (sourceLabel = 'Live API') => {
      clearRefreshTimer();
      refreshTimerRef.current = window.setTimeout(() => {
        void refreshData(sourceLabel);
      }, LIVE_REFRESH_DELAY_MS);
    },
    [clearRefreshTimer, refreshData]
  );

  useEffect(() => {
    setData(null);
    setLoadError(false);
  }, [examId]);

  useEffect(() => {
    void refreshData();
  }, [refreshData]);

  useEffect(() => {
    if (!examId || !/^\d+$/.test(examId)) {
      return;
    }

    const unsubscribe = subscribeExamEvents(examId, {
      onOpen: () => {
        setData((current) => (current ? { ...current, sourceLabel: 'Live API' } : current));
      },
      onEvent: (event) => handleLiveEvent(event, scheduleRefresh),
      onError: () => {
        setData((current) => (current ? { ...current, sourceLabel: 'REST API' } : current));
      }
    });

    return () => {
      clearRefreshTimer();
      unsubscribe();
    };
  }, [clearRefreshTimer, examId, scheduleRefresh]);

  return { data, loadError, refreshData };
}

async function loadExamExaminees(examId: string) {
  const examinees: ExamExamineeInfoResponse[] = [];

  for (let page = 0; page < MAX_EXAMINEE_PAGES; page += 1) {
    const response = await getExamExaminees(examId, { page, size: EXAMINEE_PAGE_SIZE });
    examinees.push(...response.examinees);

    if (response.isLast || page + 1 >= response.totalPages) {
      break;
    }
  }

  return examinees;
}

async function loadExamineeDeviceStatuses(examinees: ExamExamineeInfoResponse[]) {
  const enriched: ExamExamineeInfoResponse[] = [];

  for (let index = 0; index < examinees.length; index += DEVICE_STATUS_BATCH_SIZE) {
    const batch = examinees.slice(index, index + DEVICE_STATUS_BATCH_SIZE);
    const results = await Promise.allSettled(
      batch.map(async (examinee) => {
        const dashboard = await getExamineeDashboard(examinee.examineeId);
        return {
          ...examinee,
          deviceConnectionStatus: dashboard.examinee.deviceConnectionStatus
        };
      })
    );

    results.forEach((result, resultIndex) => {
      enriched.push(result.status === 'fulfilled' ? result.value : batch[resultIndex]);
    });
  }

  return enriched;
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

function handleLiveEvent(_event: ExamSseEvent, scheduleRefresh: (sourceLabel?: string) => void) {
  scheduleRefresh('Live API');
}

function buildLiveData(
  dashboard: ExamDashboardResponse,
  examinees: ExamExamineeInfoResponse[],
  detectionLogs: DetectionLogInfoResponse[],
  detectionDetailByLogId: Map<number, DetectionLogDetailResponse>,
  statusHistory: ExamStatusHistoryResponse,
  durationMinutesFromDetail: number | null | undefined,
  fallbackExam: AppExam | null | undefined,
  sourceLabel: string
): ActiveExamManagementData {
  const examineeById = new Map(examinees.map((examinee) => [examinee.examineeId, examinee]));
  const start = dashboard.exam.scheduledStart;
  const end = dashboard.exam.scheduledEnd;
  const durationMinutes = normalizeDurationMinutes(durationMinutesFromDetail) ?? getDurationMinutes(start, end);
  const actualStartedAt = getStatusChangedAt(statusHistory, 'EXM_PRG');
  const actualEndAt = actualStartedAt ? addMinutes(actualStartedAt, durationMinutes) : null;
  const disconnectedLikeCandidateCount = countDisconnectedCandidates(examinees);
  const extraDisconnectedCount = Math.max(0, disconnectedLikeCandidateCount - dashboard.examineeCounts.disconnected);
  const connectedCount = Math.max(0, dashboard.examineeCounts.connected - extraDisconnectedCount);
  const disconnectedCount = Math.max(dashboard.examineeCounts.disconnected, disconnectedLikeCandidateCount);

  return {
    examLabel: dashboard.exam.title,
    examWindow: actualStartedAt && actualEndAt ? `${formatClock(actualStartedAt, fallbackExam?.time ?? '')} - ${formatClock(actualEndAt, fallbackExam?.endTime ?? '')}` : `${formatClock(start, fallbackExam?.time ?? '')} - ${formatClock(end, fallbackExam?.endTime ?? '')}`,
    elapsedTime: actualStartedAt ? getElapsedTime(actualStartedAt) : '00:00:00',
    currentStatus: dashboard.exam.currentStatus,
    actualStartedAt,
    durationMinutes,
    sourceLabel,
    stats: [
      { label: '전체 응시자', value: dashboard.examineeCounts.total, tone: 'primary' },
      { label: '접속 중', value: connectedCount, tone: 'success' },
      { label: '부정행위', value: dashboard.detectionCounts.cheating, tone: 'danger' },
      { label: '의심행동', value: dashboard.detectionCounts.suspicious, tone: 'warning' },
      { label: '연결 끊김', value: disconnectedCount, tone: 'muted' }
    ],
    candidates: examinees.map(mapCandidateRow),
    alerts: detectionLogs.map((log) => mapAlert(log, examineeById.get(log.examineeId), detectionDetailByLogId.get(log.logId)))
  };
}

function mapCandidateRow(examinee: ExamExamineeInfoResponse, index: number): ActiveExamCandidateRow {
  const cheatingCount = examinee.detectionStats.cheating;
  const suspiciousCount = examinee.detectionStats.suspicious;
  const detectionCount = cheatingCount + suspiciousCount;
  const status = getCandidateStatus(examinee.currentStatus, examinee.deviceConnectionStatus, cheatingCount, suspiciousCount);

  return {
    id: String(index + 1).padStart(2, '0'),
    candidateId: String(examinee.examineeId),
    name: examinee.name,
    statusLabel: status.label,
    statusTone: status.tone,
    statusCount: status.count,
    detectionCount: `${detectionCount}건`
  };
}

function mapAlert(log: DetectionLogInfoResponse, examinee?: ExamExamineeInfoResponse, detail?: DetectionLogDetailResponse): ActiveExamAlert {
  const candidateName = examinee?.name ?? `응시자 #${log.examineeId}`;
  const scenario = formatScenario(log.vlmScenario);
  const vlmContent = getVlmDisplayContent(log.vlmResult ?? detail?.vlmResult, scenario);
  const isCheating = log.detectionType === 'CHEATING';

  return {
    id: `log-${log.logId}`,
    logId: log.logId,
    candidateId: String(log.examineeId),
    candidateName,
    category: isCheating ? '부정행위' : '의심행동',
    title: `${candidateName} - ${vlmContent.title}`,
    reason: vlmContent.description || vlmContent.title,
    imageUrl: detail?.imageUrl ?? log.imageUrl ?? '',
    confidenceText: formatConfidence(log.confidence),
    time: formatClock(log.detectedAt, ''),
    tone: isCheating ? 'danger' : 'warning'
  };
}

function normalizeStatusCode(status: string | null | undefined) {
  return String(status ?? '').trim().toUpperCase();
}

function isDeviceDisconnectedStatus(status: string | null | undefined) {
  const normalized = normalizeStatusCode(status);
  return normalized.includes('DISCONNECTED') || normalized.includes('DEV_DIS') || normalized.includes('DEV_CMP') || normalized.includes('COMPLETED');
}

function isDeviceConnectedStatus(status: string | null | undefined) {
  const normalized = normalizeStatusCode(status);
  return !isDeviceDisconnectedStatus(status) && (normalized.includes('CONNECTED') || normalized.includes('DEV_CON'));
}

function isDisconnectedCandidate(examinee: ExamExamineeInfoResponse) {
  const normalized = normalizeStatusCode(examinee.currentStatus);
  return isDeviceDisconnectedStatus(examinee.deviceConnectionStatus) || normalized.includes('DISCONNECTED') || normalized.includes('TKR_DIS') || normalized.includes('DEV_DIS') || normalized.includes('DEV_CMP');
}

function countDisconnectedCandidates(examinees: ExamExamineeInfoResponse[]) {
  return examinees.filter(isDisconnectedCandidate).length;
}

function getCandidateStatus(currentStatus: string, deviceConnectionStatus: string | null | undefined, cheatingCount: number, suspiciousCount: number) {
  const normalized = normalizeStatusCode(currentStatus);

  if (isDeviceDisconnectedStatus(deviceConnectionStatus)) {
    return { label: '연결 끊김', tone: 'muted' as const };
  }

  if (isDeviceConnectedStatus(deviceConnectionStatus)) {
    return { label: '접속 중', tone: 'success' as const };
  }

  if (cheatingCount > 0) {
    return { label: '부정', tone: 'danger' as const, count: `${cheatingCount}건` };
  }

  if (suspiciousCount > 0) {
    return { label: '의심', tone: 'warning' as const, count: `${suspiciousCount}건` };
  }

  if (normalized.includes('DISCONNECTED') || normalized.includes('TKR_DIS') || normalized.includes('DEV_DIS') || normalized.includes('DEV_CMP')) {
    return { label: '연결 끊김', tone: 'muted' as const };
  }
  if (normalized.includes('CONNECTED') || normalized.includes('TKR_CON')) {
    return { label: '접속 중', tone: 'success' as const };
  }
  if (normalized.includes('COMPLETED') || normalized.includes('TKR_CMP')) {
    return { label: '완료', tone: 'success' as const };
  }
  if (normalized.includes('ABSENT') || normalized.includes('TKR_ABS')) {
    return { label: '결시', tone: 'muted' as const };
  }

  return { label: '대기', tone: 'muted' as const };
}

function getElapsedTime(startIso: string) {
  const startTime = new Date(startIso).getTime();
  const elapsedMs = Number.isFinite(startTime) ? Math.max(0, Date.now() - startTime) : 0;
  const hours = Math.floor(elapsedMs / 3_600_000);
  const minutes = Math.floor((elapsedMs % 3_600_000) / 60_000);
  const seconds = Math.floor((elapsedMs % 60_000) / 1000);

  return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}

function getDurationMinutes(startIso: string, endIso: string) {
  const startTime = new Date(startIso).getTime();
  const endTime = new Date(endIso).getTime();
  if (!Number.isFinite(startTime) || !Number.isFinite(endTime) || endTime <= startTime) {
    return 0;
  }

  return Math.max(1, Math.round((endTime - startTime) / 60_000));
}

function normalizeDurationMinutes(durationMinutes: unknown) {
  const numericDuration = typeof durationMinutes === 'number' ? durationMinutes : Number(durationMinutes);
  if (!Number.isFinite(numericDuration) || numericDuration <= 0) {
    return null;
  }

  return Math.max(1, Math.round(numericDuration));
}

function getStatusChangedAt(statusHistory: ExamStatusHistoryResponse, code: string) {
  return statusHistory.statusHistory.find((item) => item.code === code)?.changedAt ?? null;
}

function addMinutes(startIso: string, minutes: number) {
  const startTime = new Date(startIso).getTime();
  if (!Number.isFinite(startTime) || minutes <= 0) {
    return startIso;
  }

  return new Date(startTime + minutes * 60_000).toISOString();
}

function formatClock(iso: string, fallback: string) {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return fallback || '--:--';
  }

  return new Intl.DateTimeFormat('ko-KR', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(date);
}

function formatConfidence(confidence: number | string | null) {
  if (confidence === null || confidence === undefined) {
    return '신뢰도 -';
  }

  const numericConfidence = typeof confidence === 'number' ? confidence : Number(confidence);
  if (!Number.isFinite(numericConfidence)) {
    return '신뢰도 -';
  }

  const percent = numericConfidence <= 1 ? numericConfidence * 100 : numericConfidence;
  return `신뢰도 ${Math.round(percent)}%`;
}

function formatScenario(vlmScenario: string) {
  return vlmScenario || '감지 이벤트';
}
