import { PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

export function LoginPage({
  onBackToLanding,
  onLoginSuccess
}: {
  onBackToLanding: () => void;
  onLoginSuccess: () => void;
}) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-[radial-gradient(circle_at_top,rgba(59,130,246,0.18),transparent_28%),#f4f8fc] px-5">
      <div className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-8 shadow-[0_30px_80px_rgba(15,23,42,0.08)]">
        <p className="text-xs font-semibold uppercase tracking-[0.28em] text-sky-700">ANVI Login</p>
        <h1 className="mt-4 text-3xl font-semibold">관리자 로그인</h1>
        <p className="mt-3 text-sm leading-6 text-slate-500">관리자 계정으로 로그인하면 시험 관리 대시보드로 이동합니다.</p>
        <div className="mt-8 space-y-3">
          <input className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="admin@anvi.ai" />
          <input className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="password" type="password" />
        </div>
        <div className="mt-6 flex gap-3">
          <PrimaryButton onClick={onLoginSuccess}>로그인</PrimaryButton>
          <SecondaryButton onClick={onBackToLanding}>메인으로</SecondaryButton>
        </div>
      </div>
    </div>
  );
}
