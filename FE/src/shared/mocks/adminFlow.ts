import type { AppExam, ExamReport } from '@shared/types/admin-mock';

export const initialExams: AppExam[] = [
  {
    id: 'exam-1',
    title: '프론트엔드 개발자 역량 평가',
    date: '2026-04-28',
    time: '13:00',
    endTime: '15:00',
    status: 'in-progress',
    applicants: 42,
    alerts: 5
  },
  {
    id: 'exam-2',
    title: '백엔드 개발자 역량 평가',
    date: '2026-04-30',
    time: '10:00',
    endTime: '12:00',
    status: 'scheduled',
    applicants: 58,
    alerts: 0
  },
  {
    id: 'exam-3',
    title: 'AI 부정행위 탐지 모의시험',
    date: '2026-04-24',
    time: '15:30',
    endTime: '17:30',
    status: 'finished',
    applicants: 27,
    alerts: 3
  }
];

export const initialReports: Record<string, ExamReport> = {
  'exam-1': {
    summary: '응시자 42명을 모니터링 중이며, 관리자 확인이 필요한 부정행위 의심 이벤트 5건이 감지되었습니다.',
    events: [
      { time: '13:14', label: '얼굴 불일치 경고', detail: '본인 인증 신뢰도가 기준값 아래로 떨어졌습니다.' },
      { time: '13:28', label: '화면 이탈 감지', detail: '응시자가 2.8초 동안 시험 화면을 벗어났습니다.' },
      { time: '13:41', label: '복수 음성 감지', detail: '오디오 모델이 두 번째 화자를 감지했습니다.' }
    ]
  },
  'exam-2': {
    summary: '예정된 시험입니다. 시험이 시작되면 모니터링 및 리포트 데이터가 표시됩니다.',
    events: [{ time: '10:00', label: '시험 예정', detail: '응시자를 위한 시험 세션이 준비되었습니다.' }]
  },
  'exam-3': {
    summary: '종료된 시험에서 부정행위 의심 이벤트 3건이 발생했으며 최종 리포트 확인이 가능합니다.',
    events: [
      { time: '15:44', label: '카메라 가림', detail: '응시자 카메라 화면 일부가 가려졌습니다.' },
      { time: '15:49', label: '화면 이탈', detail: '응시자가 시험 화면이 아닌 다른 창으로 이동했습니다.' },
      { time: '15:58', label: '소음 경고', detail: '주변 오디오가 모니터링 기준치를 초과했습니다.' }
    ]
  }
};
