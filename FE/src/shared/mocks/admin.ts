export const examStats = [
  { label: '진행중 시험', value: '3', tone: 'green' },
  { label: '대기중 응시자', value: '128', tone: 'blue' },
  { label: '완료 리포트', value: '42', tone: 'orange' },
  { label: '이상행동 감지', value: '7', tone: 'red' }
];

export const exams = [
  {
    id: 1,
    title: '2026 상반기 Java 역량평가',
    status: '진행중',
    date: '2026.04.23',
    applicants: 64,
    owner: '관리자 A'
  },
  {
    id: 2,
    title: '프론트엔드 React 실무 테스트',
    status: '예약됨',
    date: '2026.04.25',
    applicants: 38,
    owner: '관리자 B'
  },
  {
    id: 3,
    title: '알고리즘 집중 평가',
    status: '종료',
    date: '2026.04.19',
    applicants: 92,
    owner: '관리자 A'
  }
];

export const candidates = [
  { name: '김하린', progress: 84, risk: '낮음', status: '응시중', score: 86 },
  { name: '박도윤', progress: 61, risk: '주의', status: '응시중', score: 74 },
  { name: '이서준', progress: 100, risk: '낮음', status: '제출완료', score: 91 },
  { name: '최민아', progress: 43, risk: '높음', status: '확인필요', score: 62 }
];

export const reportEvents = [
  '화면 이탈 2회 감지',
  '얼굴 미인식 12초',
  '키보드 입력 패턴 정상',
  '최종 제출 완료'
];
