import { useMemo, useState } from 'react';
import { BsArrowLeftShort, BsArrowRightShort } from 'react-icons/bs';

import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav, StatusBadge } from '@shared/ui/admin-mock';

type ExamListFilter = 'all' | AppExam['status'];

const examListFilters: Array<{ label: string; value: ExamListFilter }> = [
  { label: '전체', value: 'all' },
  { label: '진행 중', value: 'in-progress' },
  { label: '예정', value: 'scheduled' },
  { label: '종료', value: 'finished' }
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
    return 'bg-teal-500';
  }

  if (status === 'finished') {
    return 'bg-slate-400';
  }

  return 'bg-blue-600';
}

function getActionLabel(status: AppExam['status']) {
  if (status === 'in-progress') {
    return '감독하기';
  }

  if (status === 'finished') {
    return '결과 보기';
  }

  return '설정';
}

function getExamTimeRange(exam: AppExam) {
  return exam.endTime ? `시작 ${exam.time} / 종료 ${exam.endTime}` : `시작 ${exam.time}`;
}

export function DashboardPage({
  exams,
  userName,
  userEmail,
  userOrganization,
  selectedDate,
  onSelectDate,
  onOpenExam,
  onOpenHistoryReport,
  onDeleteExam,
  onGoToCreateExam,
  onOpenDashboard,
  onOpenExamList,
  onLogout,
  onProfileRefresh
}: {
  exams: AppExam[];
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  selectedDate?: string;
  onSelectDate: (date: string) => void;
  onOpenExam: (examId: string) => void;
  onOpenHistoryReport: (examId: string) => void;
  onDeleteExam: (examId: string) => Promise<void>;
  onGoToCreateExam: () => void;
  onOpenDashboard: () => void;
  onOpenExamList: () => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  onOpenManagedExams: () => void;
  onOpenActiveExamManagement: () => void;
}) {
  const today = useMemo(() => getKoreaToday(), []);
  const todayKey = toDateKey(today);
  const activeDate = selectedDate ?? todayKey;
  const [selectedExamIndex, setSelectedExamIndex] = useState(0);
  const [examListFilter, setExamListFilter] = useState<ExamListFilter>('all');
  const [examTitleQuery, setExamTitleQuery] = useState('');
  const [deletingExamId, setDeletingExamId] = useState<string | null>(null);
  const [visibleMonth, setVisibleMonth] = useState(() => {
    const base = parseDateKey(activeDate);
    return new Date(base.getFullYear(), base.getMonth(), 1);
  });

  const examsByDate = useMemo(() => {
    return exams.reduce<Record<string, AppExam[]>>((acc, exam) => {
      acc[exam.date] = [...(acc[exam.date] ?? []), exam];
      return acc;
    }, {});
  }, [exams]);

  const selectedDateLabel = formatKoreanDate(parseDateKey(activeDate));
  const selectedExams = [...(examsByDate[activeDate] ?? [])].sort((a, b) => a.time.localeCompare(b.time));
  const activeSelectedExamIndex = selectedExams.length > 0 ? Math.min(selectedExamIndex, selectedExams.length - 1) : 0;
  const selectedExam = selectedExams[activeSelectedExamIndex];
  const normalizedExamTitleQuery = examTitleQuery.trim().toLowerCase();
  const listExams = [...exams]
    .filter((exam) => examListFilter === 'all' || exam.status === examListFilter)
    .filter((exam) => !normalizedExamTitleQuery || exam.title.toLowerCase().includes(normalizedExamTitleQuery))
    .sort((a, b) => `${a.date} ${a.time}`.localeCompare(`${b.date} ${b.time}`));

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
    setVisibleMonth((current) => new Date(current.getFullYear(), current.getMonth() + offset, 1));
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

  const handleDeleteExam = async (exam: AppExam) => {
    if (exam.status !== 'scheduled' || deletingExamId) {
      return;
    }

    const confirmed = window.confirm(`"${exam.title}" 시험을 삭제하시겠습니까?`);
    if (!confirmed) {
      return;
    }

    setDeletingExamId(exam.id);
    try {
      await onDeleteExam(exam.id);
    } catch (error) {
      window.alert(error instanceof Error ? error.message : '시험 삭제에 실패했습니다.');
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
    <main className="h-screen overflow-hidden bg-[#F6F8FC] text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />

      <div className="mx-auto my-5 grid h-[calc(100vh-8.25rem)] max-w-7xl gap-6 overflow-hidden px-6 lg:grid-cols-[55fr_45fr]">
        <section className="flex min-h-0 flex-col gap-5">
          <section className="rounded-2xl border border-slate-200 bg-white px-5 py-4 shadow-sm">
            <div className="flex items-start justify-between gap-4">
              <div className="min-w-0">
                <p className="text-sm font-semibold text-slate-500">{selectedDateLabel}</p>
                <h2 className="mt-1 truncate text-xl font-bold text-slate-950">{selectedExam ? selectedExam.title : '예정된 시험 없음'}</h2>
                <p className="mt-1 text-sm font-medium text-slate-500">
                  {selectedExam ? `${getExamTimeRange(selectedExam)} / 응시자 ${selectedExam.applicants}명 / 알림 ${selectedExam.alerts}건` : '시험이 있는 날짜를 선택하면 상세 정보가 표시됩니다.'}
                </p>
              </div>

              <div className="flex shrink-0 items-center gap-2">
                {selectedExams.length > 1 ? (
                  <>
                    <span className="text-xs font-semibold text-slate-500">
                      {activeSelectedExamIndex + 1} / {selectedExams.length}
                    </span>
                    <button type="button" onClick={() => moveSelectedExam(-1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50" aria-label="이전 시험">
                      <BsArrowLeftShort className="h-5 w-5" />
                    </button>
                    <button type="button" onClick={() => moveSelectedExam(1)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50" aria-label="다음 시험">
                      <BsArrowRightShort className="h-5 w-5" />
                    </button>
                  </>
                ) : null}
                {selectedExam ? (
                  <button type="button" onClick={() => handleOpenExam(selectedExam)} className="rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-semibold text-white transition hover:bg-blue-700">
                    {getActionLabel(selectedExam.status)}
                  </button>
                ) : null}
              </div>
            </div>
          </section>

          <article className="flex min-h-0 flex-1 flex-col rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <div className="flex items-center justify-between">
              <button type="button" onClick={() => moveMonth(-1)} className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50" aria-label="이전 달">
                <BsArrowLeftShort className="h-6 w-6" />
              </button>
              <h2 className="text-2xl font-bold text-slate-950">
                {year}년 {month + 1}월
              </h2>
              <button type="button" onClick={() => moveMonth(1)} className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-50" aria-label="다음 달">
                <BsArrowRightShort className="h-6 w-6" />
              </button>
            </div>

            <div className="mt-6 grid flex-1 grid-cols-7 content-between gap-y-3 text-center">
              {weekdayLabels.map((label) => (
                <div key={label} className="pb-1 text-sm font-bold text-slate-400">
                  {label}
                </div>
              ))}

              {calendarDays.map((date) => {
                const dateKey = toDateKey(date);
                const dayExams = examsByDate[dateKey] ?? [];
                const isCurrentMonth = date.getMonth() === month;
                const isSelected = dateKey === activeDate;
                const isToday = dateKey === todayKey;

                return (
                  <button
                    key={dateKey}
                    type="button"
                    onClick={() => handleSelectDate(dateKey)}
                    className={`mx-auto flex h-12 w-12 flex-col items-center justify-center rounded-xl text-base font-semibold transition ${
                      isSelected
                        ? 'bg-blue-600 text-white'
                        : isToday
                          ? 'border border-blue-300 bg-blue-50 text-blue-700'
                          : isCurrentMonth
                            ? 'text-slate-800 hover:bg-slate-100'
                            : 'text-slate-300'
                    }`}
                  >
                    <span className="leading-none">{date.getDate()}</span>
                    <span className="mt-1 flex h-1.5 items-center justify-center gap-0.5">
                      {dayExams.slice(0, 3).map((exam) => (
                        <span key={exam.id} className={`h-1.5 w-1.5 rounded-full ${getStatusDotClass(exam.status)}`} />
                      ))}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="mt-6 flex flex-wrap gap-4 border-t border-slate-100 pt-4 text-xs font-semibold text-slate-500">
              <span className="flex items-center gap-2">
                <span className="h-2.5 w-2.5 rounded-full bg-teal-500" />
                진행 중
              </span>
              <span className="flex items-center gap-2">
                <span className="h-2.5 w-2.5 rounded-full bg-blue-600" />
                예정
              </span>
              <span className="flex items-center gap-2">
                <span className="h-2.5 w-2.5 rounded-full bg-slate-400" />
                종료
              </span>
            </div>
          </article>
        </section>

        <aside className="flex min-h-0 flex-col rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex min-w-0 flex-col gap-3">
            <div className="flex min-w-0 items-center justify-between gap-3">
              <h2 className="shrink-0 whitespace-nowrap text-xl font-bold text-slate-950">시험 목록</h2>
              <button type="button" onClick={onGoToCreateExam} className="h-10 shrink-0 whitespace-nowrap rounded-lg bg-blue-600 px-3 text-sm font-semibold text-white transition hover:bg-blue-700">
                + 새 시험 만들기
              </button>
            </div>
            <div className="grid min-w-0 grid-cols-1 gap-2 sm:grid-cols-[minmax(0,1fr)_8rem] sm:items-center">
              <input
                value={examTitleQuery}
                onChange={(event) => setExamTitleQuery(event.target.value)}
                aria-label="시험명 검색"
                className="h-10 min-w-0 rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                placeholder="시험명 검색"
              />
              <select
                value={examListFilter}
                onChange={(event) => setExamListFilter(event.target.value as ExamListFilter)}
                aria-label="시험 상태 필터"
                className="h-10 min-w-0 rounded-lg border border-slate-200 bg-white px-3 text-sm font-medium text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              >
                {examListFilters.map((filter) => (
                  <option key={filter.value} value={filter.value}>
                    {filter.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="mt-4 min-h-0 flex-1 space-y-3 overflow-y-auto pr-1">
            {listExams.length > 0 ? (
              listExams.map((exam) => (
                <article key={exam.id} className="rounded-xl border border-slate-200 bg-white p-4 transition hover:border-slate-300">
                  <div className="flex items-start justify-between gap-4">
                    <div className="min-w-0">
                      <StatusBadge status={exam.status} />
                      <h3 className="mt-2 truncate text-base font-bold text-slate-950">{exam.title}</h3>
                      <p className="mt-1 text-sm font-medium text-slate-500">
                        {exam.date} / {getExamTimeRange(exam)}
                      </p>
                    </div>
                    <div className="flex shrink-0 items-center gap-2">
                      <button type="button" onClick={() => handleOpenExam(exam)} className="rounded-lg bg-slate-100 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-blue-50 hover:text-blue-700">
                        {getActionLabel(exam.status)}
                      </button>
                      {exam.status === 'scheduled' ? (
                        <button
                          type="button"
                          onClick={() => handleDeleteExam(exam)}
                          disabled={deletingExamId === exam.id}
                          className="rounded-lg border border-rose-100 bg-rose-50 px-3 py-2 text-sm font-semibold text-rose-600 transition hover:border-rose-200 hover:bg-rose-100 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          {deletingExamId === exam.id ? '삭제 중' : '삭제'}
                        </button>
                      ) : null}
                    </div>
                  </div>
                  <div className="mt-3 flex items-center justify-between border-t border-slate-100 pt-3 text-sm font-medium text-slate-500">
                    <span>응시자 {exam.applicants}명</span>
                    <span className="text-rose-500">알림 {exam.alerts}건</span>
                  </div>
                </article>
              ))
            ) : (
              <div className="rounded-xl border border-dashed border-slate-200 bg-white px-6 py-10 text-center text-sm font-semibold text-slate-500">
                조건에 맞는 시험이 없습니다.
              </div>
            )}
          </div>
        </aside>
      </div>
    </main>
  );
}
