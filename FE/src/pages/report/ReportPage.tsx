import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminShell, SecondaryButton, StatusBadge } from '@shared/ui/admin-mock';

type ReportSummaryStat = {
  label: string;
  value: number;
  tone: 'primary' | 'success' | 'danger' | 'warning' | 'muted';
};

type ReportCandidateRow = {
  id: string;
  candidateId: string;
  name: string;
  statusLabel: string;
  statusTone: 'danger' | 'warning' | 'success' | 'muted';
  statusCount?: string;
  detectionCount: string;
};

type ExamReportPageData = {
  examLabel: string;
  examWindow: string;
  completedAt: string;
  stats: ReportSummaryStat[];
  candidates: ReportCandidateRow[];
};

const reportPageMock: Record<string, ExamReportPageData> = {
  'exam-3': {
    examLabel: '프론트엔드 화면 구현 평가',
    examWindow: '15:30 ~ 17:00',
    completedAt: '17:02',
    stats: [
      { label: '전체 응시자', value: 27, tone: 'primary' },
      { label: '정상 종료', value: 23, tone: 'success' },
      { label: '부정 확정', value: 2, tone: 'danger' },
      { label: '의심 행위', value: 3, tone: 'warning' },
      { label: '총 감지', value: 5, tone: 'muted' }
    ],
    candidates: [
      { id: '02', candidateId: 'candidate-lee', name: '이OO', statusLabel: '부정', statusTone: 'danger', statusCount: '1건', detectionCount: '2건' },
      { id: '08', candidateId: 'candidate-park', name: '박OO', statusLabel: '의심', statusTone: 'warning', statusCount: '2건', detectionCount: '2건' },
      { id: '15', candidateId: 'candidate-kang', name: '강OO', statusLabel: '부정', statusTone: 'danger', statusCount: '1건', detectionCount: '1건' },
      { id: '01', candidateId: 'candidate-kim', name: '김OO', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' },
      { id: '03', candidateId: 'candidate-jung', name: '정OO', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' },
      { id: '04', candidateId: 'candidate-han', name: '한OO', statusLabel: '정상', statusTone: 'success', detectionCount: '0건' }
    ]
  }
};

function getStatusToneClass(tone: ReportCandidateRow['statusTone']) {
  if (tone === 'danger') {
    return 'text-rose-600';
  }

  if (tone === 'warning') {
    return 'text-amber-500';
  }

  if (tone === 'success') {
    return 'text-emerald-600';
  }

  return 'text-slate-500';
}

function getStatToneClass(tone: ReportSummaryStat['tone']) {
  if (tone === 'danger') {
    return 'text-rose-600';
  }

  if (tone === 'warning') {
    return 'text-amber-500';
  }

  if (tone === 'success') {
    return 'text-emerald-600';
  }

  if (tone === 'muted') {
    return 'text-slate-500';
  }

  return 'text-sky-600';
}

export function ReportPage({
  exam,
  userName,
  userEmail,
  userOrganization,
  onBack,
  onOpenCandidateReport,
  onOpenDashboard,
  onOpenExamList,
  onLogout,
  onProfileRefresh
}: {
  exam: AppExam;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onBack: () => void;
  onOpenCandidateReport: (candidateId: string) => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
}) {
  const data = reportPageMock[exam.id] ?? null;

  if (!data) {
    return (
      <AdminShell
        title="시험 종료 리포트"
        subtitle={exam.title}
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        actions={<SecondaryButton onClick={onBack}>돌아가기</SecondaryButton>}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
      >
        <section className="rounded-[2rem] border border-slate-200 bg-white p-8">
          <p className="text-sm font-semibold text-slate-900">리포트 데이터 없음</p>
          <p className="mt-2 text-2xl font-semibold text-slate-900">해당 시험의 종료 리포트 mock 데이터가 아직 준비되지 않았습니다.</p>
        </section>
      </AdminShell>
    );
  }

  return (
    <AdminShell
      title="시험 종료 리포트"
      subtitle={exam.title}
      userName={userName}
      userEmail={userEmail}
      userOrganization={userOrganization}
      actions={<SecondaryButton onClick={onBack}>돌아가기</SecondaryButton>}
      onOpenDashboard={onOpenDashboard}
      onOpenExamList={onOpenExamList}
      onLogout={onLogout}
      onProfileRefresh={onProfileRefresh}
    >
      <div className="space-y-6">
        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div className="flex flex-col gap-5 xl:flex-row xl:items-start xl:justify-between">
            <div>
              <div className="flex flex-wrap items-center gap-3">
                <h2 className="text-3xl font-semibold tracking-tight text-slate-900">{data.examLabel}</h2>
                <StatusBadge status={exam.status} />
              </div>
              <p className="mt-3 text-sm text-slate-500">
                {exam.date} / 응시자 {exam.applicants}명 / 감지 {exam.alerts}건
              </p>
            </div>
            <div className="flex flex-wrap gap-6 text-sm text-slate-500">
              <div>
                <p className="font-semibold text-slate-400">시험 시간</p>
                <p className="mt-1 text-lg font-semibold text-slate-800">{data.examWindow}</p>
              </div>
              <div>
                <p className="font-semibold text-slate-400">종료 시각</p>
                <p className="mt-1 text-lg font-semibold text-slate-800">{data.completedAt}</p>
              </div>
            </div>
          </div>

          <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-5">
            {data.stats.map((stat) => (
              <article key={stat.label} className="rounded-[1.5rem] border border-slate-200 bg-slate-50 px-5 py-4">
                <p className="text-sm font-semibold text-slate-500">{stat.label}</p>
                <p className={`mt-3 text-4xl font-semibold tracking-tight ${getStatToneClass(stat.tone)}`}>{stat.value}</p>
              </article>
            ))}
          </div>
        </section>

        <section className="rounded-[2rem] border border-slate-200 bg-white p-6">
          <div>
            <h3 className="text-xl font-semibold text-slate-900">응시자 현황</h3>
            <p className="mt-1 text-sm text-slate-500">시험 종료 후 응시자별 상태와 감지 건수를 확인합니다.</p>
          </div>

          <div className="mt-5 overflow-hidden rounded-[1.5rem] border border-slate-200">
            <div className="grid grid-cols-[0.6fr_1.4fr_1.4fr_0.9fr_0.8fr] bg-slate-50 px-5 py-4 text-sm font-semibold text-slate-500">
              <span>#</span>
              <span>응시자</span>
              <span>상태</span>
              <span>감지</span>
              <span>상세</span>
            </div>
            <div className="divide-y divide-slate-200">
              {data.candidates.map((candidate) => (
                <div
                  key={`${candidate.id}-${candidate.name}`}
                  className="grid grid-cols-[0.6fr_1.4fr_1.4fr_0.9fr_0.8fr] items-center px-5 py-4 text-sm"
                >
                  <span className="font-semibold text-slate-500">{candidate.id}</span>
                  <div className="flex items-center gap-3">
                    <span className="flex h-8 w-8 items-center justify-center rounded-full bg-sky-50 text-xs font-semibold text-sky-700">
                      {candidate.name.slice(0, 1)}
                    </span>
                    <span className="font-semibold text-slate-900">{candidate.name}</span>
                  </div>
                  <div className={`flex items-center gap-2 font-semibold ${getStatusToneClass(candidate.statusTone)}`}>
                    <span className="h-2.5 w-2.5 rounded-full bg-current" />
                    <span>
                      {candidate.statusLabel}
                      {candidate.statusCount ? ` ${candidate.statusCount}` : ''}
                    </span>
                  </div>
                  <span className="font-semibold text-slate-700">{candidate.detectionCount}</span>
                  <button
                    type="button"
                    onClick={() => onOpenCandidateReport(candidate.candidateId)}
                    className="text-left font-semibold text-sky-600 transition hover:text-sky-500"
                  >
                    보기
                  </button>
                </div>
              ))}
            </div>
          </div>
        </section>
      </div>
    </AdminShell>
  );
}
