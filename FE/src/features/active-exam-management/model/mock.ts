import type { ActiveExamManagementData } from './types';

const captureImageUrl = '';

const activeExamManagementMock: Record<string, ActiveExamManagementData> = {
  'exam-1': {
    examLabel: 'SSAFY 알고리즘 테스트',
    examWindow: '14:00 ~ 16:00',
    elapsedTime: '01:24:00',
    stats: [
      { label: '전체 응시자', value: 48, tone: 'primary' },
      { label: '접속 중', value: 45, tone: 'success' },
      { label: '부정 행위', value: 3, tone: 'danger' },
      { label: '의심 행위', value: 4, tone: 'warning' },
      { label: '연결 끊김', value: 2, tone: 'muted' }
    ],
    candidates: [
      { id: '02', candidateId: 'candidate-lee', name: '이OO', statusLabel: '부정', statusTone: 'danger', statusCount: '2건', detectionCount: '5건' },
      { id: '15', candidateId: 'candidate-kang', name: '강OO', statusLabel: '부정', statusTone: 'danger', statusCount: '1건', detectionCount: '3건' },
      { id: '08', candidateId: 'candidate-park', name: '박OO', statusLabel: '의심', statusTone: 'warning', statusCount: '2건', detectionCount: '2건' },
      { id: '22', candidateId: 'candidate-choi', name: '최OO', statusLabel: '연결 끊김', statusTone: 'warning', detectionCount: '1건' },
      { id: '01', candidateId: 'candidate-kim', name: '김OO', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' },
      { id: '03', candidateId: 'candidate-jung', name: '정OO', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' },
      { id: '04', candidateId: 'candidate-han', name: '한OO', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' }
    ],
    alerts: [
      {
        id: 'alert-1',
        candidateId: 'candidate-lee',
        candidateName: '이OO',
        category: '부정 행위',
        title: '이OO - 휴대폰 사용 의심',
        reason: '응시자 오른손 옆에서 휴대폰으로 보이는 객체가 감지되었습니다.',
        imageUrl: captureImageUrl,
        confidenceText: '신뢰도 92%',
        time: '14:25',
        tone: 'danger',
        cta: '상세 보기'
      },
      {
        id: 'alert-2',
        candidateId: 'candidate-park',
        candidateName: '박OO',
        category: '의심 행위',
        title: '박OO - 시선 이탈 의심',
        reason: '응시자가 시험 화면 외부를 일정 시간 이상 응시한 장면이 감지되었습니다.',
        imageUrl: captureImageUrl,
        confidenceText: '신뢰도 71%',
        time: '14:22',
        tone: 'warning'
      },
      {
        id: 'alert-4',
        candidateId: 'candidate-kang',
        candidateName: '강OO',
        category: '부정 행위',
        title: '강OO - 응시자 이탈 의심',
        reason: '카메라에서 응시자 얼굴이 일시적으로 사라진 장면이 감지되었습니다.',
        imageUrl: captureImageUrl,
        confidenceText: '신뢰도 86%',
        time: '14:15',
        tone: 'danger'
      },
      {
        id: 'alert-5',
        candidateId: 'candidate-lee',
        candidateName: '이OO',
        category: '부정 행위',
        title: '이OO - 다른 사람 등장 의심',
        reason: '응시자 뒤편에 보조 인물로 추정되는 객체가 감지되었습니다.',
        imageUrl: captureImageUrl,
        confidenceText: '신뢰도 88%',
        time: '14:10',
        tone: 'danger'
      }
    ]
  }
};

export function getActiveExamManagementData(examId?: string) {
  if (!examId) {
    return null;
  }

  return activeExamManagementMock[examId] ?? null;
}
