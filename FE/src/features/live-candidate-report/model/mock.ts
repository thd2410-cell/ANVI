import type { CandidateLiveReport } from './types';

const baseCandidateReport: CandidateLiveReport = {
  candidateId: 'mock-candidate-2',
  candidateName: '김서연',
  candidateBadge: '김',
  examLabel: '진행중 시험 UI 확인용 mock',
  examWindow: '2026.05.08 14:00 - 16:00',
  liveStatus: '실시간 감독 중',
  incidentBadges: ['부정행위 2건', '의심행동 3건'],
  stats: [
    { label: '접속 시간', value: '13:52', tone: 'primary' },
    { label: '감독 시간', value: '1시간 48분', tone: 'primary' },
    { label: '총 감지', value: '5건', tone: 'danger' },
    { label: '연결 상태', value: '정상', tone: 'success' }
  ],
  timeline: [
    {
      id: 'mock-live-1',
      category: '부정행위',
      title: '휴대폰 사용',
      time: '14:25:03',
      description: '응시자 화면 우측 하단에서 휴대폰으로 보이는 객체가 감지되었습니다.',
      confidenceText: '신뢰도 92% | VLM 확신',
      imageUrl: '',
      tone: 'danger',
      actions: ['부정 확정', '오탐 처리']
    },
    {
      id: 'mock-live-2',
      category: '의심행동',
      title: '시선 이탈',
      time: '14:22:17',
      description: '응시자가 시험 화면 밖을 일정 시간 이상 바라보는 패턴이 감지되었습니다.',
      confidenceText: '신뢰도 71% | VLM 의심',
      imageUrl: '',
      tone: 'warning',
      actions: ['부정 확정', '오탐 처리']
    },
    {
      id: 'mock-live-3',
      category: '의심행동',
      title: '화면 밖 응시',
      time: '14:18:42',
      description: '화면 좌측 방향으로 10초 이상 시선 이동이 감지되었습니다.',
      confidenceText: '신뢰도 63% | VLM 의심',
      imageUrl: '',
      tone: 'warning',
      actions: ['부정 확정', '오탐 처리']
    },
    {
      id: 'mock-live-4',
      category: '부정행위',
      title: '보조 기기 사용 의심',
      time: '14:10:55',
      description: '응시자 주변에서 보조 기기로 추정되는 객체가 추가로 감지되었습니다.',
      confidenceText: '신뢰도 88% | VLM 확신',
      imageUrl: '',
      tone: 'danger',
      actions: ['부정 확정', '오탐 처리']
    }
  ],
  processingSummary: [
    { label: '전체 감지', value: '5건' },
    { label: '부정 확정', value: '2건', tone: 'danger' },
    { label: '오탐 처리', value: '1건', tone: 'muted' },
    { label: '미처리', value: '4건', tone: 'warning' }
  ],
  scenarioDistribution: [
    { label: '휴대폰 사용', count: 1, intensity: 'high' },
    { label: '시선 이탈', count: 2, intensity: 'high' },
    { label: '보조 기기', count: 1, intensity: 'medium' },
    { label: '응시자 이탈', count: 1, intensity: 'medium' }
  ]
};

const candidateOverrides: Record<string, Partial<CandidateLiveReport>> = {
  'mock-candidate-2': {
    candidateId: 'mock-candidate-2',
    candidateName: '김서연',
    candidateBadge: '김'
  },
  'mock-candidate-15': {
    candidateId: 'mock-candidate-15',
    candidateName: '박지훈',
    candidateBadge: '박',
    incidentBadges: ['부정행위 1건', '의심행동 2건']
  },
  'mock-candidate-8': {
    candidateId: 'mock-candidate-8',
    candidateName: '이도윤',
    candidateBadge: '이',
    incidentBadges: ['의심행동 2건']
  },
  'mock-candidate-22': {
    candidateId: 'mock-candidate-22',
    candidateName: '최민서',
    candidateBadge: '최',
    liveStatus: '연결 확인 필요',
    incidentBadges: ['연결 끊김 1건']
  },
  'mock-candidate-1': {
    candidateId: 'mock-candidate-1',
    candidateName: '정하준',
    candidateBadge: '정',
    incidentBadges: ['정상']
  },
  'mock-candidate-3': {
    candidateId: 'mock-candidate-3',
    candidateName: '한유진',
    candidateBadge: '한',
    incidentBadges: ['정상']
  },
  'mock-candidate-4': {
    candidateId: 'mock-candidate-4',
    candidateName: '오시우',
    candidateBadge: '오',
    incidentBadges: ['정상']
  },
  'candidate-lee': {
    candidateId: 'candidate-lee',
    candidateName: '김서연',
    candidateBadge: '김'
  }
};

export function getCandidateLiveReport(examId?: string, candidateId?: string) {
  if (!examId || !candidateId) {
    return null;
  }

  const override = candidateOverrides[candidateId];
  if (!override) {
    return null;
  }

  return {
    ...baseCandidateReport,
    ...override,
    examLabel: examId === 'mock-active-exam' ? '진행중 시험 UI 확인용 mock' : baseCandidateReport.examLabel
  };
}
