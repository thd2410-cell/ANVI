export type AppExam = {
  id: string;
  title: string;
  date: string;
  time: string;
  status: 'scheduled' | 'in-progress' | 'finished';
  applicants: number;
  alerts: number;
};

export type ExamReport = {
  summary: string;
  events: Array<{ time: string; label: string; detail: string }>;
};
