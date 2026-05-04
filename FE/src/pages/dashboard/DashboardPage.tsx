import { useMemo, useState } from 'react';

import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav, StatusBadge } from '@shared/ui/admin-mock';

type ExamListFilter = 'all' | AppExam['status'];

const examListFilters: Array<{ label: string; value: ExamListFilter }> = [
  { label: '전체', value: 'all' },
  { label: '진행중', value: 'in-progress' },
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
    return '관리';
  }

  if (status === 'finished') {
    return '리포트';
  }

  return '수정';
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

  const moveSelectedExam = (offset: number) => {
    setSelectedExamIndex((current) => {
      if (selectedExams.length === 0) {
        return 0;
      }

      return (current + offset + selectedExams.length) % selectedExams.length;
    });
  };

  return (
    <main className="h-screen overflow-hidden bg-[#f5f8ff] text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />

      <div className="mx-auto mt-4 grid h-[calc(100vh-6.5rem)] max-w-7xl gap-5 overflow-hidden px-6 lg:grid-cols-[1.08fr_0.8fr]">
        <section className="min-h-0">
          <section>
            <div className="flex items-center justify-between gap-4">
              <h2 className="text-xl font-black">{selectedDateLabel} 시험</h2>
              {selectedExams.length > 1 ? (
                <div className="flex items-center gap-3">
                  <span className="text-sm font-bold text-slate-500">
                    {activeSelectedExamIndex + 1} / {selectedExams.length}
                  </span>
                  <button
                    type="button"
                    onClick={() => moveSelectedExam(-1)}
                    className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-lg font-black text-slate-700 shadow-sm transition hover:bg-blue-50"
                    aria-label="이전 시험"
                  >
                    ‹
                  </button>
                  <button
                    type="button"
                    onClick={() => moveSelectedExam(1)}
                    className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-lg font-black text-slate-700 shadow-sm transition hover:bg-blue-50"
                    aria-label="다음 시험"
                  >
                    ›
                  </button>
                </div>
              ) : null}
            </div>

            <div className="mt-3 h-[9rem]">
              {selectedExam ? (
                <button
                  key={selectedExam.id}
                  type="button"
                  onClick={() => handleOpenExam(selectedExam)}
                  className={`flex h-full w-full items-center gap-5 rounded-2xl border border-slate-100 bg-white px-5 py-3 text-left shadow-[0_16px_44px_rgba(15,23,42,0.06)] transition hover:-translate-y-0.5 hover:shadow-[0_20px_50px_rgba(37,99,235,0.12)] ${
                    selectedExam.status === 'in-progress' ? 'border-l-4 border-l-teal-500' : ''
                  }`}
                >
                  <div className="min-w-16 text-base font-black">
                    <p>{selectedExam.time}</p>
                    <p className="mt-1 text-xs font-bold text-slate-500">~ 진행</p>
                  </div>
                  <div className="min-w-0 flex-1">
                    <StatusBadge status={selectedExam.status} />
                    <p className="mt-2 text-base font-black">{selectedExam.title}</p>
                    <p className="mt-1 text-sm font-semibold text-slate-500">응시자 {selectedExam.applicants}명</p>
                  </div>
                  <div className="text-xs font-black text-rose-500">감지 {selectedExam.alerts}건</div>
                  <span className="rounded-xl bg-blue-50 px-4 py-2 text-sm font-black text-blue-600">{getActionLabel(selectedExam.status)}</span>
                </button>
              ) : (
                <div className="h-full rounded-2xl border border-slate-100 bg-white px-5 py-4 text-left shadow-[0_16px_44px_rgba(15,23,42,0.06)]">
                  <div className="flex h-full items-center gap-5">
                    <div className="min-w-16 text-base font-black text-slate-300">
                      <p>--:--</p>
                      <p className="mt-1 text-xs font-bold text-slate-300">~ 일정 없음</p>
                    </div>
                    <div className="min-w-0 flex-1">
                      <span className="inline-flex rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-500">일정 없음</span>
                      <p className="mt-2 text-base font-black text-slate-500">선택한 날짜에 예정된 시험이 없습니다.</p>
                      <p className="mt-1 text-sm font-semibold text-slate-400">시험이 있는 날짜를 선택하면 상세 정보를 확인할 수 있습니다.</p>
                    </div>
                    <span className="rounded-xl bg-slate-100 px-4 py-2 text-sm font-black text-slate-400">일정 없음</span>
                  </div>
                </div>
              )}
            </div>
          </section>

          <article className="mt-4 rounded-[1.25rem] bg-white p-4 shadow-[0_20px_60px_rgba(37,99,235,0.08)]">
            <div className="flex justify-center">
              <div className="inline-flex items-center gap-3">
                <button
                  type="button"
                  onClick={() => moveMonth(-1)}
                  className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-lg font-black text-slate-700 transition hover:bg-blue-50"
                  aria-label="이전 달"
                >
                  ‹
                </button>
                <h2 className="text-center text-lg font-black leading-none">
                  {year}년 {month + 1}월
                </h2>
                <button
                  type="button"
                  onClick={() => moveMonth(1)}
                  className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-lg font-black text-slate-700 transition hover:bg-blue-50"
                  aria-label="다음 달"
                >
                  ›
                </button>
              </div>
            </div>

            <div className="mt-3 grid grid-cols-7 gap-y-1 text-center">
              {weekdayLabels.map((label) => (
                <div key={label} className="pb-1 text-sm font-extrabold text-slate-500">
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
                    className={`mx-auto flex h-9 w-9 flex-col items-center justify-center rounded-xl text-xs font-bold transition ${
                      isSelected
                        ? 'bg-blue-600 text-white shadow-[0_14px_28px_rgba(37,99,235,0.28)]'
                        : isToday
                          ? 'border-2 border-blue-500 bg-blue-50 text-blue-700'
                          : isCurrentMonth
                            ? 'text-slate-900 hover:bg-blue-50'
                            : 'text-slate-300'
                    }`}
                  >
                    <span>{date.getDate()}</span>
                    <span className="mt-0.5 flex h-1.5 items-center gap-0.5">
                      {dayExams.slice(0, 3).map((exam) => (
                        <span key={exam.id} className={`h-1.5 w-1.5 rounded-full ${getStatusDotClass(exam.status)}`} />
                      ))}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="mt-3 flex flex-wrap gap-4 text-xs font-semibold text-slate-500">
              <span className="flex items-center gap-2">
                <span className="h-3 w-3 rounded-full bg-teal-500" />
                진행중
              </span>
              <span className="flex items-center gap-2">
                <span className="h-3 w-3 rounded-full bg-blue-600" />
                예정
              </span>
              <span className="flex items-center gap-2">
                <span className="h-3 w-3 rounded-full bg-slate-400" />
                종료
              </span>
            </div>
          </article>
        </section>

        <aside className="flex min-h-0 flex-col">
          <div className="h-[3rem]" aria-hidden="true" />
          <button
            type="button"
            onClick={onGoToCreateExam}
            className="flex h-[9rem] w-full shrink-0 flex-col items-center justify-center rounded-[1.25rem] border-2 border-dashed border-blue-400 bg-blue-50/70 text-center transition hover:bg-blue-100"
          >
            <span className="flex h-12 w-12 items-center justify-center rounded-full bg-blue-500 text-3xl font-light text-white shadow-[0_12px_28px_rgba(59,130,246,0.32)]">
              +
            </span>
            <span className="mt-4 text-xl font-black text-blue-600">새 시험 생성</span>
            <span className="mt-1 text-sm font-semibold text-slate-500">시험을 생성하고 응시자를 등록합니다.</span>
          </button>

          <section className="mt-4 flex min-h-0 flex-1 flex-col">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
              <h2 className="text-xl font-black">시험목록</h2>
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
                <label className="flex items-center gap-3 text-sm font-black text-slate-500">
                  <span className="sr-only">시험명 검색</span>
                  <input
                    value={examTitleQuery}
                    onChange={(event) => setExamTitleQuery(event.target.value)}
                    aria-label="시험명 검색"
                    className="h-11 w-full rounded-xl border border-slate-200 bg-white px-4 text-sm font-black text-slate-700 outline-none transition placeholder:text-slate-400 hover:border-blue-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-100 sm:w-64"
                    placeholder="시험명 검색"
                  />
                </label>
                <label className="flex items-center gap-3 text-sm font-black text-slate-500">
                  <span className="sr-only">시험 상태 필터</span>
                  <select
                    value={examListFilter}
                    onChange={(event) => setExamListFilter(event.target.value as ExamListFilter)}
                    aria-label="시험 상태 필터"
                    className="h-11 rounded-xl border border-slate-200 bg-white px-4 text-sm font-black text-slate-700 outline-none transition hover:border-blue-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
                  >
                    {examListFilters.map((filter) => (
                      <option key={filter.value} value={filter.value}>
                        {filter.label}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
            </div>

            <div className="mt-3 min-h-0 flex-1 space-y-3 overflow-y-auto pr-1">
              {listExams.length > 0 ? (
                listExams.map((exam) => (
                  <article key={exam.id} className="rounded-2xl bg-white p-4 shadow-[0_16px_44px_rgba(15,23,42,0.06)]">
                    <StatusBadge status={exam.status} />
                    <div className="mt-2 flex items-end justify-between gap-3">
                      <div>
                        <h3 className="text-base font-black">{exam.title}</h3>
                        <p className="mt-1 text-sm font-bold text-slate-500">
                          {exam.date} / {exam.time} / 응시자 {exam.applicants}명
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => handleOpenExam(exam)}
                        className="rounded-xl bg-blue-50 px-3 py-2 text-sm font-black text-blue-600"
                      >
                        {getActionLabel(exam.status)}
                      </button>
                    </div>
                  </article>
                ))
              ) : (
                <div className="rounded-2xl border border-dashed border-slate-200 bg-white px-6 py-8 text-center text-sm font-bold text-slate-500">
                  선택한 상태의 시험이 없습니다.
                </div>
              )}
            </div>
          </section>
        </aside>
      </div>
    </main>
  );
}
