import { useEffect, useMemo, useState } from 'react';
import { BsArrowLeftShort, BsArrowRightShort } from 'react-icons/bs';
import { LuCalendar, LuChevronDown, LuChevronRight, LuClock3, LuFileText, LuPlay } from 'react-icons/lu';
import { RxPeople } from 'react-icons/rx';

import type { ExamCalendarItemResponse, ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav, StatusBadge } from '@shared/ui/admin-mock';

type ExamListFilter = 'all' | AppExam['status'];

const examListFilters: Array<{ label: string; value: ExamListFilter }> = [
  { label: '전체', value: 'all' },
  { label: '진행 중', value: 'in-progress' },
  { label: '준비 중', value: 'ready' },
  { label: '예정', value: 'scheduled' }
];

const weekdayLabels = ['일', '월', '화', '수', '목', '금', '토'];

function toDateKey(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, '0');
  const day = `${date.getDate()}`.padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function getKoreaToday() {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Seoul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).formatToParts(new Date());
  const values = Object.fromEntries(parts.map((part) => [part.type, part.value]));

  return new Date(Number(values.year), Number(values.month) - 1, Number(values.day));
}

function parseDateKey(dateKey: string) {
  const [year, month, day] = dateKey.split('-').map(Number);
  return new Date(year, month - 1, day);
}

function formatKoreanDate(date: Date) {
  return new Intl.DateTimeFormat('ko-KR', {
    timeZone: 'Asia/Seoul',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'short'
  }).format(date);
}

function getStatusDotClass(status: AppExam['status']) {
  if (status === 'in-progress') {
    return 'bg-emerald-500';
  }

  if (status === 'ready') {
    return 'bg-amber-500';
  }

  if (status === 'finished') {
    return 'bg-slate-400';
  }

  return 'bg-blue-500';
}

function mapCalendarStatus(status: ExamCalendarItemResponse['currentStatus']): AppExam['status'] {
  if (status === 'IN_PROGRESS') {
    return 'in-progress';
  }

  if (status === 'SCHEDULED') {
    return 'scheduled';
  }

  return 'finished';
}

function getActionButtonClass(status: AppExam['status']) {
  if (status === 'in-progress') {
    return 'border-blue-200 bg-white text-blue-600 hover:bg-blue-50 hover:border-blue-300';
  }

  if (status === 'ready') {
    return 'border-amber-200 bg-white text-amber-700 hover:bg-amber-50 hover:border-amber-300';
  }

  if (status === 'finished') {
    return 'border-slate-200 bg-white text-slate-600 hover:border-slate-300 hover:bg-slate-50';
  }

  return 'border-slate-200 bg-white text-slate-600 hover:border-slate-300 hover:bg-slate-50';
}

function getActionLabel(status: AppExam['status']) {
  if (status === 'in-progress') {
    return '감독하기';
  }

  if (status === 'ready') {
    return '감독하기';
  }

  if (status === 'finished') {
    return '결과 보기';
  }

  return '수정';
}

function getExamTimeRange(exam: AppExam) {
  return exam.endTime ? `${exam.time} ~ ${exam.endTime}` : exam.time;
}

export function DashboardPage({
  exams,
  summaryExams,
  calendarItems = [],
  userName,
  userEmail,
  userOrganization,
  selectedDate,
  onSelectDate,
  onVisibleMonthChange,
  onOpenExam,
  onOpenHistoryReport,
  onDeleteExam,
  onGoToCreateExam,
  onOpenDashboard,
  onOpenExamList,
  onLogout,
  onProfileRefresh,
  onOpenActiveExamManagement
}: {
  exams: AppExam[];
  summaryExams?: AppExam[];
  calendarItems?: ExamCalendarItemResponse[];
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  selectedDate?: string;
  onSelectDate: (date: string) => void;
  onVisibleMonthChange?: (yearMonth: string) => void;
  onOpenExam: (examId: string) => void;
  onOpenHistoryReport: (examId: string) => void;
  onDeleteExam: (examId: string) => Promise<void>;
  onGoToCreateExam: () => void;
  onOpenDashboard: () => void;
  onOpenExamList: () => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onOpenActiveExamManagement: () => void;
}) {
  const today = useMemo(() => getKoreaToday(), []);
  const todayKey = toDateKey(today);
  const activeDate = selectedDate ?? todayKey;
  const [selectedExamIndex, setSelectedExamIndex] = useState(0);
  const [examListFilter, setExamListFilter] = useState<ExamListFilter>('all');
  const [isExamFilterOpen, setIsExamFilterOpen] = useState(false);
  const [examTitleQuery, setExamTitleQuery] = useState('');
  const [deletingExamId, setDeletingExamId] = useState<string | null>(null);
  const [deleteTargetExam, setDeleteTargetExam] = useState<AppExam | null>(null);
  const [deleteResultModal, setDeleteResultModal] = useState<{ title: string; message: string; tone: 'success' | 'error' } | null>(null);
  const [visibleMonth, setVisibleMonth] = useState(() => {
    const base = parseDateKey(activeDate);
    return new Date(base.getFullYear(), base.getMonth(), 1);
  });

  useEffect(() => {
    const base = parseDateKey(activeDate);
    setVisibleMonth(new Date(base.getFullYear(), base.getMonth(), 1));
  }, [activeDate]);

  const calendarItemsByDate = useMemo(() => {
    return calendarItems.reduce<Record<string, ExamCalendarItemResponse[]>>((acc, item) => {
      acc[item.date] = [...(acc[item.date] ?? []), item];
      return acc;
    }, {});
  }, [calendarItems]);

  const summaryExamsByDate = useMemo(() => {
    return (summaryExams ?? []).reduce<Record<string, AppExam[]>>((acc, exam) => {
      acc[exam.date] = [...(acc[exam.date] ?? []), exam];
      return acc;
    }, {});
  }, [summaryExams]);

  const selectedDateLabel = formatKoreanDate(parseDateKey(activeDate));
  const selectedDateApiExams = exams.filter((exam) => exam.date === activeDate);
  const selectedDateFallbackExams = summaryExams?.filter((exam) => exam.date === activeDate) ?? [];
  const selectedExams = [...(selectedDateApiExams.length > 0 ? selectedDateApiExams : selectedDateFallbackExams)].sort((a, b) => a.time.localeCompare(b.time));
  const activeSelectedExamIndex = selectedExams.length > 0 ? Math.min(selectedExamIndex, selectedExams.length - 1) : 0;
  const selectedExam = selectedExams[activeSelectedExamIndex];
  const selectedFilterLabel = examListFilters.find((filter) => filter.value === examListFilter)?.label ?? '전체';
  const statExams = summaryExams ?? selectedExams;
  const activeStatExams = statExams.filter((exam) => exam.status !== 'finished');
  const normalizedExamTitleQuery = examTitleQuery.trim().toLowerCase();
  const listExams = [...activeStatExams]
    .filter((exam) => examListFilter === 'all' || exam.status === examListFilter)
    .filter((exam) => !normalizedExamTitleQuery || exam.title.toLowerCase().includes(normalizedExamTitleQuery))
    .sort((a, b) => `${a.date} ${a.time}`.localeCompare(`${b.date} ${b.time}`));

  const todayExamCount = summaryExamsByDate[todayKey]?.length ?? calendarItemsByDate[todayKey]?.length ?? 0;
  const dashboardStats = [
    {
      label: '전체 시험',
      value: `${activeStatExams.length}개`,
      icon: LuFileText,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600'
    },
    {
      label: '진행 중',
      value: `${statExams.filter((exam) => exam.status === 'in-progress').length}개`,
      icon: LuPlay,
      iconBg: 'bg-emerald-50',
      iconColor: 'text-emerald-600'
    },
    {
      label: '준비 중',
      value: `${statExams.filter((exam) => exam.status === 'ready').length}개`,
      icon: LuClock3,
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-600'
    },
    {
      label: '예정',
      value: `${statExams.filter((exam) => exam.status === 'scheduled').length}개`,
      icon: LuClock3,
      iconBg: 'bg-amber-50',
      iconColor: 'text-amber-600'
    }
  ];

  const year = visibleMonth.getFullYear();
  const month = visibleMonth.getMonth();
  const firstDay = new Date(year, month, 1);
  const startDate = new Date(year, month, 1 - firstDay.getDay());
  const calendarDays = Array.from({ length: 42 }, (_, index) => {
    const date = new Date(startDate);
    date.setDate(startDate.getDate() + index);
    return date;
  });

  const moveMonth = (offset: number) => {
    setVisibleMonth((current) => {
      const nextMonth = new Date(current.getFullYear(), current.getMonth() + offset, 1);
      onVisibleMonthChange?.(`${nextMonth.getFullYear()}-${`${nextMonth.getMonth() + 1}`.padStart(2, '0')}`);
      return nextMonth;
    });
  };

  const handleSelectDate = (dateKey: string) => {
    setSelectedExamIndex(0);
    onSelectDate(dateKey);
  };

  const handleOpenExam = (exam: AppExam) => {
    if (exam.status === 'finished') {
      onOpenHistoryReport(exam.id);
      return;
    }

    onOpenExam(exam.id);
  };

  const openDeleteExamModal = (exam: AppExam) => {
    if (exam.status !== 'scheduled' || deletingExamId) {
      return;
    }

    setDeleteTargetExam(exam);
  };

  const handleConfirmDeleteExam = async () => {
    if (!deleteTargetExam || deletingExamId) {
      return;
    }

    setDeletingExamId(deleteTargetExam.id);
    try {
      await onDeleteExam(deleteTargetExam.id);
      setDeleteTargetExam(null);
      setDeleteResultModal({
        title: '시험 삭제 완료',
        message: `"${deleteTargetExam.title}" 시험이 삭제되었습니다.`,
        tone: 'success'
      });
    } catch (error) {
      setDeleteResultModal({
        title: '시험 삭제 실패',
        message: error instanceof Error ? error.message : '시험 삭제에 실패했습니다.',
        tone: 'error'
      });
    } finally {
      setDeletingExamId(null);
    }
  };

  const moveSelectedExam = (offset: number) => {
    setSelectedExamIndex((current) => {
      if (selectedExams.length === 0) {
        return 0;
      }

      return (current + offset + selectedExams.length) % selectedExams.length;
    });
  };

  return (
    <main className="h-screen overflow-hidden bg-[#F5F7FB] text-slate-950">
      <AdminTopNav
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        todayExamCount={todayExamCount}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
        onOpenTodayExams={onOpenActiveExamManagement}
        onCreateExam={onGoToCreateExam}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
      />

      <div className="mx-auto flex h-[calc(100vh-56px)] max-w-[1360px] flex-col overflow-hidden px-6 py-6">
        <section className="grid shrink-0 grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
          {dashboardStats.map((stat) => {
            const Icon = stat.icon;

            return (
              <article key={stat.label} className="rounded-2xl border border-[#E5EAF2] bg-white px-6 py-5 shadow-[0_8px_22px_rgba(15,23,42,0.035)]">
                <div className="flex items-center gap-4">
                  <div className={`flex h-14 w-14 shrink-0 items-center justify-center rounded-full ${stat.iconBg}`}>
                    <Icon className={`h-7 w-7 ${stat.iconColor}`} />
                  </div>
                  <div>
                    <p className="text-sm font-medium text-slate-500">{stat.label}</p>
                    <p className="mt-1 text-3xl font-bold tracking-tight text-slate-950">{stat.value}</p>
                  </div>
                </div>
              </article>
            );
          })}
        </section>

        <div className="mt-6 grid min-h-0 flex-1 gap-6 overflow-hidden lg:grid-cols-[1.08fr_0.92fr]">
          <article className="flex min-h-0 flex-col rounded-2xl border border-[#E5EAF2] bg-white p-4 shadow-[0_10px_28px_rgba(15,23,42,0.04)]">
            <div className="order-2 mt-3 flex items-center justify-between">
              <button type="button" onClick={() => moveMonth(-1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50" aria-label="이전 달">
                <BsArrowLeftShort className="h-5 w-5" />
              </button>
              <h2 className="text-lg font-bold text-slate-950">
                {year}년 {month + 1}월
              </h2>
              <button type="button" onClick={() => moveMonth(1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50" aria-label="다음 달">
                <BsArrowRightShort className="h-5 w-5" />
              </button>
            </div>

            <section className="order-1 shrink-0 rounded-2xl border border-slate-100 bg-slate-50/70 px-4 py-3">
              <div className="flex items-start justify-between gap-4">
                <div className="min-w-0">
                  <p className="text-sm font-bold text-blue-600">{selectedDateLabel}</p>
                  <h3 className="mt-1 truncate text-lg font-extrabold text-slate-950">{selectedExam ? selectedExam.title : '예정된 시험 없음'}</h3>
                  <p className="mt-1 truncate text-sm font-semibold text-slate-500">
                    {selectedExam ? `${getExamTimeRange(selectedExam)} · 응시자 ${selectedExam.applicants}명` : '시험이 있는 날짜를 선택하면 상세 정보가 표시됩니다.'}
                  </p>
                </div>

                <div className="flex shrink-0 items-center gap-2">
                  {selectedExams.length > 1 ? (
                    <>
                      <span className="text-xs font-semibold text-slate-500">
                        {activeSelectedExamIndex + 1} / {selectedExams.length}
                      </span>
                      <button type="button" onClick={() => moveSelectedExam(-1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-white" aria-label="이전 시험">
                        <BsArrowLeftShort className="h-5 w-5" />
                      </button>
                      <button type="button" onClick={() => moveSelectedExam(1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-white" aria-label="다음 시험">
                        <BsArrowRightShort className="h-5 w-5" />
                      </button>
                    </>
                  ) : null}
                  {selectedExam ? (
                    <button type="button" onClick={() => handleOpenExam(selectedExam)} className="rounded-lg bg-blue-600 px-3 py-2 text-sm font-bold text-white transition hover:bg-blue-700">
                      {getActionLabel(selectedExam.status)}
                    </button>
                  ) : null}
                </div>
              </div>
            </section>

            <div className="order-3 mt-2 grid min-h-0 flex-1 grid-cols-7 content-evenly gap-y-0.5 text-center">
              {weekdayLabels.map((label) => (
                <div key={label} className="pb-1 text-sm font-bold text-slate-400">
                  {label}
                </div>
              ))}

              {calendarDays.map((date) => {
                const dateKey = toDateKey(date);
                const dayExamDots =
                  summaryExamsByDate[dateKey]?.map((exam) => ({
                    key: exam.id,
                    status: exam.status
                  })) ??
                  calendarItemsByDate[dateKey]?.map((exam) => ({
                    key: `${exam.date}-${exam.currentStatus}`,
                    status: mapCalendarStatus(exam.currentStatus)
                  })) ??
                  [];
                const isCurrentMonth = date.getMonth() === month;
                const isSelected = dateKey === activeDate;
                const isToday = dateKey === todayKey;

                return (
                  <button
                    key={dateKey}
                    type="button"
                    onClick={() => handleSelectDate(dateKey)}
                    className={`mx-auto flex h-[clamp(1.8rem,4.2vh,2.75rem)] w-[clamp(1.8rem,4.2vh,2.75rem)] flex-col items-center justify-center rounded-lg text-[clamp(0.78rem,1.55vh,0.95rem)] font-semibold transition ${
                      isSelected
                        ? 'bg-blue-600 text-white shadow-[0_8px_18px_rgba(37,99,235,0.18)]'
                        : isToday
                          ? 'border border-blue-200 bg-blue-50 text-blue-700'
                          : isCurrentMonth
                            ? 'text-slate-800 hover:bg-slate-100'
                            : 'text-slate-300'
                    }`}
                  >
                    <span className="leading-none">{date.getDate()}</span>
                    <span className="mt-0.5 flex min-h-1.5 max-w-9 flex-wrap items-center justify-center gap-0.5">
                      {dayExamDots.map((exam) => (
                        <span key={exam.key} className={`h-1.5 w-1.5 rounded-full ${getStatusDotClass(exam.status)}`} />
                      ))}
                    </span>
                  </button>
                );
              })}
            </div>

            <section className="hidden">
              <div className="flex items-start justify-between gap-4">
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-blue-600">{selectedDateLabel}</p>
                  <h3 className="mt-1 truncate text-base font-bold text-slate-950">{selectedExam ? selectedExam.title : '예정된 시험 없음'}</h3>
                  <p className="mt-1 text-sm font-medium text-slate-500">
                    {selectedExam ? `${getExamTimeRange(selectedExam)} · 응시자 ${selectedExam.applicants}명` : '시험이 있는 날짜를 선택하면 상세 정보가 표시됩니다.'}
                  </p>
                </div>

                <div className="flex shrink-0 items-center gap-2">
                  {selectedExams.length > 1 ? (
                    <>
                      <span className="text-xs font-semibold text-slate-500">
                        {activeSelectedExamIndex + 1} / {selectedExams.length}
                      </span>
                      <button type="button" onClick={() => moveSelectedExam(-1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-white" aria-label="이전 시험">
                        <BsArrowLeftShort className="h-5 w-5" />
                      </button>
                      <button type="button" onClick={() => moveSelectedExam(1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-white" aria-label="다음 시험">
                        <BsArrowRightShort className="h-5 w-5" />
                      </button>
                    </>
                  ) : null}
                  {selectedExam ? (
                    <button type="button" onClick={() => handleOpenExam(selectedExam)} className="rounded-lg bg-blue-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-blue-700">
                      {getActionLabel(selectedExam.status)}
                    </button>
                  ) : null}
                </div>
              </div>
            </section>

            <div className="order-4 mt-3 grid shrink-0 grid-cols-3 gap-2 border-t border-slate-100 pt-3 text-xs font-semibold text-slate-500 sm:flex sm:flex-wrap sm:gap-4">
              <span className="flex min-w-0 items-center gap-2 whitespace-nowrap">
                <span className="h-2 w-2 rounded-full bg-emerald-500" />
                진행 중
              </span>
              <span className="flex min-w-0 items-center gap-2 whitespace-nowrap">
                <span className="h-2 w-2 rounded-full bg-blue-500" />
                예정
              </span>
              <span className="flex min-w-0 items-center gap-2 whitespace-nowrap">
                <span className="h-2 w-2 rounded-full bg-slate-400" />
                종료
              </span>
            </div>
          </article>

          <aside className="flex min-h-0 flex-col rounded-2xl border border-[#E5EAF2] bg-white p-5 shadow-[0_10px_28px_rgba(15,23,42,0.04)]">
            <div className="flex min-w-0 flex-col gap-3">
              <div className="flex min-w-0 items-center justify-between gap-3">
                <div>
                  <h2 className="text-xl font-bold text-slate-950">시험 목록</h2>
                  <p className="mt-1 text-xs font-semibold text-slate-500">총 {listExams.length}개 시험</p>
                </div>
              </div>
              <div className="grid min-w-0 grid-cols-1 gap-2 sm:grid-cols-[minmax(0,1fr)_8rem] sm:items-center">
                <input
                  value={examTitleQuery}
                  onChange={(event) => setExamTitleQuery(event.target.value)}
                  aria-label="시험명 검색"
                  className="h-10 min-w-0 rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  placeholder="시험명 검색"
                />
                <div className="relative min-w-0">
                  <button
                    type="button"
                    onClick={() => setIsExamFilterOpen((current) => !current)}
                    onBlur={() => window.setTimeout(() => setIsExamFilterOpen(false), 120)}
                    aria-haspopup="menu"
                    aria-expanded={isExamFilterOpen}
                    className="flex h-10 w-full items-center justify-between rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-700 outline-none transition hover:bg-slate-50 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  >
                    <span>{selectedFilterLabel}</span>
                    <LuChevronDown className={`h-4 w-4 text-slate-400 transition ${isExamFilterOpen ? 'rotate-180' : ''}`} />
                  </button>

                  {isExamFilterOpen ? (
                    <div className="absolute right-0 top-[calc(100%+8px)] z-30 w-full min-w-32 rounded-xl border border-slate-200 bg-white p-1.5 shadow-[0_18px_40px_rgba(15,23,42,0.12)]">
                      {examListFilters.map((filter) => {
                        const isActive = filter.value === examListFilter;

                        return (
                          <button
                            key={filter.value}
                            type="button"
                            onMouseDown={(event) => event.preventDefault()}
                            onClick={() => {
                              setExamListFilter(filter.value);
                              setIsExamFilterOpen(false);
                            }}
                            className={`flex w-full items-center rounded-lg px-3 py-2 text-left text-sm font-semibold transition ${
                              isActive ? 'bg-blue-50 text-blue-600' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                            }`}
                          >
                            {filter.label}
                          </button>
                        );
                      })}
                    </div>
                  ) : null}
                </div>
              </div>
            </div>

            <div className="mt-4 min-h-0 flex-1 scroll-smooth space-y-4 overflow-y-auto pr-1 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
              {listExams.length > 0 ? (
                listExams.map((exam) => (
                  <article key={exam.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm transition hover:border-blue-200 hover:shadow-[0_8px_20px_rgba(15,23,42,0.04)]">
                    <div className="flex items-start justify-between gap-4">
                      <div className="min-w-0">
                        <div className="flex items-center gap-2">
                          <StatusBadge status={exam.status} />
                          <h3 className="truncate text-base font-bold text-slate-950">{exam.title}</h3>
                        </div>
                        <p className="mt-2 flex items-center gap-1.5 text-sm font-medium text-slate-500">
                          <LuCalendar className="h-4 w-4 shrink-0 text-slate-400" />
                          {exam.date} · {getExamTimeRange(exam)}
                        </p>
                      </div>
                      <div className="flex shrink-0 items-center gap-2">
                        <button type="button" onClick={() => handleOpenExam(exam)} className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-2 text-sm font-semibold transition ${getActionButtonClass(exam.status)}`}>
                          {getActionLabel(exam.status)}
                          <LuChevronRight className="h-4 w-4" />
                        </button>
                        {exam.status === 'scheduled' ? (
                          <button
                            type="button"
                            onClick={() => openDeleteExamModal(exam)}
                            disabled={deletingExamId === exam.id}
                            className="inline-flex items-center gap-1.5 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm font-semibold text-red-500 transition hover:border-red-300 hover:bg-red-100 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            {deletingExamId === exam.id ? '삭제 중' : '삭제'}
                            <LuChevronRight className="h-4 w-4" />
                          </button>
                        ) : null}
                      </div>
                    </div>
                    <div className="mt-3 flex items-center gap-1.5 border-t border-slate-100 pt-3 text-sm font-medium text-slate-500">
                      <RxPeople className="h-4 w-4 shrink-0 text-slate-400" />
                      <span>응시자 {exam.applicants}명</span>
                    </div>
                  </article>
                ))
              ) : (
                <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50/70 px-6 py-10 text-center text-sm font-semibold text-slate-500">
                  조건에 맞는 시험이 없습니다.
                </div>
              )}
            </div>
          </aside>
        </div>
      </div>
      {deleteTargetExam ? (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/45 px-4">
          <section role="dialog" aria-modal="true" aria-labelledby="delete-exam-modal-title" className="w-full max-w-md rounded-[1.5rem] border border-slate-200 bg-white p-6 shadow-[0_24px_80px_rgba(15,23,42,0.22)]">
            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-red-50 text-red-600">
              <LuFileText className="h-6 w-6" />
            </div>
            <h2 id="delete-exam-modal-title" className="mt-5 text-xl font-black text-slate-950">
              시험을 삭제하시겠습니까?
            </h2>
            <p className="mt-3 text-sm font-semibold leading-6 text-slate-500">
              삭제한 시험은 다시 복구할 수 없습니다. 아래 시험 정보를 확인한 뒤 삭제를 진행해주세요.
            </p>
            <div className="mt-5 rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3">
              <p className="truncate text-sm font-black text-slate-950">{deleteTargetExam.title}</p>
              <p className="mt-1 text-sm font-semibold text-slate-500">
                {deleteTargetExam.date} · {getExamTimeRange(deleteTargetExam)}
              </p>
            </div>
            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setDeleteTargetExam(null)}
                disabled={deletingExamId === deleteTargetExam.id}
                className="rounded-xl border border-slate-200 bg-white px-5 py-2.5 text-sm font-bold text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void handleConfirmDeleteExam()}
                disabled={deletingExamId === deleteTargetExam.id}
                className="rounded-xl bg-red-600 px-5 py-2.5 text-sm font-bold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {deletingExamId === deleteTargetExam.id ? '삭제 중' : '삭제'}
              </button>
            </div>
          </section>
        </div>
      ) : null}
      {deleteResultModal ? (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/45 px-4">
          <section role="dialog" aria-modal="true" aria-labelledby="delete-result-modal-title" className="w-full max-w-sm rounded-[1.5rem] border border-slate-200 bg-white p-6 text-center shadow-[0_24px_80px_rgba(15,23,42,0.22)]">
            <div className={`mx-auto flex h-12 w-12 items-center justify-center rounded-full ${deleteResultModal.tone === 'success' ? 'bg-emerald-50 text-emerald-600' : 'bg-red-50 text-red-600'}`}>
              <LuFileText className="h-6 w-6" />
            </div>
            <h2 id="delete-result-modal-title" className="mt-5 text-xl font-black text-slate-950">
              {deleteResultModal.title}
            </h2>
            <p className="mt-3 text-sm font-semibold leading-6 text-slate-500">{deleteResultModal.message}</p>
            <button type="button" onClick={() => setDeleteResultModal(null)} className="mt-6 w-full rounded-xl bg-blue-600 px-5 py-3 text-sm font-bold text-white transition hover:bg-blue-700">
              확인
            </button>
          </section>
        </div>
      ) : null}
    </main>
  );
}
