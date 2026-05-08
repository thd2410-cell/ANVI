import type { AppExam } from '@shared/types/admin-mock';

import type { ActiveExamManagementData } from './types';

function getElapsedTime(startTime: string) {
  const [hours, minutes] = startTime.split(':').map(Number);
  const start = new Date();
  start.setHours(hours, minutes, 0, 0);

  const elapsedMs = Math.max(0, Date.now() - start.getTime());
  const elapsedHours = Math.floor(elapsedMs / 3_600_000);
  const elapsedMinutes = Math.floor((elapsedMs % 3_600_000) / 60_000);

  return `${String(elapsedHours).padStart(2, '0')}:${String(elapsedMinutes).padStart(2, '0')}:00`;
}

export function getActiveExamManagementData(exam?: AppExam | null): ActiveExamManagementData | null {
  if (!exam) {
    return null;
  }

  const totalCandidates = Math.max(exam.applicants, 24);
  const connectedCandidates = totalCandidates - 2;
  const cheatingCount = Math.max(1, exam.alerts || 3);
  const suspiciousCount = 4;
  const disconnectedCount = 2;

  return {
    examLabel: exam.title,
    examWindow: `${exam.time} - ${exam.endTime}`,
    elapsedTime: getElapsedTime(exam.time),
    stats: [
      { label: '전체 응시자', value: totalCandidates, tone: 'primary' },
      { label: '접속 중', value: connectedCandidates, tone: 'success' },
      { label: '부정행위', value: cheatingCount, tone: 'danger' },
      { label: '의심행동', value: suspiciousCount, tone: 'warning' },
      { label: '연결 끊김', value: disconnectedCount, tone: 'muted' }
    ],
    candidates: [
      { id: '02', candidateId: 'mock-candidate-2', name: '김서연', statusLabel: '부정', statusTone: 'danger', statusCount: '2건', detectionCount: '5건' },
      { id: '15', candidateId: 'mock-candidate-15', name: '박지훈', statusLabel: '부정', statusTone: 'danger', statusCount: '1건', detectionCount: '3건' },
      { id: '08', candidateId: 'mock-candidate-8', name: '이도윤', statusLabel: '의심', statusTone: 'warning', statusCount: '2건', detectionCount: '2건' },
      { id: '22', candidateId: 'mock-candidate-22', name: '최민서', statusLabel: '연결 끊김', statusTone: 'muted', detectionCount: '1건' },
      { id: '01', candidateId: 'mock-candidate-1', name: '정하준', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' },
      { id: '03', candidateId: 'mock-candidate-3', name: '한유진', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' },
      { id: '04', candidateId: 'mock-candidate-4', name: '오시우', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' }
    ],
    alerts: [
      {
        id: 'mock-alert-1',
        candidateId: 'mock-candidate-2',
        candidateName: '김서연',
        category: '부정행위',
        title: '김서연 - 휴대폰 사용 의심',
        reason: '응시자 화면 우측 하단에서 휴대폰으로 보이는 객체가 감지되었습니다.',
        imageUrl: '',
        confidenceText: '신뢰도 92%',
        time: '14:25',
        tone: 'danger'
      },
      {
        id: 'mock-alert-2',
        candidateId: 'mock-candidate-8',
        candidateName: '이도윤',
        category: '의심행동',
        title: '이도윤 - 시선 이탈 의심',
        reason: '응시자가 시험 화면 밖을 일정 시간 이상 바라보는 패턴이 감지되었습니다.',
        imageUrl: '',
        confidenceText: '신뢰도 71%',
        time: '14:22',
        tone: 'warning'
      },
      {
        id: 'mock-alert-3',
        candidateId: 'mock-candidate-15',
        candidateName: '박지훈',
        category: '부정행위',
        title: '박지훈 - 응시자 이탈 의심',
        reason: '카메라 프레임에서 응시자 얼굴이 일시적으로 사라지는 장면이 감지되었습니다.',
        imageUrl: '',
        confidenceText: '신뢰도 86%',
        time: '14:15',
        tone: 'danger'
      },
      {
        id: 'mock-alert-4',
        candidateId: 'mock-candidate-2',
        candidateName: '김서연',
        category: '부정행위',
        title: '김서연 - 보조 기기 사용 의심',
        reason: '응시자 주변에서 보조 기기로 추정되는 객체가 추가로 감지되었습니다.',
        imageUrl: '',
        confidenceText: '신뢰도 88%',
        time: '14:10',
        tone: 'danger'
      }
    ]
  };
}
