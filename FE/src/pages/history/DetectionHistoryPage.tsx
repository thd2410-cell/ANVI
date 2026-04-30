import { useMemo, useState } from 'react';

import type { ProctorMeResponse } from '@shared/api';
import { AdminTopNav } from '@shared/ui/admin-mock';

type HistoryFilter = 'all' | 'fraud' | 'suspicious' | 'processed' | 'confirmed' | 'false-positive' | 'pending';

type DetectionHistorySummary = {
  label: string;
  value: string;
  tone: 'blue' | 'red' | 'amber' | 'slate';
};

type DetectionHistoryEntry = {
  id: string;
  examId: string;
  examLabel: string;
  candidateId: string;
  candidateName: string;
  candidateBadge: string;
  time: string;
  scenario: string;
  category: 'fraud' | 'suspicious';
  vlmVerdict: string;
  confidence: string;
  resolution: 'confirmed' | 'false-positive' | 'pending';
};

type DetectionHistoryPageProps = {
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBackHome?: () => void;
  onOpenDetail?: (entry: DetectionHistoryEntry) => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onDownloadExcel?: () => void;
};

const summaryCards: DetectionHistorySummary[] = [
  { label: '전체 감지', value: '24건', tone: 'blue' },
  { label: '부정 확정', value: '8건', tone: 'red' },
  { label: '오탐 처리', value: '6건', tone: 'amber' },
  { label: '미처리', value: '10건', tone: 'slate' }
];

const historyEntries: DetectionHistoryEntry[] = [
  {
    id: 'entry-1',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-lee',
    candidateName: '이OO',
    candidateBadge: '이',
    time: '14:25:03',
    scenario: '휴대폰 사용',
    category: 'fraud',
    vlmVerdict: '부정 행위 확정',
    confidence: '92%',
    resolution: 'confirmed'
  },
  {
    id: 'entry-2',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-park',
    candidateName: '박OO',
    candidateBadge: '박',
    time: '14:22:17',
    scenario: '시선 이탈',
    category: 'suspicious',
    vlmVerdict: '의심 행위',
    confidence: '71%',
    resolution: 'pending'
  },
  {
    id: 'entry-3',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-lee',
    candidateName: '이OO',
    candidateBadge: '이',
    time: '14:18:42',
    scenario: '시선 이탈',
    category: 'suspicious',
    vlmVerdict: '의심 행위',
    confidence: '63%',
    resolution: 'false-positive'
  },
  {
    id: 'entry-4',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-kang',
    candidateName: '강OO',
    candidateBadge: '강',
    time: '14:15:55',
    scenario: '응시자 이탈',
    category: 'fraud',
    vlmVerdict: '부정 행위 확정',
    confidence: '88%',
    resolution: 'confirmed'
  },
  {
    id: 'entry-5',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-lee',
    candidateName: '이OO',
    candidateBadge: '이',
    time: '14:10:55',
    scenario: '다른 화면 전환',
    category: 'fraud',
    vlmVerdict: '부정 행위 확정',
    confidence: '88%',
    resolution: 'pending'
  },
  {
    id: 'entry-6',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-choi',
    candidateName: '최OO',
    candidateBadge: '최',
    time: '14:08:31',
    scenario: '시선 이탈',
    category: 'suspicious',
    vlmVerdict: '의심 행위',
    confidence: '58%',
    resolution: 'false-positive'
  },
  {
    id: 'entry-7',
    examId: 'exam-1',
    examLabel: '프론트엔드 화면 구현 평가',
    candidateId: 'candidate-lee',
    candidateName: '이OO',
    candidateBadge: '이',
    time: '14:05:31',
    scenario: '응시자 이탈',
    category: 'suspicious',
    vlmVerdict: '의심 행위',
    confidence: '67%',
    resolution: 'pending'
  }
];

const examOptions = [
  { id: 'exam-1', label: '프론트엔드 화면 구현 평가' },
  { id: 'exam-2', label: '자료구조 사전 테스트' },
  { id: 'exam-3', label: '모의 시험 - 스터디' }
];

const candidateOptions = [
  { id: 'all', label: '전체' },
  { id: 'candidate-lee', label: '이OO' },
  { id: 'candidate-park', label: '박OO' },
  { id: 'candidate-kang', label: '강OO' },
  { id: 'candidate-choi', label: '최OO' }
];

const filterTabs: Array<{ id: HistoryFilter; label: string }> = [
  { id: 'all', label: '전체' },
  { id: 'fraud', label: '부정' },
  { id: 'suspicious', label: '의심' },
  { id: 'processed', label: '처리' },
  { id: 'confirmed', label: '확정' },
  { id: 'false-positive', label: '오탐' },
  { id: 'pending', label: '미처리' }
];

function getSummaryToneClass(tone: DetectionHistorySummary['tone']) {
  if (tone === 'red') {
    return 'border-red-100 bg-red-50/70 text-red-700';
  }

  if (tone === 'amber') {
    return 'border-amber-100 bg-amber-50/80 text-amber-700';
  }

  if (tone === 'slate') {
    return 'border-slate-200 bg-white text-slate-700';
  }

  return 'border-blue-100 bg-blue-50/80 text-blue-700';
}

function getScenarioDotClass(category: DetectionHistoryEntry['category']) {
  return category === 'fraud' ? 'bg-red-500' : 'bg-amber-500';
}

function getVerdictClass(category: DetectionHistoryEntry['category']) {
  return category === 'fraud'
    ? 'bg-red-50 text-red-700 ring-1 ring-inset ring-red-100'
    : 'bg-amber-50 text-amber-700 ring-1 ring-inset ring-amber-100';
}

function getResolutionClass(resolution: DetectionHistoryEntry['resolution']) {
  if (resolution === 'confirmed') {
    return 'bg-amber-50 text-amber-700';
  }

  if (resolution === 'false-positive') {
    return 'bg-emerald-50 text-emerald-700';
  }

  return 'bg-slate-100 text-slate-500';
}

function getResolutionLabel(resolution: DetectionHistoryEntry['resolution']) {
  if (resolution === 'confirmed') {
    return '확정';
  }

  if (resolution === 'false-positive') {
    return '오탐';
  }

  return '미처리';
}

export function DetectionHistoryPage({ userName, userEmail, userOrganization, onLogout, onProfileRefresh, onBackHome, onOpenDetail, onOpenDashboard, onOpenExamList, onDownloadExcel }: DetectionHistoryPageProps) {
  const [selectedExamId, setSelectedExamId] = useState('exam-1');
  const [selectedCandidateId, setSelectedCandidateId] = useState('all');
  const [activeFilter, setActiveFilter] = useState<HistoryFilter>('all');

  const filteredEntries = useMemo(() => {
    return historyEntries.filter((entry) => {
      if (entry.examId !== selectedExamId) {
        return false;
      }

      if (selectedCandidateId !== 'all' && entry.candidateId !== selectedCandidateId) {
        return false;
      }

      if (activeFilter === 'all') {
        return true;
      }

      if (activeFilter === 'fraud') {
        return entry.category === 'fraud';
      }

      if (activeFilter === 'suspicious') {
        return entry.category === 'suspicious';
      }

      if (activeFilter === 'processed') {
        return entry.resolution === 'confirmed' || entry.resolution === 'false-positive';
      }

      if (activeFilter === 'confirmed') {
        return entry.resolution === 'confirmed';
      }

      if (activeFilter === 'false-positive') {
        return entry.resolution === 'false-positive';
      }

      return entry.resolution === 'pending';
    });
  }, [activeFilter, selectedCandidateId, selectedExamId]);

  return (
    <main className="min-h-screen bg-[#f5f8ff] pb-7 text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />

      <div className="mx-auto mt-6 max-w-7xl px-6">
        <button type="button" onClick={onBackHome} className="text-sm font-semibold text-blue-600 transition hover:text-blue-500">
          홈으로
        </button>

        <div className="mt-5">
          <h1 className="text-3xl font-black tracking-tight">시험 목록</h1>
          <p className="mt-2 text-sm font-semibold text-slate-500">시험별, 응시자별 감지 이력을 확인할 수 있습니다.</p>
        </div>

        <section className="mt-8 rounded-[1.8rem] border border-slate-200 bg-white p-6 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
          <div className="flex flex-col gap-5 xl:flex-row xl:items-end xl:justify-between">
            <div className="grid flex-1 gap-4 md:grid-cols-[1.15fr_0.7fr_1.4fr]">
              <label className="space-y-2">
                <span className="text-sm font-extrabold text-slate-700">시험</span>
                <select
                  value={selectedExamId}
                  onChange={(event) => setSelectedExamId(event.target.value)}
                  className="h-12 w-full rounded-2xl border border-slate-200 bg-white px-4 text-sm font-semibold text-slate-700 outline-none"
                >
                  {examOptions.map((option) => (
                    <option key={option.id} value={option.id}>
                      {option.label}
                    </option>
                  ))}
                </select>
              </label>

              <label className="space-y-2">
                <span className="text-sm font-extrabold text-slate-700">응시자</span>
                <select
                  value={selectedCandidateId}
                  onChange={(event) => setSelectedCandidateId(event.target.value)}
                  className="h-12 w-full rounded-2xl border border-slate-200 bg-white px-4 text-sm font-semibold text-slate-700 outline-none"
                >
                  {candidateOptions.map((option) => (
                    <option key={option.id} value={option.id}>
                      {option.label}
                    </option>
                  ))}
                </select>
              </label>

              <div className="space-y-2">
                <span className="text-sm font-extrabold text-slate-700">유형</span>
                <div className="flex flex-wrap gap-2">
                  {filterTabs.map((tab) => (
                    <button
                      key={tab.id}
                      type="button"
                      onClick={() => setActiveFilter(tab.id)}
                      className={
                        activeFilter === tab.id
                          ? 'rounded-full bg-blue-100 px-4 py-2 text-sm font-bold text-blue-700'
                          : 'rounded-full bg-slate-100 px-4 py-2 text-sm font-bold text-slate-500 transition hover:bg-slate-200'
                      }
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={onDownloadExcel}
              className="inline-flex h-12 items-center justify-center rounded-2xl border border-slate-200 px-5 text-sm font-bold text-slate-600 transition hover:bg-slate-50"
            >
              엑셀 다운로드
            </button>
          </div>
        </section>

        <section className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          {summaryCards.map((card) => (
            <article
              key={card.label}
              className={`rounded-[1.6rem] border px-6 py-5 shadow-[0_14px_36px_rgba(15,23,42,0.04)] ${getSummaryToneClass(card.tone)}`}
            >
              <p className="text-sm font-extrabold">{card.label}</p>
              <p className="mt-2 text-4xl font-black tracking-tight">{card.value}</p>
            </article>
          ))}
        </section>

        <section className="mt-6 rounded-[1.8rem] border border-slate-200 bg-white p-4 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
          <div className="overflow-x-auto">
            <table className="min-w-full border-separate border-spacing-y-2 text-left">
              <thead>
                <tr className="text-sm font-extrabold text-slate-500">
                  <th className="rounded-l-2xl bg-slate-50 px-5 py-4">시간</th>
                  <th className="bg-slate-50 px-5 py-4">응시자</th>
                  <th className="bg-slate-50 px-5 py-4">시나리오</th>
                  <th className="bg-slate-50 px-5 py-4">VLM 판단</th>
                  <th className="bg-slate-50 px-5 py-4">신뢰도</th>
                  <th className="bg-slate-50 px-5 py-4">처리</th>
                  <th className="rounded-r-2xl bg-slate-50 px-5 py-4">상세</th>
                </tr>
              </thead>
              <tbody>
                {filteredEntries.map((entry) => (
                  <tr key={entry.id} className="text-sm font-semibold text-slate-700">
                    <td className="rounded-l-2xl bg-white px-5 py-4">{entry.time}</td>
                    <td className="bg-white px-5 py-4">
                      <div className="flex items-center gap-3">
                        <span className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-xs font-black text-blue-600">
                          {entry.candidateBadge}
                        </span>
                        <span>{entry.candidateName}</span>
                      </div>
                    </td>
                    <td className="bg-white px-5 py-4">
                      <div className="flex items-center gap-2">
                        <span className={`h-2.5 w-2.5 rounded-full ${getScenarioDotClass(entry.category)}`} />
                        <span>{entry.scenario}</span>
                      </div>
                    </td>
                    <td className="bg-white px-5 py-4">
                      <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getVerdictClass(entry.category)}`}>
                        {entry.vlmVerdict}
                      </span>
                    </td>
                    <td className="bg-white px-5 py-4">{entry.confidence}</td>
                    <td className="bg-white px-5 py-4">
                      <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getResolutionClass(entry.resolution)}`}>
                        {getResolutionLabel(entry.resolution)}
                      </span>
                    </td>
                    <td className="rounded-r-2xl bg-white px-5 py-4">
                      <button
                        type="button"
                        onClick={() => onOpenDetail?.(entry)}
                        className="text-sm font-extrabold text-blue-600 transition hover:text-blue-500"
                      >
                        보기 &gt;
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="mt-4 flex flex-col gap-3 px-2 text-sm font-semibold text-slate-500 md:flex-row md:items-center md:justify-between">
            <p>총 {filteredEntries.length}건 중 1-7 표시</p>
            <div className="flex items-center gap-2">
              <button type="button" className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500">
                ‹
              </button>
              <button type="button" className="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-600 text-sm font-black text-white">
                1
              </button>
              <button type="button" className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-sm font-black text-slate-500">
                2
              </button>
              <button type="button" className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-sm font-black text-slate-500">
                3
              </button>
              <button type="button" className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500">
                ›
              </button>
            </div>
          </div>
        </section>
      </div>
    </main>
  );
}
