import { useEffect, useMemo, useRef, useState } from 'react';
import { BsArrowLeftShort, BsArrowRightShort } from 'react-icons/bs';
import { LuChevronRight, LuCircleCheck, LuClipboardList, LuClock3, LuSearch, LuShieldAlert } from 'react-icons/lu';

import type { ProctorMeResponse } from '@shared/api';
import { AdminTopNav } from '@shared/ui/admin-mock';

type HistoryFilter = 'all' | 'confirmed' | 'false-positive' | 'pending';

type DetectionHistorySummary = {
  label: string;
  value: string;
  icon: typeof LuClipboardList;
  iconBg: string;
  iconColor: string;
  valueColor: string;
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
  onOpenActiveExamManagement?: () => void;
  onDownloadExcel?: () => void;
};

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
  { id: 'candidate-lee', label: '이OO' },
  { id: 'candidate-park', label: '박OO' },
  { id: 'candidate-kang', label: '강OO' },
  { id: 'candidate-choi', label: '최OO' }
];

const filterTabs: Array<{ id: HistoryFilter; label: string }> = [
  { id: 'all', label: '전체' },
  { id: 'confirmed', label: '확정' },
  { id: 'false-positive', label: '오탐' },
  { id: 'pending', label: '미처리' }
];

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

function getFilterTabClass(tabId: HistoryFilter, isActive: boolean) {
  const tones: Record<HistoryFilter, { active: string; inactive: string }> = {
    all: {
      active: 'border-blue-200 bg-blue-50 text-blue-700',
      inactive: 'border-slate-200 bg-white text-slate-500 hover:border-blue-200 hover:bg-blue-50 hover:text-blue-600'
    },
    confirmed: {
      active: 'border-amber-200 bg-amber-50 text-amber-700',
      inactive: 'border-slate-200 bg-white text-slate-500 hover:border-amber-200 hover:bg-amber-50 hover:text-amber-600'
    },
    'false-positive': {
      active: 'border-emerald-200 bg-emerald-50 text-emerald-700',
      inactive: 'border-slate-200 bg-white text-slate-500 hover:border-emerald-200 hover:bg-emerald-50 hover:text-emerald-600'
    },
    pending: {
      active: 'border-slate-300 bg-slate-100 text-slate-700',
      inactive: 'border-slate-200 bg-white text-slate-500 hover:border-slate-300 hover:bg-slate-100 hover:text-slate-700'
    }
  };

  return `rounded-full border px-4 py-2 text-sm font-bold transition ${isActive ? tones[tabId].active : tones[tabId].inactive}`;
}

export function DetectionHistoryPage({ userName, userEmail, userOrganization, onLogout, onProfileRefresh, onBackHome, onOpenDetail, onOpenDashboard, onOpenExamList, onOpenActiveExamManagement }: DetectionHistoryPageProps) {
  const [examSearchInput, setExamSearchInput] = useState('');
  const [candidateSearchInput, setCandidateSearchInput] = useState('');
  const [examSearchQuery, setExamSearchQuery] = useState('');
  const [candidateSearchQuery, setCandidateSearchQuery] = useState('');
  const [isExamComboboxOpen, setIsExamComboboxOpen] = useState(false);
  const [isCandidateComboboxOpen, setIsCandidateComboboxOpen] = useState(false);
  const [activeFilter, setActiveFilter] = useState<HistoryFilter>('all');
  const [currentPage, setCurrentPage] = useState(1);
  const [pageSize, setPageSize] = useState(5);
  const tableAreaRef = useRef<HTMLDivElement>(null);
  const hasSelectedExam = examSearchQuery.trim().length > 0;

  useEffect(() => {
    const updatePageSize = () => {
      const availableHeight = tableAreaRef.current?.clientHeight ?? 0;
      const headerHeight = 58;
      const rowHeight = 80;
      const nextPageSize = Math.max(1, Math.floor((availableHeight - headerHeight) / rowHeight));
      setPageSize(nextPageSize);
    };

    updatePageSize();
    window.setTimeout(updatePageSize, 0);
    window.addEventListener('resize', updatePageSize);

    return () => window.removeEventListener('resize', updatePageSize);
  }, []);

  const filteredExamOptions = useMemo(() => {
    const query = examSearchInput.trim().toLowerCase();
    return examOptions.filter((option) => !query || option.label.toLowerCase().includes(query));
  }, [examSearchInput]);

  const filteredCandidateOptions = useMemo(() => {
    const query = candidateSearchInput.trim().toLowerCase();
    return candidateOptions.filter((option) => !query || option.label.toLowerCase().includes(query));
  }, [candidateSearchInput]);

  const examSummaryEntries = useMemo(() => {
    const normalizedExamQuery = examSearchQuery.trim().toLowerCase();

    if (!normalizedExamQuery) {
      return [];
    }

    return historyEntries.filter((entry) => entry.examLabel.toLowerCase().includes(normalizedExamQuery));
  }, [examSearchQuery]);

  const summaryCards: DetectionHistorySummary[] = [
    {
      label: '전체 감지',
      value: `${examSummaryEntries.length}건`,
      icon: LuClipboardList,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600',
      valueColor: 'text-blue-600'
    },
    {
      label: '부정 확정',
      value: `${examSummaryEntries.filter((entry) => entry.resolution === 'confirmed').length}건`,
      icon: LuShieldAlert,
      iconBg: 'bg-rose-50',
      iconColor: 'text-rose-500',
      valueColor: 'text-rose-600'
    },
    {
      label: '오탐 처리',
      value: `${examSummaryEntries.filter((entry) => entry.resolution === 'false-positive').length}건`,
      icon: LuCircleCheck,
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-500',
      valueColor: 'text-amber-600'
    },
    {
      label: '미처리',
      value: `${examSummaryEntries.filter((entry) => entry.resolution === 'pending').length}건`,
      icon: LuClock3,
      iconBg: 'bg-slate-100',
      iconColor: 'text-slate-500',
      valueColor: 'text-slate-800'
    }
  ];

  const filteredEntries = useMemo(() => {
    const normalizedExamQuery = examSearchQuery.trim().toLowerCase();
    const normalizedCandidateQuery = candidateSearchQuery.trim().toLowerCase();

    return historyEntries.filter((entry) => {
      if (normalizedExamQuery && !entry.examLabel.toLowerCase().includes(normalizedExamQuery)) {
        return false;
      }

      if (normalizedCandidateQuery && !entry.candidateName.toLowerCase().includes(normalizedCandidateQuery)) {
        return false;
      }

      if (activeFilter === 'all') {
        return true;
      }

      if (activeFilter === 'confirmed') {
        return entry.resolution === 'confirmed';
      }

      if (activeFilter === 'false-positive') {
        return entry.resolution === 'false-positive';
      }

      return entry.resolution === 'pending';
    });
  }, [activeFilter, candidateSearchQuery, examSearchQuery]);

  const handleApplySearch = () => {
    setExamSearchQuery(examSearchInput);
    setCandidateSearchQuery(candidateSearchInput);
    setCurrentPage(1);
  };

  const pageCount = Math.max(1, Math.ceil(filteredEntries.length / pageSize));
  const safeCurrentPage = Math.min(currentPage, pageCount);
  const pagedEntries = filteredEntries.slice((safeCurrentPage - 1) * pageSize, safeCurrentPage * pageSize);

  return (
    <main className="flex h-screen flex-col overflow-hidden bg-[#f5f8ff] text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onOpenTodayExams={onOpenActiveExamManagement} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />

      <div className="mx-auto flex min-h-0 w-full max-w-7xl flex-1 flex-col overflow-hidden px-6 py-4">
        <nav className="flex shrink-0 items-center gap-2 text-sm font-semibold">
          <button type="button" onClick={onBackHome} className="text-slate-500 transition hover:text-blue-600">
            감독관 홈
          </button>
          <LuChevronRight className="h-4 w-4 text-slate-300" />
          <span className="text-slate-900">시험 목록</span>
        </nav>

        <section className="mt-3 grid shrink-0 grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-4">
          {summaryCards.map((card) => {
            const Icon = card.icon;

            return (
              <article key={card.label} className="rounded-2xl border border-slate-200 bg-white px-5 py-4 shadow-sm">
                <div className="flex items-center gap-4">
                  <div className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-full ${card.iconBg}`}>
                    <Icon className={`h-6 w-6 ${card.iconColor}`} />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-slate-600">{card.label}</p>
                    <p className={`mt-0.5 text-3xl font-bold tracking-tight ${card.valueColor}`}>{card.value}</p>
                  </div>
                </div>
              </article>
            );
          })}
        </section>

        <section className="mt-3 flex min-h-0 flex-1 flex-col rounded-[1.8rem] border border-slate-200 bg-white p-4 shadow-[0_16px_44px_rgba(15,23,42,0.05)]">
          <div className="mb-3 flex shrink-0 flex-wrap items-end gap-3 border-b border-slate-100 pb-3">
            <label className="w-full space-y-1.5 sm:w-56">
              <span className="text-xs font-extrabold text-slate-600">시험 명</span>
              <div className="relative">
                <LuSearch className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={examSearchInput}
                  onFocus={() => setIsExamComboboxOpen(true)}
                  onBlur={() => window.setTimeout(() => setIsExamComboboxOpen(false), 120)}
                  onChange={(event) => {
                    setExamSearchInput(event.target.value);
                    setIsExamComboboxOpen(true);
                  }}
                  onKeyDown={(event) => {
                    if (event.key === 'Enter') {
                      handleApplySearch();
                      setIsExamComboboxOpen(false);
                    }
                  }}
                  className="h-10 w-full rounded-xl border border-slate-200 bg-white pl-9 pr-8 text-sm font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  placeholder="시험명 검색 또는 선택"
                />
                <LuChevronRight className={`pointer-events-none absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 rotate-90 text-slate-400 transition ${isExamComboboxOpen ? '-rotate-90' : ''}`} />
                {isExamComboboxOpen ? (
                  <div className="absolute left-0 top-[calc(100%+8px)] z-40 w-full rounded-xl border border-slate-200 bg-white p-1.5 shadow-[0_18px_40px_rgba(15,23,42,0.12)]">
                    <button
                      type="button"
                      onMouseDown={(event) => event.preventDefault()}
                      onClick={() => {
                        setExamSearchInput('');
                        setExamSearchQuery('');
                        setIsExamComboboxOpen(false);
                      }}
                      className="flex w-full rounded-lg px-3 py-2 text-left text-sm font-semibold text-slate-500 transition hover:bg-slate-50 hover:text-slate-900"
                    >
                      전체 시험
                    </button>
                    <div className="mt-1 max-h-36 overflow-y-auto border-t border-slate-100 pt-1">
                      {filteredExamOptions.map((option) => (
                        <button
                          key={option.id}
                          type="button"
                          onMouseDown={(event) => event.preventDefault()}
                          onClick={() => {
                            setExamSearchInput(option.label);
                            setExamSearchQuery(option.label);
                            setIsExamComboboxOpen(false);
                          }}
                          className="flex w-full rounded-lg px-3 py-2 text-left text-sm font-semibold text-slate-600 transition hover:bg-blue-50 hover:text-blue-600"
                        >
                          {option.label}
                        </button>
                      ))}
                    </div>
                  </div>
                ) : null}
              </div>
            </label>

            <label className="w-full space-y-1.5 sm:w-44">
              <span className="text-xs font-extrabold text-slate-600">응시자 명</span>
              <div className="relative">
                <LuSearch className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  value={candidateSearchInput}
                  onFocus={() => setIsCandidateComboboxOpen(true)}
                  onBlur={() => window.setTimeout(() => setIsCandidateComboboxOpen(false), 120)}
                  onChange={(event) => {
                    setCandidateSearchInput(event.target.value);
                    setIsCandidateComboboxOpen(true);
                  }}
                  onKeyDown={(event) => {
                    if (event.key === 'Enter') {
                      handleApplySearch();
                      setIsCandidateComboboxOpen(false);
                    }
                  }}
                  className="h-10 w-full rounded-xl border border-slate-200 bg-white pl-9 pr-8 text-sm font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  placeholder="검색 또는 선택"
                />
                <LuChevronRight className={`pointer-events-none absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 rotate-90 text-slate-400 transition ${isCandidateComboboxOpen ? '-rotate-90' : ''}`} />
                {isCandidateComboboxOpen ? (
                  <div className="absolute left-0 top-[calc(100%+8px)] z-40 w-full rounded-xl border border-slate-200 bg-white p-1.5 shadow-[0_18px_40px_rgba(15,23,42,0.12)]">
                    <button
                      type="button"
                      onMouseDown={(event) => event.preventDefault()}
                      onClick={() => {
                        setCandidateSearchInput('');
                        setCandidateSearchQuery('');
                        setIsCandidateComboboxOpen(false);
                      }}
                      className="flex w-full rounded-lg px-3 py-2 text-left text-sm font-semibold text-slate-500 transition hover:bg-slate-50 hover:text-slate-900"
                    >
                      전체 응시자
                    </button>
                    <div className="mt-1 max-h-36 overflow-y-auto border-t border-slate-100 pt-1">
                      {filteredCandidateOptions.map((option) => (
                        <button
                          key={option.id}
                          type="button"
                          onMouseDown={(event) => event.preventDefault()}
                          onClick={() => {
                            setCandidateSearchInput(option.label);
                            setCandidateSearchQuery(option.label);
                            setIsCandidateComboboxOpen(false);
                          }}
                          className="flex w-full rounded-lg px-3 py-2 text-left text-sm font-semibold text-slate-600 transition hover:bg-blue-50 hover:text-blue-600"
                        >
                          {option.label}
                        </button>
                      ))}
                    </div>
                  </div>
                ) : null}
              </div>
            </label>

            <button
              type="button"
              onClick={handleApplySearch}
              className="inline-flex h-10 items-center justify-center gap-1.5 rounded-xl bg-blue-600 px-4 text-sm font-bold text-white shadow-[0_8px_18px_rgba(37,99,235,0.16)] transition hover:bg-blue-700"
            >
              <LuSearch className="h-4 w-4" />
              검색
            </button>

            <div className="min-w-0 flex-1 space-y-1.5 sm:ml-2">
              <span className="text-xs font-extrabold text-slate-600">유형</span>
              <div className="flex flex-wrap items-center gap-2">
                {filterTabs.map((tab) => (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => setActiveFilter(tab.id)}
                    className={getFilterTabClass(tab.id, activeFilter === tab.id)}
                  >
                    {tab.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
          <div ref={tableAreaRef} className="flex min-h-0 flex-1 flex-col overflow-x-auto">
            <table className={`min-w-full table-fixed border-separate border-spacing-y-2 text-left ${hasSelectedExam ? 'shrink-0' : 'h-full flex-1'}`}>
              <colgroup>
                <col className="w-[12%]" />
                <col className="w-[14%]" />
                <col className="w-[18%]" />
                <col className="w-[22%]" />
                <col className="w-[10%]" />
                <col className="w-[12%]" />
                <col className="w-[12%]" />
              </colgroup>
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
                    {hasSelectedExam ? (
                  pagedEntries.map((entry) => (
                      <tr key={entry.id} className="h-[4.5rem] text-sm font-semibold text-slate-700">
                        <td className="h-[4.5rem] rounded-l-2xl bg-white px-5 py-0">{entry.time}</td>
                        <td className="h-[4.5rem] bg-white px-5 py-0">
                          <div className="flex items-center gap-3">
                            <span className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-xs font-black text-blue-600">
                              {entry.candidateBadge}
                            </span>
                            <span>{entry.candidateName}</span>
                          </div>
                        </td>
                        <td className="h-[4.5rem] bg-white px-5 py-0">
                          <div className="flex items-center gap-2">
                            <span className={`h-2.5 w-2.5 rounded-full ${getScenarioDotClass(entry.category)}`} />
                            <span>{entry.scenario}</span>
                          </div>
                        </td>
                        <td className="h-[4.5rem] bg-white px-5 py-0">
                          <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getVerdictClass(entry.category)}`}>
                            {entry.vlmVerdict}
                          </span>
                        </td>
                        <td className="h-[4.5rem] bg-white px-5 py-0">{entry.confidence}</td>
                        <td className="h-[4.5rem] bg-white px-5 py-0">
                          <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getResolutionClass(entry.resolution)}`}>
                            {getResolutionLabel(entry.resolution)}
                          </span>
                        </td>
                        <td className="h-[4.5rem] rounded-r-2xl bg-white px-5 py-0">
                          <button
                            type="button"
                            onClick={() => onOpenDetail?.(entry)}
                            className="text-sm font-extrabold text-blue-600 transition hover:text-blue-500"
                          >
                            보기 &gt;
                          </button>
                        </td>
                      </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan={7} className="h-full min-h-[14rem] rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 px-5 text-center text-sm font-semibold text-slate-500">
                      시험을 선택하세요
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {hasSelectedExam ? (
            <>
              <div className="mt-3 flex shrink-0 items-center justify-center gap-2 px-2 text-sm font-semibold text-slate-500">
                <button
                  type="button"
                  onClick={() => setCurrentPage((page) => Math.max(1, page - 1))}
                  disabled={safeCurrentPage === 1}
                  className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                  aria-label="이전 페이지"
                >
                  <BsArrowLeftShort className="h-5 w-5" />
                </button>
                {Array.from({ length: pageCount }, (_, index) => index + 1).map((page) => (
                  <button
                    key={page}
                    type="button"
                    onClick={() => setCurrentPage(page)}
                    className={
                      page === safeCurrentPage
                        ? 'flex h-9 min-w-9 items-center justify-center rounded-xl bg-blue-600 px-3 text-sm font-black text-white'
                        : 'flex h-9 min-w-9 items-center justify-center rounded-xl border border-slate-200 bg-white px-3 text-sm font-black text-slate-500 transition hover:bg-slate-50'
                    }
                  >
                    {page}
                  </button>
                ))}
                <button
                  type="button"
                  onClick={() => setCurrentPage((page) => Math.min(pageCount, page + 1))}
                  disabled={safeCurrentPage === pageCount}
                  className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                  aria-label="다음 페이지"
                >
                  <BsArrowRightShort className="h-5 w-5" />
                </button>
              </div>
            </>
          ) : null}
        </section>
      </div>
    </main>
  );
}
