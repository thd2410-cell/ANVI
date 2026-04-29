import { useState } from 'react';

import { ApiError, resetPassword, sendPasswordResetCode } from '@shared/api';
import { PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

export type LoginPayload = {
  email: string;
  password: string;
};

type AuthMode = 'login' | 'passwordReset';

export function LoginPage({
  onBackToLanding,
  onLogin,
  onSignUp
}: {
  onBackToLanding: () => void;
  onLogin: (payload: LoginPayload) => Promise<void>;
  onSignUp: () => void;
}) {
  const [mode, setMode] = useState<AuthMode>('login');
  const [loginError, setLoginError] = useState('');
  const [resetError, setResetError] = useState('');
  const [resetMessage, setResetMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSendingCode, setIsSendingCode] = useState(false);

  const openPasswordReset = () => {
    setLoginError('');
    setResetError('');
    setResetMessage('');
    setMode('passwordReset');
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[radial-gradient(circle_at_top,rgba(59,130,246,0.18),transparent_28%),#f4f8fc] px-5 py-10">
      <div className="w-full max-w-md">
        <div className="rounded-[2rem] border border-slate-200 bg-white p-8 shadow-[0_30px_80px_rgba(15,23,42,0.08)]">
          <div className="flex items-center justify-between gap-3">
            <p className="text-xs font-semibold uppercase tracking-[0.28em] text-sky-700">ANVI Login</p>
            <button type="button" onClick={onBackToLanding} className="text-sm font-semibold text-slate-500 transition hover:text-slate-900">
              처음으로
            </button>
          </div>

          {mode === 'login' ? (
            <>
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

                <div className="mt-6">
                  <PrimaryButton type="submit">{isSubmitting ? '로그인 중...' : '로그인'}</PrimaryButton>
                </div>
              </form>
            </>
          ) : (
            <>
              <h1 className="mt-4 text-3xl font-semibold">비밀번호 재설정</h1>
              <p className="mt-3 text-sm leading-6 text-slate-500">가입한 이메일로 인증코드를 받은 뒤 새 비밀번호를 설정하세요.</p>

              <form
                className="mt-8 space-y-3"
                onSubmit={(event) => {
                  event.preventDefault();
                  const formData = new FormData(event.currentTarget);
                  const newPassword = String(formData.get('newPassword') ?? '');
                  const newPasswordConfirm = String(formData.get('newPasswordConfirm') ?? '');

                  setResetError('');
                  setResetMessage('');

                  if (newPassword !== newPasswordConfirm) {
                    setResetError('새 비밀번호 확인이 일치하지 않습니다.');
                    return;
                  }

                  setIsSubmitting(true);

                  resetPassword({
                    email: String(formData.get('resetEmail') ?? '').trim(),
                    code: String(formData.get('code') ?? '').trim(),
                    newPassword,
                    newPasswordConfirm
                  })
                    .then(() => {
                      setResetMessage('');
                      setMode('login');
                    })
                    .catch((error: unknown) => {
                      if (error instanceof ApiError) {
                        setResetError(error.message);
                        return;
                      }

                      setResetError('비밀번호 재설정 요청에 실패했습니다. 잠시 후 다시 시도해 주세요.');
                    })
                    .finally(() => {
                      setIsSubmitting(false);
                    });
                }}
              >
                <label className="block space-y-1">
                  <span className="px-1 text-sm font-semibold text-slate-700">아이디(이메일)</span>
                  <input name="resetEmail" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="admin@anvi.ai" type="email" autoComplete="username" required />
                </label>

                <button
                  type="button"
                  className="w-full rounded-full border border-sky-200 bg-sky-50 px-5 py-2.5 text-sm font-semibold text-sky-700 transition hover:bg-sky-100 disabled:cursor-not-allowed disabled:opacity-60"
                  disabled={isSendingCode}
                  onClick={(event) => {
                    const form = event.currentTarget.form;
                    const emailInput = form?.elements.namedItem('resetEmail') as HTMLInputElement | null;
                    const email = emailInput?.value.trim() ?? '';

                    setResetError('');
                    setResetMessage('');

                    if (!email) {
                      setResetError('이메일을 입력해 주세요.');
                      emailInput?.focus();
                      return;
                    }

                    setIsSendingCode(true);

                    sendPasswordResetCode({ email })
                      .then(() => {
                        setResetMessage('인증코드를 발송했습니다. 이메일을 확인해 주세요.');
                      })
                      .catch((error: unknown) => {
                        if (error instanceof ApiError) {
                          setResetError(error.message);
                          return;
                        }

                        setResetError('인증코드 발송에 실패했습니다. 잠시 후 다시 시도해 주세요.');
                      })
                      .finally(() => {
                        setIsSendingCode(false);
                      });
                  }}
                >
                  {isSendingCode ? '발송 중...' : '인증코드 발송'}
                </button>

                <label className="block space-y-1">
                  <span className="px-1 text-sm font-semibold text-slate-700">인증코드</span>
                  <input name="code" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="123456" inputMode="numeric" required />
                </label>

                <label className="block space-y-1">
                  <span className="px-1 text-sm font-semibold text-slate-700">새 비밀번호</span>
                  <input name="newPassword" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="새 비밀번호를 입력하세요" type="password" autoComplete="new-password" required />
                  <span className="block px-1 text-xs font-medium text-slate-500">영문+숫자+특수문자 조합 8~30자</span>
                </label>

                <label className="block space-y-1">
                  <span className="px-1 text-sm font-semibold text-slate-700">새 비밀번호 확인</span>
                  <input name="newPasswordConfirm" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="새 비밀번호를 다시 입력하세요" type="password" autoComplete="new-password" required />
                </label>

                {resetError ? <p className="px-1 text-sm font-medium text-red-600">{resetError}</p> : null}
                {resetMessage ? <p className="px-1 text-sm font-medium text-emerald-600">{resetMessage}</p> : null}

                <div className="flex flex-wrap gap-3 pt-3">
                  <PrimaryButton type="submit">{isSubmitting ? '변경 중...' : '비밀번호 변경'}</PrimaryButton>
                  <SecondaryButton
                    onClick={() => {
                      setResetError('');
                      setResetMessage('');
                      setMode('login');
                    }}
                  >
                    로그인으로
                  </SecondaryButton>
                </div>
              </form>
            </>
          )}
        </div>

        {mode === 'login' ? (
          <div className="mt-4 flex items-center justify-between px-2">
            <button type="button" onClick={onSignUp} className="text-sm font-semibold text-slate-600 transition hover:text-sky-700">
              회원가입
            </button>
            <button type="button" onClick={openPasswordReset} className="text-sm font-semibold text-slate-600 transition hover:text-sky-700">
              비밀번호 찾기
            </button>
          </div>
        ) : null}
      </div>
    </div>
  );
}
