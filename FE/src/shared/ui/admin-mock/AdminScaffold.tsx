import type { ReactNode } from 'react';

import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';

import { AdminTopNav } from './AdminTopNav';

export function AdminShell({
  userName,
  userEmail,
  userOrganization,
  contentClassName = 'mx-auto flex min-h-0 w-full max-w-[1360px] flex-1 flex-col overflow-hidden px-6 py-4',
  children,
  onOpenDashboard,
  onOpenExamList,
  onOpenTodayExams,
  onLogout,
  onProfileRefresh
}: {
  title: string;
  subtitle?: string;
  showHeader?: boolean;
  contentClassName?: string;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  actions?: ReactNode;
  children: ReactNode;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onOpenTodayExams?: () => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
}) {
  return (
    <div className="flex h-screen flex-col overflow-hidden bg-[#f4f8fc] text-slate-900">
      <AdminTopNav
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
        onOpenTodayExams={onOpenTodayExams}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
      />
      <main className={contentClassName}>{children}</main>
    </div>
  );
}

export function PrimaryButton({
  children,
  onClick,
  type = 'button'
}: {
  children: ReactNode;
  onClick?: () => void;
  type?: 'button' | 'submit';
}) {
  return (
    <button
      type={type}
      onClick={onClick}
      className="rounded-full bg-sky-600 px-5 py-2.5 text-base font-bold text-white transition hover:bg-sky-500"
    >
      {children}
    </button>
  );
}

export function SecondaryButton({ children, onClick }: { children: ReactNode; onClick?: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="rounded-full border border-slate-300 bg-white px-5 py-2.5 text-base font-bold text-slate-700 transition hover:border-slate-400"
    >
      {children}
    </button>
  );
}

export function StatusBadge({ status }: { status: AppExam['status'] }) {
  const tone =
    status === 'in-progress'
      ? 'bg-emerald-50 text-emerald-600'
      : status === 'finished'
        ? 'bg-slate-100 text-slate-500'
        : status === 'ready'
          ? 'bg-amber-50 text-amber-700'
          : 'bg-blue-50 text-blue-600';

  const label = status === 'in-progress' ? '진행 중' : status === 'finished' ? '종료' : status === 'ready' ? '준비 중' : '예정';

  return <span className={`rounded-full px-3 py-1 text-base font-bold ${tone}`}>{label}</span>;
}
