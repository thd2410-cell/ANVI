export type ActiveExamSummaryStat = {
  label: string;
  value: number;
  tone: 'primary' | 'success' | 'danger' | 'warning' | 'muted';
};

export type ActiveExamCandidateRow = {
  id: string;
  candidateId: string;
  name: string;
  statusLabel: string;
  statusTone: 'danger' | 'warning' | 'success' | 'muted';
  statusCount?: string;
  detectionCount: string;
};

export type ActiveExamAlert = {
  id: string;
  candidateId?: string;
  candidateName: string;
  category: string;
  title: string;
  reason: string;
  imageUrl: string;
  confidenceText: string;
  time: string;
  tone: 'danger' | 'warning' | 'info' | 'success';
  cta?: string;
};

export type ActiveExamManagementData = {
  examLabel: string;
  examWindow: string;
  elapsedTime: string;
  sourceLabel?: string;
  stats: ActiveExamSummaryStat[];
  candidates: ActiveExamCandidateRow[];
  alerts: ActiveExamAlert[];
};
