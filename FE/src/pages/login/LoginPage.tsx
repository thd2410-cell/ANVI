import { useState } from 'react';

import { ApiError } from '@shared/api';
import { PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

export type LoginPayload = {
  email: string;
  password: string;
};

export function LoginPage({
  onBackToLanding,
  onLogin,
  onSignUp
}: {
  onBackToLanding: () => void;
  onLogin: (payload: LoginPayload) => Promise<void>;
  onSignUp: () => void;
}) {
  const [loginError, setLoginError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  return (
    <div className="flex min-h-screen items-center justify-center bg-[radial-gradient(circle_at_top,rgba(59,130,246,0.18),transparent_28%),#f4f8fc] px-5">
      <div className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-8 shadow-[0_30px_80px_rgba(15,23,42,0.08)]">
        <div className="flex items-center justify-between gap-3">
          <p className="text-xs font-semibold uppercase tracking-[0.28em] text-sky-700">ANVI Login</p>
          <button type="button" onClick={onBackToLanding} className="text-sm font-semibold text-slate-500 transition hover:text-slate-900">
            처음으로
          </button>
        </div>
        <h1 className="mt-4 text-3xl font-semibold">감독관 로그인</h1>
        <p className="mt-3 text-sm leading-6 text-slate-500">감독관 계정으로 로그인해 시험 관리 화면으로 이동합니다.</p>

        <form
          className="mt-8"
          onSubmit={(event) => {
            event.preventDefault();
            const formData = new FormData(event.currentTarget);

            setLoginError('');
            setIsSubmitting(true);

            onLogin({
              email: String(formData.get('email') ?? '').trim(),
              password: String(formData.get('password') ?? '')
            })
              .catch((error: unknown) => {
                if (error instanceof ApiError) {
                  setLoginError(error.message);
                  return;
                }

                setLoginError('로그인 요청에 실패했습니다. 잠시 후 다시 시도해 주세요.');
              })
              .finally(() => {
                setIsSubmitting(false);
              });
          }}
        >
          <div className="space-y-3">
            <label className="block space-y-1">
              <span className="px-1 text-sm font-semibold text-slate-700">아이디(이메일)</span>
              <input name="email" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="admin@anvi.ai" type="email" autoComplete="username" required />
            </label>

            <label className="block space-y-1">
              <span className="px-1 text-sm font-semibold text-slate-700">비밀번호</span>
              <input name="password" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="비밀번호를 입력하세요" type="password" autoComplete="current-password" required />
            </label>
          </div>

          {loginError ? <p className="mt-3 px-1 text-sm font-medium text-red-600">{loginError}</p> : null}

          <div className="mt-6 flex gap-3">
            <PrimaryButton type="submit">{isSubmitting ? '로그인 중...' : '로그인'}</PrimaryButton>
            <SecondaryButton onClick={onSignUp}>회원가입</SecondaryButton>
          </div>
        </form>
      </div>
    </div>
  );
}
