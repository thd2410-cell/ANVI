import type { ReactNode } from 'react';

import type { ProctorMeResponse } from '@shared/api';
import type { AppExam } from '@shared/types/admin-mock';

import { AdminTopNav } from './AdminTopNav';

export function AdminShell({
  title,
  subtitle,
  userName,
  userEmail,
  userOrganization,
  actions,
  children,
  onOpenDashboard,
  onOpenExamList,
  onLogout,
  onProfileRefresh
}: {
  title: string;
  subtitle: string;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  actions?: ReactNode;
  children: ReactNode;
  onOpenDashboard?: () => void;
  onOpenExamList?: () => void;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
}) {
  return (
    <div className="min-h-screen bg-[#f4f8fc] text-slate-900">
      <AdminTopNav
        userName={userName}
        userEmail={userEmail}
        userOrganization={userOrganization}
        onOpenDashboard={onOpenDashboard}
        onOpenExamList={onOpenExamList}
        onLogout={onLogout}
        onProfileRefresh={onProfileRefresh}
      />
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl flex-col gap-4 px-5 py-4 md:flex-row md:items-center md:justify-between md:px-8">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.28em] text-sky-700">ANVI Admin</p>
            <h1 className="mt-1 text-2xl font-semibold">{title}</h1>
            <p className="mt-1 text-sm text-slate-500">{subtitle}</p>
          </div>
          {actions ? <div className="flex flex-wrap items-center gap-3">{actions}</div> : null}
        </div>
      </header>
      <main className="mx-auto max-w-7xl px-5 py-8 md:px-8">{children}</main>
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
      className="rounded-full bg-sky-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-sky-500"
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
      className="rounded-full border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 transition hover:border-slate-400"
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
        : 'bg-blue-50 text-blue-600';

  const label = status === 'in-progress' ? '진행중' : status === 'finished' ? '종료' : '예정';

  return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${tone}`}>{label}</span>;
}
