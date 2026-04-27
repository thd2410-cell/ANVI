import type { CandidateLiveReport } from './types';

const candidateLiveReportMock: Record<string, Record<string, CandidateLiveReport>> = {
  'exam-1': {
    'candidate-lee': {
      candidateId: 'candidate-lee',
      candidateName: '이OO',
      candidateBadge: '이',
      examLabel: 'SSAFY 알고리즘 테스트',
      examWindow: '2026.04.10 14:00 ~ 16:00',
      liveStatus: '실시간 감독 중',
      incidentBadges: ['부정 행위 2건', '의심 행위 3건'],
      stats: [
        { label: '접속 시간', value: '13:52', tone: 'primary' },
        { label: '감독 시간', value: '1시간 48분', tone: 'primary' },
        { label: '총 감지', value: '5건', tone: 'danger' },
        { label: '연결 상태', value: '정상', tone: 'success' }
      ],
      timeline: [
        {
          id: 'lee-1',
          category: '부정 행위',
          title: '휴대폰 사용',
          time: '14:25:03',
          description: '응시자 오른손에 부착대를 들고 잠시 화면 응시 방향과 동떨어진 위치로 보조 기기를 사용하는 상황이 감지되었습니다.',
          confidenceText: '신뢰도: 92% | VLM 확신',
          imageUrl: '/images/Group 75.png',
          tone: 'danger',
          actions: ['부정 확정', '오탐 처리']
        },
        {
          id: 'lee-2',
          category: '의심 행위',
          title: '시선 이탈',
          time: '14:22:17',
          description: '응시자 시선이 화면 좌측 하단으로 15초 이상 지속되어 감독 참고가 필요합니다.',
          confidenceText: '신뢰도: 71% | VLM 의심',
          imageUrl: '/images/Group 75.png',
          tone: 'warning',
          actions: ['부정 확정', '오탐 처리']
        },
        {
          id: 'lee-3',
          category: '의심 행위',
          title: '시선 이탈',
          time: '14:18:42',
          description: '화면 하측을 향한 시선 이동이 10초 감지되었습니다.',
          confidenceText: '신뢰도: 63% | VLM 의심',
          imageUrl: '/images/Group 75.png',
          tone: 'warning',
          actions: ['오탐 처리']
        },
        {
          id: 'lee-4',
          category: '부정 행위',
          title: '다른 사람 등장',
          time: '14:10:55',
          description: '카메라 우측 가장자리에서 보조 인물로 추정되는 객체가 순간적으로 감지되었습니다.',
          confidenceText: '신뢰도: 88% | VLM 확신',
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
        { label: '다른 사람 등장', count: 1, intensity: 'medium' },
        { label: '응시자 이탈', count: 1, intensity: 'medium' }
      ]
    }
  }
};

export function getCandidateLiveReport(examId?: string, candidateId?: string) {
  if (!examId || !candidateId) {
    return null;
  }

  return candidateLiveReportMock[examId]?.[candidateId] ?? null;
}
