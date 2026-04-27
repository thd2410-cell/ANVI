import { useState } from 'react';

import { AdminShell, PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

export type CreateExamPayload = {
  title: string;
  date: string;
  time: string;
  applicants: number;
};

export function CreateExamPage({ onBack, onSubmit }: { onBack: () => void; onSubmit: (payload: CreateExamPayload) => void }) {
  const [title, setTitle] = useState('신규 자격 시험');
  const [date, setDate] = useState('2026-05-02');
  const [time, setTime] = useState('14:00');
  const [applicants, setApplicants] = useState(35);

  return (
    <AdminShell
      title="시험 생성"
      subtitle="새 시험을 생성하고 대시보드 일정에 추가합니다."
      actions={<SecondaryButton onClick={onBack}>대시보드로</SecondaryButton>}
    >
      <form
        className="mx-auto max-w-3xl rounded-[2rem] border border-slate-200 bg-white p-6"
        onSubmit={(event) => {
          event.preventDefault();
          onSubmit({ title, date, time, applicants });
        }}
      >
        <div className="grid gap-4 md:grid-cols-2">
          <input value={title} onChange={(event) => setTitle(event.target.value)} className="h-12 rounded-2xl border border-slate-200 px-4" />
          <input value={date} onChange={(event) => setDate(event.target.value)} className="h-12 rounded-2xl border border-slate-200 px-4" type="date" />
          <input value={time} onChange={(event) => setTime(event.target.value)} className="h-12 rounded-2xl border border-slate-200 px-4" type="time" />
          <input
            value={applicants}
            onChange={(event) => setApplicants(Number(event.target.value))}
            className="h-12 rounded-2xl border border-slate-200 px-4"
            type="number"
          />
        </div>
        <div className="mt-6 flex gap-3">
          <PrimaryButton type="submit">시험 생성</PrimaryButton>
          <SecondaryButton onClick={onBack}>취소</SecondaryButton>
        </div>
      </form>
    </AdminShell>
  );
}
