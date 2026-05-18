export type CandidateReportStat = {
  label: string;
  value: string;
  tone: 'primary' | 'danger' | 'warning' | 'success';
};

export type CandidateTimelineItem = {
  id: string;
  logId?: number;
  category: string;
  title: string;
  time: string;
  description: string;
  confidenceText: string;
  imageUrl?: string;
  tone: 'danger' | 'warning';
  actions: string[];
  verdict?: boolean | null;
};

export type CandidateSummaryRow = {
  label: string;
  value: string;
  tone?: 'danger' | 'warning' | 'muted';
};

export type CandidateScenarioRow = {
  label: string;
  count: number;
  intensity: 'high' | 'medium' | 'low';
};

export type CandidateLiveReport = {
  candidateId: string;
  candidateName: string;
  candidateBadge: string;
  examLabel: string;
  examWindow: string;
  liveStatus: string;
  liveStatusTone: 'connected' | 'offline';
  incidentBadges: string[];
  stats: CandidateReportStat[];
  timeline: CandidateTimelineItem[];
  processingSummary: CandidateSummaryRow[];
  scenarioDistribution: CandidateScenarioRow[];
};
