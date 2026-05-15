import { useCallback, useEffect, useMemo, useState } from 'react';
import { BsArrowLeftShort, BsArrowRightShort } from 'react-icons/bs';
import { LuCalendarDays, LuChevronDown, LuChevronRight, LuCircleCheck, LuClipboardList, LuClock3, LuLoader, LuSearch, LuShieldAlert } from 'react-icons/lu';
// 1
import {
  getDetectionLogDetail,
  getDetectionLogs,
  getExamExaminees,
  updateDetectionLogVerdict,
  type DetectionLogDetailResponse,
  type DetectionLogInfoResponse,
  type DetectionTypeValue,
  type ProctorMeResponse
} from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav } from '@shared/ui/admin-mock';
import { getVlmDisplayContent } from '@shared/utils/vlm';

type DetectionFilterValue = 'all' | DetectionTypeValue | 'pending';

type DetectionHistoryPageProps = {
  exams: AppExam[];
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onBackHome?: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onOpenActiveExamManagement?: () => void;
  initialExamId?: string | null;
};

type CandidateOption = {
  examineeId: number;
  name: string;
  email: string;
};

type DropdownOption = {
  value: string;
  label: string;
};

const PAGE_SIZE = 10;
const dropdownButtonClassName =
  'flex h-10 w-full items-center justify-between gap-2 rounded-xl border border-slate-200 bg-white px-3 text-left text-sm font-semibold text-slate-700 shadow-sm outline-none transition hover:border-slate-300 focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:cursor-not-allowed disabled:bg-slate-50 disabled:text-slate-400';
const dropdownPanelClassName =
  'absolute left-0 top-[calc(100%+0.35rem)] z-50 max-h-64 w-full overflow-y-auto rounded-xl border border-slate-200 bg-white p-1.5 shadow-[0_18px_45px_rgba(15,23,42,0.14)] [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden';

function HistoryDropdown({
  value,
  options,
  disabled = false,
  searchValue,
  searchPlaceholder,
  isOpen,
  onToggle,
  onSearchChange,
  onSelect
}: {
  value: string;
  options: DropdownOption[];
  disabled?: boolean;
  searchValue?: string;
  searchPlaceholder?: string;
  isOpen: boolean;
  onToggle: () => void;
  onSearchChange?: (value: string) => void;
  onSelect: (value: string) => void;
}) {
  const selectedOption = options.find((option) => option.value === value) ?? options[0];
  const normalizedSearchValue = searchValue?.trim().toLowerCase() ?? '';
  const visibleOptions = normalizedSearchValue
    ? options.filter((option) => option.label.toLowerCase().includes(normalizedSearchValue))
    : options;

  return (
    <div className="relative">
      <button type="button" disabled={disabled} onClick={onToggle} className={dropdownButtonClassName}>
        <span className="min-w-0 truncate">{selectedOption?.label ?? '-'}</span>
        <LuChevronDown className={`h-4 w-4 shrink-0 text-slate-400 transition ${isOpen ? 'rotate-180' : ''}`} />
      </button>
      {isOpen && !disabled ? (
        <div className={dropdownPanelClassName}>
          {onSearchChange ? (
            <div className="sticky top-0 z-10 bg-white pb-1">
              <input
                value={searchValue ?? ''}
                onChange={(event) => onSearchChange(event.target.value)}
                onClick={(event) => event.stopPropagation()}
                placeholder={searchPlaceholder ?? '검색'}
                className="h-9 w-full rounded-lg border border-slate-200 px-3 text-sm font-semibold text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              />
            </div>
          ) : null}
          {visibleOptions.map((option) => {
            const isSelected = option.value === value;

            return (
              <button
                key={option.value || 'empty'}
                type="button"
                onClick={() => onSelect(option.value)}
                className={`flex w-full items-center rounded-lg px-3 py-2 text-left text-sm font-semibold transition ${
                  isSelected ? 'bg-blue-50 text-blue-700' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                }`}
              >
                <span className="truncate">{option.label}</span>
              </button>
            );
          })}
          {visibleOptions.length === 0 ? <div className="px-3 py-4 text-center text-sm font-semibold text-slate-400">검색 결과가 없습니다.</div> : null}
        </div>
      ) : null}
    </div>
  );
}

function getDetectionTypeLabel(type: DetectionTypeValue) {
  return type === 'CHEATING' ? '부정행위' : '의심행동';
}

function getVerdictLabel(verdict: boolean | null) {
  if (verdict === true) {
    return '부정 확정';
  }

  if (verdict === false) {
    return '오탐 처리';
  }

  return '미처리';
}

function getVerdictClass(verdict: boolean | null) {
  if (verdict === true) {
    return 'bg-rose-50 text-rose-700';
  }

  if (verdict === false) {
    return 'bg-slate-100 text-slate-700';
  }

  return 'bg-slate-100 text-slate-600';
}

function getDetectionTypeClass(type: DetectionTypeValue) {
  return type === 'CHEATING'
    ? 'bg-red-50 text-red-700 ring-1 ring-inset ring-red-100'
    : 'bg-amber-50 text-amber-700 ring-1 ring-inset ring-amber-100';
}

function getDetectionDotClass(type: DetectionTypeValue) {
  return type === 'CHEATING' ? 'bg-red-500' : 'bg-amber-500';
}

function formatDetectedAt(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat('ko-KR', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  }).format(date);
}

function formatConfidence(value: number | string | null) {
  if (value === null || value === undefined) {
    return '-';
  }

  const numeric = Number(value);
  if (Number.isNaN(numeric)) {
    return String(value);
  }

  return `${Math.round(numeric * 100)}%`;
}

function getCandidateLabel(candidatesById: Map<number, CandidateOption>, examineeId: number) {
  const candidate = candidatesById.get(examineeId);
  return candidate ? `${candidate.name} (${candidate.email})` : `응시자 #${examineeId}`;
}

export function DetectionHistoryPage({
  exams,
  userName,
  userEmail,
  userOrganization,
  onLogout,
  onProfileRefresh,
  onBackHome,
  onOpenDashboard,
  onOpenExamList,
  onOpenActiveExamManagement,
  initialExamId
}: DetectionHistoryPageProps) {
  const [selectedExamId, setSelectedExamId] = useState('');
  const [selectedExamineeId, setSelectedExamineeId] = useState('');
  const [detectionFilter, setDetectionFilter] = useState<DetectionFilterValue>('all');
  const [currentPage, setCurrentPage] = useState(1);
  const [logs, setLogs] = useState<DetectionLogInfoResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [candidates, setCandidates] = useState<CandidateOption[]>([]);
  const [selectedDetail, setSelectedDetail] = useState<DetectionLogDetailResponse | null>(null);
  const [detailLoadingId, setDetailLoadingId] = useState<number | null>(null);
  const [updatingVerdictId, setUpdatingVerdictId] = useState<number | null>(null);
  const [openDropdown, setOpenDropdown] = useState<'exam' | 'candidate' | 'type' | null>(null);
  const [examSearchKeyword, setExamSearchKeyword] = useState('');
  const [candidateSearchKeyword, setCandidateSearchKeyword] = useState('');

  const finishedExams = useMemo(() => exams.filter((exam) => exam.status === 'finished'), [exams]);
  const examOptions = useMemo<DropdownOption[]>(() => [{ value: '', label: '시험 선택' }, ...finishedExams.map((exam) => ({ value: exam.id, label: exam.title }))], [finishedExams]);
  const candidateOptions = useMemo<DropdownOption[]>(
    () => [{ value: '', label: '전체 응시자' }, ...candidates.map((candidate) => ({ value: String(candidate.examineeId), label: `${candidate.name} (${candidate.email})` }))],
    [candidates]
  );
  const detectionTypeOptions = useMemo<DropdownOption[]>(
    () => [
      { value: 'all', label: '전체' },
      { value: 'CHEATING', label: '부정행위' },
      { value: 'SUSPICIOUS', label: '의심행동' },
      { value: 'pending', label: '미처리' }
    ],
    []
  );
  const selectedExam = finishedExams.find((exam) => exam.id === selectedExamId);
  const candidatesById = useMemo(() => new Map(candidates.map((candidate) => [candidate.examineeId, candidate])), [candidates]);
  const pageCount = Math.max(1, totalPages);
  const safeCurrentPage = Math.min(currentPage, pageCount);
  const shouldFillTable = isLoading || Boolean(loadError) || (!selectedExamId && !selectedExamineeId) || logs.length === 0;

  useEffect(() => {
    if (!initialExamId) {
      return;
    }

    const initialExam = finishedExams.find((exam) => exam.id === initialExamId);
    setSelectedExamId(initialExamId);
    setExamSearchKeyword(initialExam?.title ?? '');
  }, [finishedExams, initialExamId]);

  const loadLogs = useCallback(async () => {
    if (!selectedExamId && !selectedExamineeId) {
      setLogs([]);
      setTotalElements(0);
      setTotalPages(1);
      setLoadError('');
      return;
    }

    setIsLoading(true);
    setLoadError('');

    try {
      const response = await getDetectionLogs({
        examId: selectedExamId || undefined,
        examineeId: selectedExamineeId || undefined,
        detectionType: detectionFilter === 'CHEATING' || detectionFilter === 'SUSPICIOUS' ? detectionFilter : undefined,
        verdict: detectionFilter === 'pending' ? 'pending' : undefined,
        page: currentPage - 1,
        size: PAGE_SIZE
      });

      setLogs(response.logs);
      setTotalElements(response.totalElements);
      setTotalPages(Math.max(1, response.totalPages));
    } catch (error) {
      setLogs([]);
      setTotalElements(0);
      setTotalPages(1);
      setLoadError(error instanceof Error ? error.message : '감지 로그를 불러오지 못했습니다.');
    } finally {
      setIsLoading(false);
    }
  }, [currentPage, detectionFilter, selectedExamId, selectedExamineeId]);

  useEffect(() => {
    void loadLogs();
  }, [loadLogs]);

  useEffect(() => {
    setSelectedExamineeId('');
    setCandidates([]);

    if (!selectedExamId) {
      return;
    }

    let isMounted = true;
    const loadCandidates = async () => {
      const loadedCandidates: CandidateOption[] = [];
      let page = 0;
      let isLast = false;

      do {
        const response = await getExamExaminees(selectedExamId, { page, size: 100 });
        loadedCandidates.push(...response.examinees.map((candidate) => ({ examineeId: candidate.examineeId, name: candidate.name, email: candidate.email })));
        isLast = response.isLast;
        page += 1;
      } while (!isLast && page < 10);

      if (isMounted) {
        setCandidates(loadedCandidates);
      }
    };

    void loadCandidates().catch(() => {
      if (isMounted) {
        setCandidates([]);
      }
    });

    return () => {
      isMounted = false;
    };
  }, [selectedExamId]);

  useEffect(() => {
    setCurrentPage(1);
  }, [detectionFilter, selectedExamId, selectedExamineeId]);

  const summaryCards = [
    {
      label: '검색 결과',
      value: `${totalElements}건`,
      icon: LuClipboardList,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600',
      valueColor: 'text-blue-600'
    },
    {
      label: '부정 확정',
      value: `${logs.filter((entry) => entry.verdict === true).length}건`,
      icon: LuShieldAlert,
      iconBg: 'bg-rose-50',
      iconColor: 'text-rose-500',
      valueColor: 'text-rose-600'
    },
    {
      label: '오탐 처리',
      value: `${logs.filter((entry) => entry.verdict === false).length}건`,
      icon: LuCircleCheck,
      iconBg: 'bg-slate-100',
      iconColor: 'text-slate-500',
      valueColor: 'text-slate-700'
    },
    {
      label: '미처리',
      value: `${logs.filter((entry) => entry.verdict === null).length}건`,
      icon: LuClock3,
      iconBg: 'bg-slate-100',
      iconColor: 'text-slate-500',
      valueColor: 'text-slate-800'
    }
  ];
  const selectedVlmContent = selectedDetail ? getVlmDisplayContent(selectedDetail.vlmResult, selectedDetail.vlmScenario, '-') : null;

  const openDetail = async (logId: number) => {
    setDetailLoadingId(logId);
    try {
      const detail = await getDetectionLogDetail(logId);
      setSelectedDetail(detail);
    } finally {
      setDetailLoadingId(null);
    }
  };

  const handleUpdateVerdict = async (logId: number, verdict: boolean) => {
    setUpdatingVerdictId(logId);
    try {
      await updateDetectionLogVerdict(logId, verdict);
      await loadLogs();
      if (selectedDetail?.logId === logId) {
        setSelectedDetail(await getDetectionLogDetail(logId));
      }
    } finally {
      setUpdatingVerdictId(null);
    }
  };

  return (
    <main className="flex h-screen flex-col overflow-hidden bg-[#f5f8ff] text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onOpenTodayExams={onOpenActiveExamManagement} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />

      <div className="mx-auto flex min-h-0 w-full max-w-[1360px] flex-1 flex-col overflow-hidden px-6 py-4">
        <nav className="flex h-5 shrink-0 items-center gap-2 text-sm font-semibold leading-none">
          <button type="button" onClick={onBackHome} className="text-slate-500 transition hover:text-blue-600">
            감독관 홈
          </button>
          <LuChevronRight className="h-4 w-4 text-slate-300" />
          <span className="text-blue-600">종료 시험 관리</span>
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
            <label className="w-full space-y-1.5 sm:w-64">
              <span className="text-xs font-extrabold text-slate-600">시험</span>
              <HistoryDropdown
                value={selectedExamId}
                options={examOptions}
                searchValue={examSearchKeyword}
                searchPlaceholder="시험명 검색"
                isOpen={openDropdown === 'exam'}
                onToggle={() => setOpenDropdown((current) => (current === 'exam' ? null : 'exam'))}
                onSearchChange={setExamSearchKeyword}
                onSelect={(value) => {
                  setSelectedExamId(value);
                  setOpenDropdown(null);
                  setExamSearchKeyword('');
                }}
              />
            </label>

            <label className="w-full space-y-1.5 sm:w-56">
              <span className="text-xs font-extrabold text-slate-600">응시자</span>
              <HistoryDropdown
                value={selectedExamineeId}
                options={candidateOptions}
                disabled={!selectedExamId}
                searchValue={candidateSearchKeyword}
                searchPlaceholder="응시자 검색"
                isOpen={openDropdown === 'candidate'}
                onToggle={() => setOpenDropdown((current) => (current === 'candidate' ? null : 'candidate'))}
                onSearchChange={setCandidateSearchKeyword}
                onSelect={(value) => {
                  setSelectedExamineeId(value);
                  setOpenDropdown(null);
                  setCandidateSearchKeyword('');
                }}
              />
            </label>

            <label className="w-full space-y-1.5 sm:w-40">
              <span className="text-xs font-extrabold text-slate-600">감지 유형</span>
              <HistoryDropdown
                value={detectionFilter}
                options={detectionTypeOptions}
                isOpen={openDropdown === 'type'}
                onToggle={() => setOpenDropdown((current) => (current === 'type' ? null : 'type'))}
                onSelect={(value) => {
                  setDetectionFilter(value as DetectionFilterValue);
                  setOpenDropdown(null);
                }}
              />
            </label>

            <button type="button" onClick={() => void loadLogs()} className="inline-flex h-10 items-center justify-center gap-1.5 rounded-xl bg-blue-600 px-4 text-sm font-bold text-white shadow-[0_8px_18px_rgba(37,99,235,0.16)] transition hover:bg-blue-700">
              <LuSearch className="h-4 w-4" />
              조회
            </button>

          </div>

          {selectedExam ? (
            <section className="mb-2 shrink-0 px-2 sm:px-3">
              <p className="text-xs font-extrabold text-blue-600">시험 명</p>
              <h2 className="mt-1 truncate text-2xl font-black text-slate-950">{selectedExam.title}</h2>
              <div className="mt-2 flex flex-wrap items-center gap-3 text-sm font-bold text-slate-600">
                <span className="inline-flex items-center gap-1.5">
                  <LuCalendarDays className="h-4 w-4 text-blue-500" />
                  {selectedExam.date}
                </span>
                <span className="hidden h-4 w-px bg-slate-200 sm:block" />
                <span className="inline-flex items-center gap-1.5">
                  <LuClock3 className="h-4 w-4 text-blue-500" />
                  {selectedExam.time} - {selectedExam.endTime}
                </span>
              </div>
            </section>
          ) : null}

          <div className="flex min-h-0 flex-1 scroll-smooth flex-col overflow-x-auto [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
            <table className={`min-w-full table-fixed border-separate border-spacing-y-2 text-left ${shouldFillTable ? 'h-full' : ''}`}>
              <colgroup>
                <col className="w-[13%]" />
                <col className="w-[23%]" />
                <col className="w-[16%]" />
                <col className="w-[14%]" />
                <col className="w-[10%]" />
                <col className="w-[12%]" />
                <col className="w-[12%]" />
              </colgroup>
              <thead>
                <tr className="text-sm font-extrabold text-slate-500">
                  <th className="rounded-l-2xl bg-slate-50 px-5 py-4">감지 시각</th>
                  <th className="bg-slate-50 px-5 py-4">응시자</th>
                  <th className="bg-slate-50 px-5 py-4">시나리오</th>
                  <th className="bg-slate-50 px-5 py-4">감지 유형</th>
                  <th className="bg-slate-50 px-5 py-4">신뢰도</th>
                  <th className="bg-slate-50 px-5 py-4">판정</th>
                  <th className="rounded-r-2xl bg-slate-50 px-5 py-4">관리</th>
                </tr>
              </thead>
              <tbody className={shouldFillTable ? 'h-full' : undefined}>
                {isLoading ? (
                  <tr className="h-full">
                    <td colSpan={7} className="h-full min-h-[22rem] rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 px-5 text-center text-sm font-semibold text-slate-500">
                      <span className="inline-flex items-center gap-2">
                        <LuLoader className="h-4 w-4 animate-spin" />
                        감지 로그를 불러오는 중입니다.
                      </span>
                    </td>
                  </tr>
                ) : loadError ? (
                  <tr className="h-full">
                    <td colSpan={7} className="h-full min-h-[22rem] rounded-2xl border border-dashed border-rose-200 bg-rose-50/60 px-5 text-center text-sm font-semibold text-rose-600">
                      {loadError}
                    </td>
                  </tr>
                ) : !selectedExamId && !selectedExamineeId ? (
                  <tr className="h-full">
                    <td colSpan={7} className="h-full min-h-[22rem] rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 px-5 text-center text-sm font-semibold text-slate-500">
                      감지 로그를 조회할 시험을 선택하세요.
                    </td>
                  </tr>
                ) : logs.length > 0 ? (
                  logs.map((entry) => (
                    <tr key={entry.logId} className="h-[4.5rem] text-sm font-semibold text-slate-700">
                      <td className="h-[4.5rem] rounded-l-2xl bg-white px-5 py-0">{formatDetectedAt(entry.detectedAt)}</td>
                      <td className="h-[4.5rem] bg-white px-5 py-0">{getCandidateLabel(candidatesById, entry.examineeId)}</td>
                      <td className="h-[4.5rem] bg-white px-5 py-0">
                        <div className="flex items-center gap-2">
                          <span className={`h-2.5 w-2.5 rounded-full ${getDetectionDotClass(entry.detectionType)}`} />
                          <span>{entry.vlmScenario}</span>
                        </div>
                      </td>
                      <td className="h-[4.5rem] bg-white px-5 py-0">
                        <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getDetectionTypeClass(entry.detectionType)}`}>
                          {getDetectionTypeLabel(entry.detectionType)}
                        </span>
                      </td>
                      <td className="h-[4.5rem] bg-white px-5 py-0">{formatConfidence(entry.confidence)}</td>
                      <td className="h-[4.5rem] bg-white px-5 py-0">
                        <span className={`inline-flex rounded-full px-3 py-1 text-xs font-extrabold ${getVerdictClass(entry.verdict)}`}>
                          {getVerdictLabel(entry.verdict)}
                        </span>
                      </td>
                      <td className="h-[4.5rem] rounded-r-2xl bg-white px-5 py-0">
                        <button type="button" onClick={() => void openDetail(entry.logId)} className="text-sm font-extrabold text-blue-600 transition hover:text-blue-500">
                          {detailLoadingId === entry.logId ? '로딩 중' : '보기 >'}
                        </button>
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr className="h-full">
                    <td colSpan={7} className="h-full min-h-[22rem] rounded-2xl border border-dashed border-slate-200 bg-slate-50/70 px-5 text-center text-sm font-semibold text-slate-500">
                      조건에 맞는 감지 로그가 없습니다.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          <div className="mt-3 flex shrink-0 items-center justify-center gap-2 px-2 text-sm font-semibold text-slate-500">
            <button type="button" onClick={() => setCurrentPage((page) => Math.max(1, page - 1))} disabled={safeCurrentPage === 1} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40" aria-label="이전 페이지">
              <BsArrowLeftShort className="h-5 w-5" />
            </button>
            <span className="text-sm font-semibold text-slate-500">
              {safeCurrentPage} / {pageCount}
            </span>
            <button type="button" onClick={() => setCurrentPage((page) => Math.min(pageCount, page + 1))} disabled={safeCurrentPage === pageCount} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40" aria-label="다음 페이지">
              <BsArrowRightShort className="h-5 w-5" />
            </button>
          </div>
        </section>
      </div>

      {selectedDetail ? (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/45 px-6">
          <section className="w-full max-w-2xl rounded-2xl bg-white p-6 shadow-[0_24px_80px_rgba(15,23,42,0.22)]">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-sm font-bold text-blue-600">감지 로그 #{selectedDetail.logId}</p>
                <h2 className="mt-1 text-xl font-black text-slate-950">{selectedVlmContent?.title ?? selectedDetail.vlmScenario}</h2>
                <p className="mt-1 text-sm font-semibold text-slate-500">{formatDetectedAt(selectedDetail.detectedAt)} · {getCandidateLabel(candidatesById, selectedDetail.examineeId)}</p>
              </div>
              <button type="button" onClick={() => setSelectedDetail(null)} className="rounded-lg border border-slate-200 px-3 py-2 text-sm font-bold text-slate-600 transition hover:bg-slate-50">
                닫기
              </button>
            </div>

            <div className="mt-5 grid gap-3 text-sm font-semibold text-slate-700 sm:grid-cols-2">
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs font-extrabold text-slate-500">감지 유형</p>
                <p className="mt-1">{getDetectionTypeLabel(selectedDetail.detectionType)}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs font-extrabold text-slate-500">신뢰도</p>
                <p className="mt-1">{formatConfidence(selectedDetail.confidence)}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-4 sm:col-span-2">
                <p className="text-xs font-extrabold text-slate-500">VLM 판단</p>
                <p className="mt-1 leading-6">{selectedVlmContent?.description || '-'}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-4 sm:col-span-2">
                <p className="text-xs font-extrabold text-slate-500">감지 이미지</p>
                {selectedDetail.imageUrl ? (
                  <a href={selectedDetail.imageUrl} target="_blank" rel="noreferrer" className="mt-2 flex max-h-[24rem] min-h-[14rem] w-full items-center justify-center overflow-hidden rounded-xl border border-dashed border-slate-300 bg-white">
                    <img src={selectedDetail.imageUrl} alt={`${selectedVlmContent?.title ?? selectedDetail.vlmScenario} 감지 이미지`} className="max-h-[24rem] w-full object-contain" loading="lazy" />
                  </a>
                ) : (
                  <p className="mt-1">-</p>
                )}
              </div>
            </div>

            <div className="mt-5 flex flex-wrap justify-end gap-2">
              <button type="button" onClick={() => void handleUpdateVerdict(selectedDetail.logId, false)} disabled={updatingVerdictId === selectedDetail.logId} className="rounded-xl border border-slate-200 bg-slate-100 px-4 py-2 text-sm font-bold text-slate-700 transition hover:bg-slate-200 disabled:opacity-50">
                오탐 처리
              </button>
              <button type="button" onClick={() => void handleUpdateVerdict(selectedDetail.logId, true)} disabled={updatingVerdictId === selectedDetail.logId} className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-2 text-sm font-bold text-rose-700 transition hover:bg-rose-100 disabled:opacity-50">
                부정 확정
              </button>
            </div>
          </section>
        </div>
      ) : null}
    </main>
  );
}
