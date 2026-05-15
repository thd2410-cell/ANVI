export type AppExam = {
  id: string;
  title: string;
  date: string;
  time: string;
  endTime?: string;
  admissionStartAt?: string | null;
  status: 'scheduled' | 'ready' | 'in-progress' | 'finished';
  serverStatus?: 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
  applicants: number;
  alerts: number;
};

export type ExamReport = {
  summary: string;
  events: Array<{ time: string; label: string; detail: string }>;
};
