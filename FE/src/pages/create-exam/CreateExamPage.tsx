import { useEffect, useMemo, useRef, useState, type ChangeEvent, type DragEvent, type UIEvent } from 'react';
import { LuCalendarDays, LuChevronDown, LuChevronRight, LuClock3, LuClipboardList, LuFileText, LuUpload, LuUserPlus, LuUsers, LuX } from 'react-icons/lu';
import * as XLSX from 'xlsx';

import type { CreateExamExamineeFailure, CreateExamResponse, ProctorMeResponse, ReissueExamExamineePinResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';
import { AnimatedNumberText } from '@shared/ui/AnimatedNumberText';
import { AdminTopNav } from '@shared/ui/admin-mock';

type Candidate = {
  id: string;
  examineeId?: number;
  name: string;
  email: string;
};

type DropdownOption = {
  value: string;
  label: string;
};

export type CreateExamInitialCandidate = {
  examineeId?: number;
  name: string;
  email: string;
};

export type CreateExamInitialDetail = {
  description: string | null;
  admissionStartAt: string | null;
  maxExaminees: number;
};

export type CreateExamPayload = {
  title: string;
  description: string | null;
  date: string;
  time: string;
  endTime: string;
  admissionLeadMinutes: 30 | 15 | 0;
  admissionStartAt: string;
  scheduledStart: string;
  scheduledEnd: string;
  durationMinutes: number;
  maxExaminees: number;
  examinees: Array<{
    examineeId?: number;
    name: string;
    email: string;
  }>;
  deletedExamineeIds: number[];
};

export type CreateExamSubmitResult = {
  createdExam?: CreateExamResponse;
};

const weekdayLabels = ['일', '월', '화', '수', '목', '금', '토'];
const hourOptions = Array.from({ length: 24 }, (_, index) => `${index}`.padStart(2, '0'));
const minuteOptions = Array.from({ length: 6 }, (_, index) => `${index * 10}`.padStart(2, '0'));
const admissionOptions: Array<{ value: 30 | 15 | 0; label: string }> = [
  { value: 30, label: '시작 30분 전' },
  { value: 15, label: '시작 15분 전' },
  { value: 0, label: '시작 시간부터' }
];
const CANDIDATE_BATCH_SIZE = 20;
const CANDIDATE_SCROLL_THRESHOLD_PX = 80;

function makeCandidate(name: string, email: string, examineeId?: number): Candidate {
  return {
    id: `${Date.now()}-${Math.random().toString(36).slice(2)}`,
    examineeId,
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

function DropdownSelect({
  value,
  options,
  onChange,
  ariaLabel,
  className = ''
}: {
  value: string;
  options: DropdownOption[];
  onChange: (value: string) => void;
  ariaLabel: string;
  className?: string;
}) {
  const [isOpen, setIsOpen] = useState(false);
  const selectedLabel = options.find((option) => option.value === value)?.label ?? value;

  return (
    <div className={`relative min-w-0 ${className}`}>
      <button
        type="button"
        onClick={() => setIsOpen((current) => !current)}
        onBlur={() => window.setTimeout(() => setIsOpen(false), 120)}
        aria-label={ariaLabel}
        aria-haspopup="menu"
        aria-expanded={isOpen}
        className="flex h-12 w-full items-center justify-between gap-2 rounded-lg border border-slate-200 bg-white px-4 text-left text-base font-semibold text-slate-700 outline-none transition hover:bg-slate-50 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
      >
        <span className="min-w-0 truncate">{selectedLabel}</span>
        <LuChevronDown className={`h-4 w-4 shrink-0 text-slate-400 transition ${isOpen ? 'rotate-180' : ''}`} />
      </button>

      {isOpen ? (
        <div className="absolute left-0 top-[calc(100%+8px)] z-40 max-h-56 w-full overflow-y-auto rounded-xl border border-slate-200 bg-white p-1.5 shadow-[0_18px_40px_rgba(15,23,42,0.12)]">
          {options.map((option) => {
            const isActive = option.value === value;

            return (
              <button
                key={option.value}
                type="button"
                onMouseDown={(event) => event.preventDefault()}
                onClick={() => {
                  onChange(option.value);
                  setIsOpen(false);
                }}
                className={`flex w-full items-center rounded-lg px-3 py-2.5 text-left text-base font-bold transition ${
                  isActive ? 'bg-blue-50 text-blue-600' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                }`}
              >
                {option.label}
              </button>
            );
          })}
        </div>
      ) : null}
    </div>
  );
}

function getInitialAdmissionLeadMinutes(initialExam?: AppExam | null, initialDetail?: CreateExamInitialDetail): 30 | 15 | 0 {
  if (!initialExam || !initialDetail?.admissionStartAt) {
    return 30;
  }

  const scheduledStart = makeExamDateTime(initialExam.date, initialExam.time);
  const admissionStart = new Date(initialDetail.admissionStartAt);
  const diffMinutes = Math.round((scheduledStart.getTime() - admissionStart.getTime()) / 60000);

  if (diffMinutes === 15) {
    return 15;
  }

  if (diffMinutes <= 0) {
    return 0;
  }

  return 30;
}

function normalizeCell(value: unknown) {
  return String(value ?? '').trim();
}

function normalizeEmail(value: string) {
  return value.trim().toLowerCase();
}

function isValidEmail(value: string) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value);
}

function toLocalDateTimeString(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, '0');
  const day = `${date.getDate()}`.padStart(2, '0');
  const hour = `${date.getHours()}`.padStart(2, '0');
  const minute = `${date.getMinutes()}`.padStart(2, '0');
  return `${year}-${month}-${day}T${hour}:${minute}:00`;
}

function formatResultDateTime(value: string) {
  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value));
}

function formatAccessUrlDisplay(accessUrl: string | null | undefined) {
  if (!accessUrl) {
    return '-';
  }

  try {
    return new URL(accessUrl).host;
  } catch {
    return accessUrl.replace(/^https?:\/\//, '').split('/')[0] || accessUrl;
  }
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
      email: normalizeEmail(normalizeCell(row[emailIndex]))
    }))
    .filter(({ name, email }) => name && email && isValidEmail(email))
    .map(({ name, email }) => makeCandidate(name, email));
}

export function CreateExamPage({
  initialExam,
  initialDetail,
  initialCandidates,
  userName,
  userEmail,
  userOrganization,
  onBack,
  onOpenDashboard,
  onOpenExamList,
  onSubmit,
  onReissueCandidatePin,
  onLogout,
  onProfileRefresh
}: {
  initialExam?: AppExam | null;
  initialDetail?: CreateExamInitialDetail | null;
  initialCandidates?: CreateExamInitialCandidate[];
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onBack: () => void;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onSubmit: (payload: CreateExamPayload) => Promise<CreateExamSubmitResult | void> | CreateExamSubmitResult | void;
  onReissueCandidatePin?: (examineeId: number) => Promise<ReissueExamExamineePinResponse>;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
}) {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const candidateListRef = useRef<HTMLDivElement>(null);
  const defaultSchedule = useMemo(() => getDefaultSchedule(), []);
  const [title, setTitle] = useState(initialExam?.title ?? '');
  const [date, setDate] = useState(initialExam?.date ?? defaultSchedule.date);
  const [startTime, setStartTime] = useState(initialExam?.time ?? defaultSchedule.startTime);
  const [endTime, setEndTime] = useState(initialExam?.endTime ?? defaultSchedule.endTime);
  const [description, setDescription] = useState(initialDetail?.description ?? '');
  const [validationError, setValidationError] = useState('');
  const [titleError, setTitleError] = useState('');
  const [isDatePickerOpen, setIsDatePickerOpen] = useState(false);
  const [visibleMonth, setVisibleMonth] = useState(() => {
    const base = makeExamDateTime(initialExam?.date ?? defaultSchedule.date, '00:00');
    return new Date(base.getFullYear(), base.getMonth(), 1);
  });
  const [registerMode, setRegisterMode] = useState<'manual' | 'excel'>('manual');
  const [candidateName, setCandidateName] = useState('');
  const [candidateEmail, setCandidateEmail] = useState('');
  const [candidateSearchQuery, setCandidateSearchQuery] = useState('');
  const [pinReissueLoadingId, setPinReissueLoadingId] = useState<number | null>(null);
  const [visibleCandidateCount, setVisibleCandidateCount] = useState(CANDIDATE_BATCH_SIZE);
  const [isFailureModalOpen, setIsFailureModalOpen] = useState(false);
  const [uploadedFileName, setUploadedFileName] = useState('');
  const [admissionLeadMinutes, setAdmissionLeadMinutes] = useState<30 | 15 | 0>(() => getInitialAdmissionLeadMinutes(initialExam, initialDetail ?? undefined));
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitResult, setSubmitResult] = useState<CreateExamResponse | null>(null);
  const [candidates, setCandidates] = useState<Candidate[]>(
    initialExam
      ? initialCandidates !== undefined
        ? initialCandidates.map((candidate) => makeCandidate(candidate.name, candidate.email, candidate.examineeId))
        : makeInitialCandidates(initialExam.applicants)
      : []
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
  const visibleCandidates = filteredCandidates.slice(0, visibleCandidateCount);
  const hasMoreCandidates = visibleCandidateCount < filteredCandidates.length;
  const submitExamineeFailures = submitResult?.examineeFailures ?? [];
  const hasSubmitExamineeFailures = submitExamineeFailures.length > 0;
  const shouldShowSubmitResult =
    !isEditMode &&
    submitResult !== null &&
    candidates.length === 0;

  useEffect(() => {
    setVisibleCandidateCount(CANDIDATE_BATCH_SIZE);
    candidateListRef.current?.scrollTo({ top: 0 });
  }, [normalizedCandidateSearchQuery]);

  useEffect(() => {
    if (!isFailureModalOpen) {
      return;
    }

    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsFailureModalOpen(false);
      }
    };

    window.addEventListener('keydown', closeOnEscape);

    return () => window.removeEventListener('keydown', closeOnEscape);
  }, [isFailureModalOpen]);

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
    const nextEmail = normalizeEmail(candidateEmail);

    if (!nextName || !nextEmail) {
      return;
    }

    if (!isValidEmail(nextEmail)) {
      return;
    }

    setCandidates((current) => [...current, makeCandidate(nextName, nextEmail)]);
    setCandidateName('');
    setCandidateEmail('');
  };

  const removeCandidate = (id: string) => {
    setCandidates((current) => current.filter((candidate) => candidate.id !== id));
  };

  const handleCandidateListScroll = (event: UIEvent<HTMLDivElement>) => {
    if (!hasMoreCandidates) {
      return;
    }

    const { clientHeight, scrollHeight, scrollTop } = event.currentTarget;
    const distanceToBottom = scrollHeight - scrollTop - clientHeight;

    if (distanceToBottom <= CANDIDATE_SCROLL_THRESHOLD_PX) {
      setVisibleCandidateCount((current) => Math.min(current + CANDIDATE_BATCH_SIZE, filteredCandidates.length));
    }
  };

  const handleReissuePin = async (candidate: Candidate) => {
    if (!candidate.examineeId || !onReissueCandidatePin) {
      return;
    }

    setPinReissueLoadingId(candidate.examineeId);
    try {
      await onReissueCandidatePin(candidate.examineeId);
      window.alert('핀번호가 재발송 되었습니다.');
    } finally {
      setPinReissueLoadingId(null);
    }
  };

  const clearCandidates = () => {
    setCandidates([]);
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
    if (!submitResult?.accessUrl) {
      return;
    }

    void navigator.clipboard?.writeText(submitResult.accessUrl);
  };

  // 화면 입력값을 시험 생성 API payload로 묶어 상위 onSubmit으로 전달한다.
  const submitExam = async () => {
    const examStartDateTime = makeExamDateTime(date, startTime);
    const examEndDateTime = makeExamDateTime(date, endTime);

    setValidationError('');
    setTitleError('');
    setSubmitResult(null);
    setIsFailureModalOpen(false);

    if (!title.trim()) {
      setTitleError('시험 제목을 입력해주세요.');
      setValidationError('시험 제목을 확인해주세요.');
      return;
    }

    if (!isEditMode && examStartDateTime.getTime() < Date.now()) {
      setValidationError('현재 시간보다 이전인 시험은 생성할 수 없습니다.');
      return;
    }

    if (examEndDateTime.getTime() <= examStartDateTime.getTime()) {
      setValidationError('종료 시간은 시작 시간보다 늦어야 합니다.');
      return;
    }

    const admissionStartDateTime = new Date(examStartDateTime);
    admissionStartDateTime.setMinutes(admissionStartDateTime.getMinutes() - admissionLeadMinutes);
    const durationMinutes = Math.max(1, Math.round((examEndDateTime.getTime() - examStartDateTime.getTime()) / 60000));
    const currentExamineeIds = new Set(candidates.map((candidate) => candidate.examineeId).filter((examineeId): examineeId is number => examineeId !== undefined));
    const deletedExamineeIds = (initialCandidates ?? [])
      .map((candidate) => candidate.examineeId)
      .filter((examineeId): examineeId is number => examineeId !== undefined && !currentExamineeIds.has(examineeId));

    setIsSubmitting(true);
    try {
      const result = await onSubmit({
        title: title.trim(),
        description: description.trim() ? description.trim() : isEditMode ? '' : null,
        date,
        time: startTime,
        endTime,
        admissionLeadMinutes,
        admissionStartAt: toLocalDateTimeString(admissionStartDateTime),
        scheduledStart: toLocalDateTimeString(examStartDateTime),
        scheduledEnd: toLocalDateTimeString(examEndDateTime),
        durationMinutes,
        maxExaminees: Math.max(candidates.length, initialDetail?.maxExaminees ?? 1),
        examinees: candidates.map((candidate) => ({
          examineeId: candidate.examineeId,
          name: candidate.name.trim(),
          email: normalizeEmail(candidate.email)
        })),
        deletedExamineeIds
      });

      // 생성 성공 후 예외가 없으면 홈으로 이동하고, 예외가 있으면 결과 박스를 보여준다.
      if (!isEditMode && result?.createdExam) {
        const hasNoCandidates = candidates.length === 0;
        const hasFailures = (result.createdExam.examineeFailures?.length ?? 0) > 0;

        if (hasNoCandidates || hasFailures) {
          if (hasFailures) {
            window.alert('일부 응시자 등록에 실패했습니다.');
          }
          setSubmitResult(result.createdExam);
          setIsFailureModalOpen(hasFailures);
          return;
        }

        onOpenDashboard?.();
        return;
      }
    } catch (error) {
      setValidationError(error instanceof Error ? error.message : isEditMode ? '시험 수정에 실패했습니다.' : '시험 생성에 실패했습니다.');
    } finally {
      setIsSubmitting(false);
    }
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
    <main className="flex h-screen flex-col overflow-hidden bg-[#F5F7FB] text-slate-950">
      <AdminTopNav
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
        headerActions={
          <div className="hidden items-center gap-3 md:flex">
            <button type="button" onClick={onBack} className="rounded-lg border border-slate-200 bg-white px-4 py-2 text-base font-bold text-slate-700 transition hover:bg-slate-50">
              취소
            </button>
            <button type="button" onClick={() => void submitExam()} disabled={isSubmitting} className="rounded-lg bg-blue-600 px-4 py-2 text-base font-bold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60">
              {isSubmitting ? '생성 중...' : isEditMode ? '수정 완료' : '시험 생성'}
            </button>
          </div>
        }
      />

      <div className="mx-auto flex min-h-0 w-full max-w-[1360px] flex-1 flex-col overflow-hidden px-6 py-4">
        <div className="mb-3 flex h-6 shrink-0 items-center gap-2 text-base font-bold leading-none">
          <button type="button" onClick={onOpenDashboard ?? onBack} className="text-slate-500 transition hover:text-blue-600">
            감독관 홈
          </button>
          <LuChevronRight className="h-4 w-4 text-slate-300" />
          <button type="button" className="text-blue-600">
            {isEditMode ? '시험 정보 수정' : '새 시험 생성'}
          </button>
        </div>

        <div className="hidden justify-end max-md:flex">
          <div className="flex gap-3">
            <button type="button" onClick={onBack} className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-base font-bold text-slate-700">
              취소
            </button>
            <button type="button" onClick={() => void submitExam()} disabled={isSubmitting} className="rounded-lg bg-blue-600 px-4 py-2.5 text-base font-bold text-white disabled:cursor-not-allowed disabled:opacity-60">
              {isSubmitting ? '생성 중...' : isEditMode ? '수정 완료' : '시험 생성'}
            </button>
          </div>
        </div>

        {validationError ? (
          <p className="mt-3 rounded-xl border border-rose-100 bg-rose-50 px-5 py-3 text-base font-bold text-rose-600">{validationError}</p>
        ) : null}

        {shouldShowSubmitResult ? (
          <section className="mt-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="space-y-4">
              {candidates.length === 0 ? (
                <div className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-base font-black text-amber-800">
                  응시자가 없는 상태로 시험이 생성되었습니다. 감독관 홈에서 응시자 등록 여부를 다시 확인해주세요.
                </div>
              ) : null}
              <div className="grid gap-2 text-base font-semibold text-slate-700">
                <p><span className="font-black text-slate-900">시험명</span> {submitResult.title}</p>
                <p><span className="font-black text-slate-900">생성 시각</span> {formatResultDateTime(submitResult.createdAt)}</p>
                <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
                  <p className="min-w-0 flex-1 truncate"><span className="font-black text-slate-900">접속 URL</span> {formatAccessUrlDisplay(submitResult.accessUrl)}</p>
                  <button type="button" onClick={copyAccessUrl} className="rounded-lg border border-slate-200 px-3 py-2 text-base font-black text-blue-600">
                    URL 복사
                  </button>
                </div>
              </div>
              <div className="flex justify-end">
                <button
                  type="button"
                  onClick={onOpenDashboard ?? onBack}
                  className="rounded-lg bg-slate-900 px-4 py-2 text-base font-black text-white"
                >
                  감독관 홈으로
                </button>
              </div>
            </div>
          </section>
        ) : null}

        <div className={`${validationError || shouldShowSubmitResult ? 'mt-4' : ''} grid min-h-0 flex-1 grid-rows-[minmax(0,1fr)] gap-6 lg:grid-cols-2 lg:overflow-hidden`}>
          <section className="flex h-full min-h-0 flex-col rounded-2xl border border-[#E5EAF2] bg-white p-5 shadow-[0_10px_28px_rgba(15,23,42,0.04)] lg:overflow-hidden">
            <h2 className="flex items-center gap-2 text-3xl font-extrabold text-slate-950">
              <LuClipboardList className="h-6 w-6 text-blue-600" />
              기본 정보
            </h2>

            <label className="mt-4 block">
              <span className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                <LuFileText className="h-4 w-4 text-slate-400" />
                시험명
              </span>
              <input
                value={title}
                onChange={(event) => {
                  setTitle(event.target.value);
                  setTitleError('');
                }}
                className="mt-2 h-12 w-full rounded-lg border border-slate-200 px-4 text-base font-semibold outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                placeholder="예: SSAFY 알고리즘 역량 테스트"
              />
              {titleError ? <p className="mt-2 text-base font-bold text-rose-600">{titleError}</p> : null}
            </label>

            <div className="mt-4 grid gap-4 md:grid-cols-[minmax(0,1.3fr)_minmax(0,0.7fr)]">
              <label className="block">
                <span className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                  <LuCalendarDays className="h-4 w-4 text-slate-400" />
                  시험 날짜
                </span>
                <div className="relative mt-2">
                  <button
                    type="button"
                    onClick={() => setIsDatePickerOpen((current) => !current)}
                    className="flex h-12 w-full items-center justify-between rounded-lg border border-slate-200 bg-white px-4 text-left text-base font-semibold text-slate-700 outline-none transition hover:bg-slate-50 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  >
                    <span>{formatDateLabel(date)}</span>
                    <span className="text-blue-600">입력</span>
                  </button>

                  {isDatePickerOpen ? (
                    <div className="absolute left-0 top-[3.35rem] z-30 w-[22rem] rounded-2xl border border-slate-200 bg-white p-5 shadow-[0_18px_40px_rgba(15,23,42,0.12)]">
                      <div className="flex items-center justify-between">
                        <button
                          type="button"
                          onClick={() => moveVisibleMonth(-1)}
                          className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-50 text-lg font-bold text-slate-600 hover:bg-blue-50 hover:text-blue-600"
                        >
                          ‹
                        </button>
                        <p className="text-base font-black text-slate-900">
                          {visibleMonth.getFullYear()}년 {visibleMonth.getMonth() + 1}월
                        </p>
                        <button
                          type="button"
                          onClick={() => moveVisibleMonth(1)}
                          className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-50 text-lg font-bold text-slate-600 hover:bg-blue-50 hover:text-blue-600"
                        >
                          ›
                        </button>
                      </div>

                      <label className="mt-4 block">
                        <span className="text-sm font-black text-slate-400">날짜 직접 입력</span>
                        <input
                          type="date"
                          value={date}
                          onChange={(event) => handleDateInputChange(event.target.value)}
                          className="mt-2 h-10 w-full rounded-lg border border-slate-200 px-4 text-base font-semibold text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                        />
                      </label>

                      <div className="mt-5 grid grid-cols-7 gap-1 text-center">
                        {weekdayLabels.map((label) => (
                          <div key={label} className="py-2 text-sm font-black text-slate-400">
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
                              className={`flex h-9 items-center justify-center rounded-lg text-base font-bold transition ${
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

              <label className="block">
                <span className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                  <LuClock3 className="h-4 w-4 text-slate-400" />
                  입장 허용 시간
                </span>
                <DropdownSelect
                  value={String(admissionLeadMinutes)}
                  options={admissionOptions.map((option) => ({ value: String(option.value), label: option.label }))}
                  onChange={(nextValue) => setAdmissionLeadMinutes(Number(nextValue) as 30 | 15 | 0)}
                  ariaLabel="입장 허용 시간 선택"
                  className="mt-2"
                />
              </label>
            </div>

            <div className="mt-4 grid gap-4 md:grid-cols-2">
              <label className="block">
                <span className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                  <LuClock3 className="h-4 w-4 text-slate-400" />
                  시작 시간
                </span>
                <div className="mt-2 grid grid-cols-[1fr_auto_1fr_auto] items-center gap-2">
                  <DropdownSelect
                    value={getTimePart(startTime, 'hour')}
                    options={hourOptions.map((hour) => ({ value: hour, label: hour }))}
                    onChange={(nextValue) => {
                      setStartTime((current) => setTimePart(current, 'hour', nextValue));
                      setValidationError('');
                    }}
                    ariaLabel="시작 시간 선택"
                  />
                  <span className="text-base font-black text-slate-600">시</span>
                  <DropdownSelect
                    value={getTimePart(startTime, 'minute')}
                    options={minuteOptions.map((minute) => ({ value: minute, label: minute }))}
                    onChange={(nextValue) => {
                      setStartTime((current) => setTimePart(current, 'minute', nextValue));
                      setValidationError('');
                    }}
                    ariaLabel="시작 분 선택"
                  />
                  <span className="text-base font-black text-slate-600">분</span>
                </div>
              </label>

              <label className="block">
                <span className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                  <LuClock3 className="h-4 w-4 text-slate-400" />
                  종료 시간
                </span>
                <div className="mt-2 grid grid-cols-[1fr_auto_1fr_auto] items-center gap-2">
                  <DropdownSelect
                    value={getTimePart(endTime, 'hour')}
                    options={hourOptions.map((hour) => ({ value: hour, label: hour }))}
                    onChange={(nextValue) => setEndTime((current) => setTimePart(current, 'hour', nextValue))}
                    ariaLabel="종료 시간 선택"
                  />
                  <span className="text-base font-black text-slate-600">시</span>
                  <DropdownSelect
                    value={getTimePart(endTime, 'minute')}
                    options={minuteOptions.map((minute) => ({ value: minute, label: minute }))}
                    onChange={(nextValue) => setEndTime((current) => setTimePart(current, 'minute', nextValue))}
                    ariaLabel="종료 분 선택"
                  />
                  <span className="text-base font-black text-slate-600">분</span>
                </div>
              </label>
            </div>

            <label className="mt-4 flex min-h-0 flex-1 flex-col">
              <span className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                <LuFileText className="h-4 w-4 text-slate-400" />
                시험 설명 (선택)
              </span>
              <div className="relative mt-2 flex min-h-0 flex-1 flex-col">
                <textarea
                  value={description}
                  onChange={(event) => setDescription(event.target.value.slice(0, 500))}
                  className="min-h-44 flex-1 resize-none rounded-lg border border-slate-200 px-4 py-3 text-base font-semibold outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100 lg:min-h-0"
                  placeholder={`예)\n- 시험 대상: SSAFY 14기 교육생\n- 준비물: 신분증, 개인 노트북\n- 입장 안내: 시험 시작 30분 전부터 입장 가능\n- 유의사항: 시험 중 자리 이탈 및 외부 프로그램 사용 금지`}
                  maxLength={500}
                />
                <span className="absolute bottom-4 right-5 text-sm font-bold text-slate-400"><AnimatedNumberText value={description.length} /> / 500</span>
              </div>
            </label>
          </section>

          <section className="flex h-full min-h-0 flex-col rounded-2xl border border-[#E5EAF2] bg-white p-5 shadow-[0_10px_28px_rgba(15,23,42,0.04)] lg:overflow-hidden">
            <h2 className="flex items-center gap-2 text-3xl font-extrabold text-slate-950">
              <LuUsers className="h-6 w-6 text-blue-600" />
              응시자 등록
            </h2>
            <p className="mt-4 flex items-center gap-1.5 text-base font-bold text-slate-700">
              <LuUserPlus className="h-4 w-4 text-slate-400" />
              등록 방식
            </p>

            <div className="mt-3 grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setRegisterMode('manual')}
                className={`h-12 rounded-lg border text-base font-bold transition ${
                  registerMode === 'manual' ? 'border-blue-600 bg-blue-600 text-white' : 'border-slate-200 bg-white text-slate-500'
                }`}
              >
                직접 입력
              </button>
              <button
                type="button"
                onClick={() => setRegisterMode('excel')}
                className={`h-12 rounded-lg border text-base font-bold transition ${
                  registerMode === 'excel' ? 'border-blue-600 bg-blue-600 text-white' : 'border-slate-200 bg-white text-slate-500'
                }`}
              >
                엑셀 업로드
              </button>
            </div>

            <div className="mt-4 shrink-0">
            {registerMode === 'manual' ? (
              <div>
                <p className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                  <LuUserPlus className="h-4 w-4 text-slate-400" />
                  응시자 추가
                </p>
                <div className="mt-3 grid gap-3 sm:grid-cols-[1fr_1fr_auto]">
                  <input
                    value={candidateName}
                    onChange={(event) => setCandidateName(event.target.value)}
                    className="h-12 rounded-lg border border-slate-200 px-4 text-base font-semibold outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                    placeholder="이름 입력"
                  />
                  <input
                    value={candidateEmail}
                    onChange={(event: ChangeEvent<HTMLInputElement>) => setCandidateEmail(event.target.value)}
                    className="h-12 rounded-lg border border-slate-200 px-4 text-base font-semibold outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                    placeholder="이메일 입력"
                  />
                  <button type="button" onClick={addCandidate} className="h-12 rounded-lg bg-blue-600 px-5 text-base font-bold text-white transition hover:bg-blue-700">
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
                className="flex min-h-[10rem] w-full cursor-pointer flex-col items-center justify-center rounded-xl border border-dashed border-blue-300 bg-blue-50/60 px-5 text-center transition hover:bg-blue-50"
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
                <LuUpload className="mb-3 h-7 w-7 text-blue-600" />
                <p className="text-base font-black text-blue-600">엑셀 파일을 드래그하거나 클릭해서 업로드하세요.</p>
                <p className="mt-2 text-sm font-semibold text-slate-500">{uploadedFileName || 'xlsx, xls, csv 파일 지원'}</p>
              </div>
            )}
            </div>

            <div className="mt-4 flex shrink-0 items-center justify-between">
              <p className="flex items-center gap-1.5 text-base font-bold text-slate-700">
                <LuUsers className="h-4 w-4 text-slate-400" />
                등록된 응시자 (<AnimatedNumberText value={candidates.length} />명)
              </p>
              <button type="button" onClick={clearCandidates} className="text-base font-bold text-blue-600">
                전체 삭제
              </button>
            </div>

            <div className="mt-3 flex shrink-0 flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <input
                value={candidateSearchQuery}
                onChange={(event) => setCandidateSearchQuery(event.target.value)}
                className="h-12 w-full rounded-lg border border-slate-200 bg-white px-4 text-base font-semibold outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100 sm:max-w-xs"
                placeholder="응시자 검색"
              />
              <p className="text-sm font-semibold text-slate-400"><AnimatedNumberText value={filteredCandidates.length} />명 검색됨</p>
            </div>

            <div ref={candidateListRef} onScroll={handleCandidateListScroll} className="mt-4 max-h-[18rem] min-h-0 flex-1 space-y-2.5 overflow-y-auto pr-1 lg:max-h-none">
              {visibleCandidates.length > 0 ? (
                visibleCandidates.map((candidate, index) => (
                  <div key={candidate.id} className="flex items-center gap-3 rounded-lg border border-slate-200 bg-white px-4 py-3">
                    <span className="flex h-9 w-9 items-center justify-center rounded-full bg-blue-50 text-base font-black text-blue-600">
                      <AnimatedNumberText value={index + 1} />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-base font-black">{candidate.name}</p>
                      <p className="truncate text-base font-semibold text-slate-500">{candidate.email}</p>
                    </div>
                    <div className="flex shrink-0 items-center gap-2">
                      {candidate.examineeId && onReissueCandidatePin ? (
                        <button
                          type="button"
                          onClick={() => void handleReissuePin(candidate)}
                          disabled={pinReissueLoadingId === candidate.examineeId}
                          className="text-base font-bold text-amber-600 transition hover:text-amber-500 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {pinReissueLoadingId === candidate.examineeId ? '재발급 중' : 'PIN 재발급'}
                        </button>
                      ) : null}
                      <button type="button" onClick={() => removeCandidate(candidate.id)} className="text-base font-bold text-blue-600">
                        삭제
                      </button>
                    </div>
                  </div>
                ))
              ) : (
                <div className="flex min-h-full items-center justify-center rounded-xl border border-dashed border-slate-200 bg-white px-4 py-8 text-center text-base font-semibold text-slate-500">
                  검색 결과가 없습니다.
                </div>
              )}
              {hasMoreCandidates ? <div className="h-2" aria-hidden="true" /> : null}
            </div>
          </section>
        </div>
      </div>

      {isFailureModalOpen && hasSubmitExamineeFailures ? (
        <div
          className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/45 px-5 py-8"
          role="dialog"
          aria-modal="true"
          aria-labelledby="examinee-failure-modal-title"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) {
              setIsFailureModalOpen(false);
            }
          }}
        >
          <section className="flex max-h-[82vh] w-full max-w-2xl flex-col overflow-hidden rounded-2xl bg-white shadow-[0_24px_70px_rgba(15,23,42,0.22)]">
            <div className="flex shrink-0 items-start justify-between gap-4 border-b border-slate-100 px-6 py-5">
              <div>
                <h2 id="examinee-failure-modal-title" className="text-lg font-black text-slate-950">
                  실패한 응시자
                </h2>
                <p className="mt-1 text-base font-semibold text-slate-500"><AnimatedNumberText value={submitExamineeFailures.length} />명 등록 실패</p>
              </div>
              <button
                type="button"
                onClick={() => setIsFailureModalOpen(false)}
                className="flex h-9 w-9 items-center justify-center rounded-lg text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                aria-label="닫기"
                title="닫기"
              >
                <LuX className="h-5 w-5" />
              </button>
            </div>

            <div className="min-h-0 flex-1 overflow-y-auto px-6 py-5">
              <div className="space-y-3">
                {submitExamineeFailures.map((failure: CreateExamExamineeFailure) => (
                  <div key={`${failure.index}-${failure.email}`} className="rounded-xl border border-slate-200 bg-slate-50 px-4 py-3">
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0">
                        <p className="truncate text-base font-black text-slate-950">{failure.name}</p>
                        <p className="mt-1 truncate text-base font-semibold text-slate-500">{failure.email}</p>
                      </div>
                      <span className="shrink-0 rounded-full bg-amber-100 px-2.5 py-1 text-sm font-black text-amber-700">실패</span>
                    </div>
                    <p className="mt-3 text-base font-semibold leading-6 text-slate-700">{failure.message}</p>
                  </div>
                ))}
              </div>
            </div>

            <div className="flex shrink-0 justify-end border-t border-slate-100 px-6 py-4">
              <button
                type="button"
                onClick={() => setIsFailureModalOpen(false)}
                className="rounded-lg bg-slate-900 px-4 py-2 text-base font-black text-white transition hover:bg-slate-800"
              >
                확인
              </button>
            </div>
          </section>
        </div>
      ) : null}
    </main>
  );
}
