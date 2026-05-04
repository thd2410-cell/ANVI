import { useEffect, useMemo, useRef, useState, type DragEvent } from 'react';
import * as XLSX from 'xlsx';

import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AdminTopNav } from '@shared/ui/admin-mock';

type Candidate = {
  id: string;
  name: string;
  email: string;
};

export type CreateExamPayload = {
  title: string;
  date: string;
  time: string;
  endTime: string;
  applicants: number;
};

const accessUrl = 'https://exam.anvi.io/a3xk92';
const weekdayLabels = ['일', '월', '화', '수', '목', '금', '토'];
const hourOptions = Array.from({ length: 24 }, (_, index) => `${index}`.padStart(2, '0'));
const minuteOptions = Array.from({ length: 6 }, (_, index) => `${index * 10}`.padStart(2, '0'));
const CANDIDATE_PAGE_SIZE = 5;

function makeCandidate(name: string, email: string): Candidate {
  return {
    id: `${Date.now()}-${Math.random().toString(36).slice(2)}`,
    name,
    email
  };
}

function makeInitialCandidates(count: number) {
  return Array.from({ length: count }, (_, index) => makeCandidate(`응시자 ${index + 1}`, `candidate${index + 1}@example.com`));
}

function toDateKey(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, '0');
  const day = `${date.getDate()}`.padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function toTimeKey(date: Date) {
  const hour = `${date.getHours()}`.padStart(2, '0');
  const minute = `${Math.floor(date.getMinutes() / 10) * 10}`.padStart(2, '0');
  return `${hour}:${minute}`;
}

function getDefaultSchedule() {
  const start = new Date();
  start.setMinutes(start.getMinutes() + 10);
  start.setMinutes(Math.floor(start.getMinutes() / 10) * 10, 0, 0);

  const end = new Date(start);
  end.setHours(end.getHours() + 2);

  return {
    date: toDateKey(start),
    startTime: toTimeKey(start),
    endTime: toTimeKey(end)
  };
}

function makeExamDateTime(dateKey: string, timeKey: string) {
  const [year, month, day] = dateKey.split('-').map(Number);
  const [hour, minute] = timeKey.split(':').map(Number);
  return new Date(year, month - 1, day, hour, minute, 0, 0);
}

function makeDateFromKey(dateKey: string) {
  const [year, month, day] = dateKey.split('-').map(Number);
  return new Date(year, month - 1, day);
}

function formatDateLabel(value: string) {
  if (!value) {
    return '날짜 선택';
  }

  const targetDate = makeDateFromKey(value);
  return `${targetDate.getFullYear()}-${`${targetDate.getMonth() + 1}`.padStart(2, '0')}-${`${targetDate.getDate()}`.padStart(2, '0')} (${weekdayLabels[targetDate.getDay()]})`;
}

function getTimePart(value: string, part: 'hour' | 'minute') {
  const [hour = '00', minute = '00'] = value.split(':');
  const normalizedMinute = `${Math.floor(Number(minute) / 10) * 10}`.padStart(2, '0');
  return part === 'hour' ? hour.padStart(2, '0') : normalizedMinute;
}

function setTimePart(value: string, part: 'hour' | 'minute', nextPart: string) {
  const hour = getTimePart(value, 'hour');
  const minute = getTimePart(value, 'minute');
  return part === 'hour' ? `${nextPart}:${minute}` : `${hour}:${nextPart}`;
}

function normalizeCell(value: unknown) {
  return String(value ?? '').trim();
}

function findColumnIndex(headers: string[], aliases: string[]) {
  return headers.findIndex((header) => aliases.some((alias) => header.toLowerCase() === alias.toLowerCase()));
}

function parseCandidateRows(rows: unknown[][]) {
  const filledRows = rows.filter((row) => row.some((cell) => normalizeCell(cell)));
  if (filledRows.length === 0) {
    return [];
  }

  const firstRow = filledRows[0].map(normalizeCell);
  const nameIndexFromHeader = findColumnIndex(firstRow, ['이름', '성명', 'name']);
  const emailIndexFromHeader = findColumnIndex(firstRow, ['이메일', '메일', 'email', 'e-mail']);
  const hasHeader = nameIndexFromHeader >= 0 && emailIndexFromHeader >= 0;
  const nameIndex = hasHeader ? nameIndexFromHeader : 0;
  const emailIndex = hasHeader ? emailIndexFromHeader : 1;
  const dataRows = hasHeader ? filledRows.slice(1) : filledRows;

  return dataRows
    .map((row) => ({
      name: normalizeCell(row[nameIndex]),
      email: normalizeCell(row[emailIndex])
    }))
    .filter(({ name, email }) => name && email)
    .map(({ name, email }) => makeCandidate(name, email));
}

export function CreateExamPage({
  initialExam,
  userName,
  userEmail,
  userOrganization,
  onBack,
  onOpenDashboard,
  onOpenExamList,
  onSubmit,
  onLogout,
  onProfileRefresh
}: {
  initialExam?: AppExam | null;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onBack: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onSubmit: (payload: CreateExamPayload) => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
}) {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const defaultSchedule = useMemo(() => getDefaultSchedule(), []);
  const [title, setTitle] = useState(initialExam?.title ?? '');
  const [date, setDate] = useState(initialExam?.date ?? defaultSchedule.date);
  const [startTime, setStartTime] = useState(initialExam?.time ?? defaultSchedule.startTime);
  const [endTime, setEndTime] = useState(initialExam?.endTime ?? defaultSchedule.endTime);
  const [description, setDescription] = useState('');
  const [validationError, setValidationError] = useState('');
  const [isDatePickerOpen, setIsDatePickerOpen] = useState(false);
  const [visibleMonth, setVisibleMonth] = useState(() => {
    const base = makeExamDateTime(initialExam?.date ?? defaultSchedule.date, '00:00');
    return new Date(base.getFullYear(), base.getMonth(), 1);
  });
  const [registerMode, setRegisterMode] = useState<'manual' | 'excel'>('manual');
  const [candidateName, setCandidateName] = useState('');
  const [candidateEmail, setCandidateEmail] = useState('');
  const [candidateSearchQuery, setCandidateSearchQuery] = useState('');
  const [candidatePage, setCandidatePage] = useState(1);
  const [uploadedFileName, setUploadedFileName] = useState('');
  const [candidates, setCandidates] = useState<Candidate[]>(
    initialExam
      ? makeInitialCandidates(initialExam.applicants)
      : [
          makeCandidate('김철수', 'chulsoo.kim@example.com'),
          makeCandidate('이영희', 'younghee.lee@example.com'),
          makeCandidate('박민수', 'minsoo.park@example.com')
        ]
  );
  const isEditMode = Boolean(initialExam);

  const normalizedCandidateSearchQuery = candidateSearchQuery.trim().toLowerCase();
  const filteredCandidates = useMemo(
    () =>
      candidates.filter(
        (candidate) =>
          !normalizedCandidateSearchQuery ||
          candidate.name.toLowerCase().includes(normalizedCandidateSearchQuery) ||
          candidate.email.toLowerCase().includes(normalizedCandidateSearchQuery)
      ),
    [candidates, normalizedCandidateSearchQuery]
  );
  const candidatePageCount = Math.max(1, Math.ceil(filteredCandidates.length / CANDIDATE_PAGE_SIZE));
  const safeCandidatePage = Math.min(candidatePage, candidatePageCount);
  const visibleCandidates = filteredCandidates.slice((safeCandidatePage - 1) * CANDIDATE_PAGE_SIZE, safeCandidatePage * CANDIDATE_PAGE_SIZE);

  useEffect(() => {
    if (candidatePage !== safeCandidatePage) {
      setCandidatePage(safeCandidatePage);
    }
  }, [candidatePage, safeCandidatePage]);

  const calendarDays = useMemo(() => {
    const firstDay = new Date(visibleMonth.getFullYear(), visibleMonth.getMonth(), 1);
    const startDate = new Date(visibleMonth.getFullYear(), visibleMonth.getMonth(), 1 - firstDay.getDay());

    return Array.from({ length: 42 }, (_, index) => {
      const nextDate = new Date(startDate);
      nextDate.setDate(startDate.getDate() + index);
      return nextDate;
    });
  }, [visibleMonth]);

  const addCandidate = () => {
    const nextName = candidateName.trim();
    const nextEmail = candidateEmail.trim();

    if (!nextName || !nextEmail) {
      return;
    }

    setCandidates((current) => [...current, makeCandidate(nextName, nextEmail)]);
    setCandidateName('');
    setCandidateEmail('');
    setCandidatePage(1);
  };

  const removeCandidate = (id: string) => {
    setCandidates((current) => current.filter((candidate) => candidate.id !== id));
  };

  const clearCandidates = () => {
    setCandidates([]);
    setCandidatePage(1);
  };

  const handleFile = async (file: File) => {
    setUploadedFileName(file.name);
    const arrayBuffer = await file.arrayBuffer();
    const workbook = XLSX.read(arrayBuffer, { type: 'array' });
    const firstSheetName = workbook.SheetNames[0];

    if (!firstSheetName) {
      return;
    }

    const worksheet = workbook.Sheets[firstSheetName];
    const rows = XLSX.utils.sheet_to_json<unknown[]>(worksheet, { header: 1, blankrows: false });
    const parsed = parseCandidateRows(rows);

    if (parsed.length > 0) {
      setCandidates((current) => [...current, ...parsed]);
      setCandidatePage(1);
    }
  };

  const handleDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    const file = event.dataTransfer.files[0];
    if (file) {
      void handleFile(file);
    }
  };

  const copyAccessUrl = () => {
    void navigator.clipboard?.writeText(accessUrl);
  };

  const submitExam = () => {
    const examStartDateTime = makeExamDateTime(date, startTime);

    if (examStartDateTime.getTime() < Date.now()) {
      setValidationError('현재 시간보다 이전인 시험은 생성할 수 없습니다.');
      return;
    }

    setValidationError('');
    onSubmit({
      title: title || '제목 없는 시험',
      date,
      time: startTime,
      endTime,
      applicants: candidates.length
    });
  };

  const moveVisibleMonth = (offset: number) => {
    setVisibleMonth((current) => new Date(current.getFullYear(), current.getMonth() + offset, 1));
  };

  const selectDate = (nextDate: Date) => {
    setDate(toDateKey(nextDate));
    setVisibleMonth(new Date(nextDate.getFullYear(), nextDate.getMonth(), 1));
    setValidationError('');
    setIsDatePickerOpen(false);
  };

  const handleDateInputChange = (nextDateKey: string) => {
    if (!nextDateKey) {
      return;
    }

    const nextDate = makeDateFromKey(nextDateKey);
    setDate(nextDateKey);
    setVisibleMonth(new Date(nextDate.getFullYear(), nextDate.getMonth(), 1));
    setValidationError('');
  };

  return (
    <main className="min-h-screen bg-[#f5f8ff] pb-7 text-slate-950">
      <AdminTopNav userName={userName} userEmail={userEmail} userOrganization={userOrganization} onOpenDashboard={onOpenDashboard} onOpenExamList={onOpenExamList} onLogout={onLogout} onProfileRefresh={onProfileRefresh} />

      <div className="mx-auto mt-6 max-w-7xl px-6">
        <button type="button" onClick={onBack} className="text-sm font-black text-blue-600">
          ← 시험 관리로 돌아가기
        </button>

        <div className="mt-7 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div>
            <h1 className="text-3xl font-black tracking-tight">{isEditMode ? '시험 정보 수정' : '새 시험 생성'}</h1>
            <p className="mt-3 text-sm font-semibold text-slate-500">시험 정보를 입력하고 응시자를 등록합니다.</p>
          </div>
          <div className="flex gap-3">
            <button type="button" onClick={onBack} className="rounded-xl border border-slate-200 bg-white px-8 py-4 text-sm font-black text-slate-700">
              취소
            </button>
            <button type="button" onClick={submitExam} className="rounded-xl bg-blue-600 px-8 py-4 text-sm font-black text-white">
              {isEditMode ? '수정 완료' : '시험 생성'}
            </button>
          </div>
        </div>

        {validationError ? (
          <p className="mt-4 rounded-xl border border-rose-100 bg-rose-50 px-5 py-3 text-sm font-black text-rose-600">{validationError}</p>
        ) : null}

        <div className="mt-8 grid gap-6 md:grid-cols-[1.15fr_0.85fr]">
          <section className="rounded-[1.8rem] border border-slate-200 bg-white p-7 shadow-[0_18px_54px_rgba(15,23,42,0.06)]">
            <h2 className="text-2xl font-black">기본 정보</h2>

            <label className="mt-7 block">
              <span className="text-sm font-black">시험명</span>
              <input
                value={title}
                onChange={(event) => setTitle(event.target.value)}
                className="mt-3 h-14 w-full rounded-xl border border-slate-200 px-5 text-sm font-semibold outline-none transition focus:border-blue-400"
                placeholder="예: SSAFY 알고리즘 테스트"
              />
            </label>

            <div className="mt-7 space-y-5">
              <label className="block max-w-xl">
                <span className="text-sm font-black">시험 날짜</span>
                <div className="relative mt-3">
                  <button
                    type="button"
                    onClick={() => setIsDatePickerOpen((current) => !current)}
                    className="flex h-14 w-full items-center justify-between rounded-xl border border-slate-200 bg-white px-5 text-left text-sm font-semibold text-slate-700 outline-none transition hover:border-blue-200 focus:border-blue-400"
                  >
                    <span>{formatDateLabel(date)}</span>
                    <span className="text-blue-600">달력</span>
                  </button>

                  {isDatePickerOpen ? (
                    <div className="absolute left-0 top-[4.25rem] z-30 w-[22rem] rounded-3xl border border-slate-200 bg-white p-5 shadow-[0_24px_70px_rgba(15,23,42,0.16)]">
                      <div className="flex items-center justify-between">
                        <button
                          type="button"
                          onClick={() => moveVisibleMonth(-1)}
                          className="flex h-9 w-9 items-center justify-center rounded-xl bg-slate-50 text-lg font-black text-slate-600 hover:bg-blue-50 hover:text-blue-600"
                        >
                          ‹
                        </button>
                        <p className="text-base font-black text-slate-900">
                          {visibleMonth.getFullYear()}년 {visibleMonth.getMonth() + 1}월
                        </p>
                        <button
                          type="button"
                          onClick={() => moveVisibleMonth(1)}
                          className="flex h-9 w-9 items-center justify-center rounded-xl bg-slate-50 text-lg font-black text-slate-600 hover:bg-blue-50 hover:text-blue-600"
                        >
                          ›
                        </button>
                      </div>

                      <label className="mt-4 block">
                        <span className="text-xs font-black text-slate-400">날짜 직접 입력</span>
                        <input
                          type="date"
                          value={date}
                          onChange={(event) => handleDateInputChange(event.target.value)}
                          className="mt-2 h-11 w-full rounded-xl border border-slate-200 px-4 text-sm font-bold text-slate-700 outline-none transition focus:border-blue-400"
                        />
                      </label>

                      <div className="mt-5 grid grid-cols-7 gap-1 text-center">
                        {weekdayLabels.map((label) => (
                          <div key={label} className="py-2 text-xs font-black text-slate-400">
                            {label}
                          </div>
                        ))}
                        {calendarDays.map((calendarDate) => {
                          const dateKey = toDateKey(calendarDate);
                          const isSelected = dateKey === date;
                          const isCurrentMonth = calendarDate.getMonth() === visibleMonth.getMonth();

                          return (
                            <button
                              key={dateKey}
                              type="button"
                              onClick={() => selectDate(calendarDate)}
                              className={`flex h-10 items-center justify-center rounded-xl text-sm font-black transition ${
                                isSelected
                                  ? 'bg-blue-600 text-white shadow-[0_10px_22px_rgba(37,99,235,0.24)]'
                                  : isCurrentMonth
                                    ? 'text-slate-700 hover:bg-blue-50 hover:text-blue-600'
                                    : 'text-slate-300 hover:bg-slate-50'
                              }`}
                            >
                              {calendarDate.getDate()}
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  ) : null}
                </div>
              </label>

              <div className="grid gap-4 md:grid-cols-2">
                <label className="block">
                  <span className="text-sm font-black">시작 시간</span>
                  <div className="mt-3 grid grid-cols-[1fr_auto_1fr_auto] items-center gap-2">
                    <select
                      value={getTimePart(startTime, 'hour')}
                      onChange={(event) => {
                        setStartTime((current) => setTimePart(current, 'hour', event.target.value));
                        setValidationError('');
                      }}
                      className="h-14 rounded-xl border border-slate-200 px-3 text-sm font-semibold outline-none transition focus:border-blue-400"
                    >
                      {hourOptions.map((hour) => (
                        <option key={hour} value={hour}>
                          {hour}
                        </option>
                      ))}
                    </select>
                    <span className="text-sm font-black text-slate-600">시</span>
                    <select
                      value={getTimePart(startTime, 'minute')}
                      onChange={(event) => {
                        setStartTime((current) => setTimePart(current, 'minute', event.target.value));
                        setValidationError('');
                      }}
                      className="h-14 rounded-xl border border-slate-200 px-3 text-sm font-semibold outline-none transition focus:border-blue-400"
                    >
                      {minuteOptions.map((minute) => (
                        <option key={minute} value={minute}>
                          {minute}
                        </option>
                      ))}
                    </select>
                    <span className="text-sm font-black text-slate-600">분</span>
                  </div>
                </label>

                <label className="block">
                  <span className="text-sm font-black">종료 시간</span>
                  <div className="mt-3 grid grid-cols-[1fr_auto_1fr_auto] items-center gap-2">
                    <select
                      value={getTimePart(endTime, 'hour')}
                      onChange={(event) => setEndTime((current) => setTimePart(current, 'hour', event.target.value))}
                      className="h-14 rounded-xl border border-slate-200 px-3 text-sm font-semibold outline-none transition focus:border-blue-400"
                    >
                      {hourOptions.map((hour) => (
                        <option key={hour} value={hour}>
                          {hour}
                        </option>
                      ))}
                    </select>
                    <span className="text-sm font-black text-slate-600">시</span>
                    <select
                      value={getTimePart(endTime, 'minute')}
                      onChange={(event) => setEndTime((current) => setTimePart(current, 'minute', event.target.value))}
                      className="h-14 rounded-xl border border-slate-200 px-3 text-sm font-semibold outline-none transition focus:border-blue-400"
                    >
                      {minuteOptions.map((minute) => (
                        <option key={minute} value={minute}>
                          {minute}
                        </option>
                      ))}
                    </select>
                    <span className="text-sm font-black text-slate-600">분</span>
                  </div>
                </label>
              </div>
            </div>

            <label className="mt-7 block">
              <span className="text-sm font-black">시험 설명 (선택)</span>
              <div className="relative mt-3">
                <textarea
                  value={description}
                  onChange={(event) => setDescription(event.target.value.slice(0, 500))}
                  className="h-40 w-full resize-none rounded-xl border border-slate-200 px-5 py-4 text-sm font-semibold outline-none transition focus:border-blue-400"
                  placeholder="시험에 대한 안내사항을 입력해 주세요."
                  maxLength={500}
                />
                <span className="absolute bottom-4 right-5 text-xs font-bold text-slate-400">{description.length} / 500</span>
              </div>
            </label>

            <div className="mt-10 border-t border-slate-100 pt-8">
              <h3 className="text-2xl font-black">접속 설정</h3>

              <label className="mt-6 block">
                <span className="text-sm font-black">접속 URL 자동 생성</span>
                <div className="mt-3 flex overflow-hidden rounded-xl border border-slate-200 bg-slate-50">
                  <input value={accessUrl} readOnly className="h-14 min-w-0 flex-1 bg-transparent px-5 text-sm font-black text-slate-600 outline-none" />
                  <button type="button" onClick={copyAccessUrl} className="w-28 border-l border-slate-200 bg-white text-sm font-black text-blue-600">
                    복사
                  </button>
                </div>
              </label>

              <label className="mt-6 block max-w-xs">
                <span className="text-sm font-black">입장 허용 시간</span>
                <select className="mt-3 h-14 w-full rounded-xl border border-slate-200 bg-white px-5 text-sm font-semibold outline-none transition focus:border-blue-400">
                  <option>시작 30분 전부터</option>
                  <option>시작 15분 전부터</option>
                  <option>시작 시각부터</option>
                </select>
              </label>
            </div>
          </section>

          <section className="rounded-[1.8rem] border border-slate-200 bg-white p-7 shadow-[0_18px_54px_rgba(15,23,42,0.06)]">
            <h2 className="text-2xl font-black">응시자 정보</h2>
            <p className="mt-5 text-sm font-black">등록 방식</p>

            <div className="mt-3 grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setRegisterMode('manual')}
                className={`h-12 rounded-xl border text-sm font-black ${
                  registerMode === 'manual' ? 'border-blue-600 bg-blue-600 text-white' : 'border-slate-200 bg-white text-slate-500'
                }`}
              >
                직접 입력
              </button>
              <button
                type="button"
                onClick={() => setRegisterMode('excel')}
                className={`h-12 rounded-xl border text-sm font-black ${
                  registerMode === 'excel' ? 'border-blue-600 bg-blue-600 text-white' : 'border-slate-200 bg-white text-slate-500'
                }`}
              >
                엑셀 업로드
              </button>
            </div>

            {registerMode === 'manual' ? (
              <div className="mt-7">
                <p className="text-sm font-black">응시자 추가</p>
                <div className="mt-3 grid gap-3 sm:grid-cols-[1fr_1fr_auto]">
                  <input
                    value={candidateName}
                    onChange={(event) => setCandidateName(event.target.value)}
                    className="h-14 rounded-xl border border-slate-200 px-5 text-base font-semibold outline-none"
                    placeholder="이름 입력"
                  />
                  <input
                    value={candidateEmail}
                    onChange={(event) => setCandidateEmail(event.target.value)}
                    className="h-14 rounded-xl border border-slate-200 px-5 text-base font-semibold outline-none"
                    placeholder="이메일 입력"
                  />
                  <button type="button" onClick={addCandidate} className="rounded-xl bg-blue-600 px-5 py-3 text-sm font-black text-white">
                    추가
                  </button>
                </div>
              </div>
            ) : (
              <div
                role="button"
                tabIndex={0}
                onClick={() => fileInputRef.current?.click()}
                onDragOver={(event) => event.preventDefault()}
                onDrop={handleDrop}
                className="mt-7 flex min-h-32 cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-blue-400 bg-blue-50/50 px-5 text-center"
              >
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".xlsx,.xls,.csv"
                  className="hidden"
                  onChange={(event) => {
                    const file = event.target.files?.[0];
                    if (file) {
                      void handleFile(file);
                    }
                  }}
                />
                <p className="text-sm font-black text-blue-600">엑셀 파일을 드래그하거나 클릭해서 업로드하세요.</p>
                <p className="mt-2 text-xs font-semibold text-slate-500">{uploadedFileName || 'xlsx, xls, csv 파일 지원'}</p>
              </div>
            )}

            <div className="mt-6 flex items-center justify-between">
              <p className="text-sm font-black">등록된 응시자 ({candidates.length}명)</p>
              <button type="button" onClick={clearCandidates} className="text-sm font-black text-blue-600">
                전체 삭제
              </button>
            </div>

            <div className="mt-3 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <input
                value={candidateSearchQuery}
                onChange={(event) => {
                  setCandidateSearchQuery(event.target.value);
                  setCandidatePage(1);
                }}
                className="h-12 w-full rounded-xl border border-slate-200 bg-white px-4 text-sm font-semibold outline-none transition focus:border-blue-400 sm:max-w-xs"
                placeholder="응시자 검색"
              />
              <p className="text-xs font-semibold text-slate-400">{filteredCandidates.length}명 검색됨</p>
            </div>

            <div className="mt-4 max-h-[38rem] space-y-2 overflow-y-auto pr-1">
              {visibleCandidates.length > 0 ? (
                visibleCandidates.map((candidate, index) => (
                  <div key={candidate.id} className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3">
                    <span className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-sm font-black text-blue-600">
                      {(safeCandidatePage - 1) * CANDIDATE_PAGE_SIZE + index + 1}
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-black">{candidate.name}</p>
                      <p className="truncate text-xs font-semibold text-slate-500">{candidate.email}</p>
                    </div>
                    <button type="button" onClick={() => removeCandidate(candidate.id)} className="text-sm font-black text-blue-600">
                      삭제
                    </button>
                  </div>
                ))
              ) : (
                <div className="rounded-xl border border-dashed border-slate-200 bg-white px-4 py-8 text-center text-sm font-semibold text-slate-500">
                  검색 결과가 없습니다.
                </div>
              )}
            </div>

            <div className="mt-5 flex items-center justify-center gap-3">
              <button
                type="button"
                onClick={() => setCandidatePage((current) => Math.max(1, current - 1))}
                disabled={safeCandidatePage === 1}
                className="rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-black text-slate-600 disabled:cursor-not-allowed disabled:opacity-40"
              >
                이전
              </button>
              <span className="text-sm font-black text-slate-500">
                {safeCandidatePage} / {candidatePageCount}
              </span>
              <button
                type="button"
                onClick={() => setCandidatePage((current) => Math.min(candidatePageCount, current + 1))}
                disabled={safeCandidatePage === candidatePageCount}
                className="rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-black text-slate-600 disabled:cursor-not-allowed disabled:opacity-40"
              >
                다음
              </button>
            </div>
          </section>
        </div>
      </div>
    </main>
  );
}
