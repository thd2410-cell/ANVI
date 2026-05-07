import { useEffect, useState } from 'react';
import { BsArrowLeftCircle } from 'react-icons/bs';

import { ApiError, resetPassword, sendPasswordResetCode } from '@shared/api';

export type LoginPayload = {
  email: string;
  password: string;
};

type AuthMode = 'login' | 'passwordReset';

const SAVED_LOGIN_ID_KEY = 'anvi:saved-login-id';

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
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [rememberLoginId, setRememberLoginId] = useState(false);

  useEffect(() => {
    const savedLoginId = localStorage.getItem(SAVED_LOGIN_ID_KEY);

    if (savedLoginId) {
      setLoginEmail(savedLoginId);
      setRememberLoginId(true);
    }
  }, []);

  const openPasswordReset = () => {
    setLoginError('');
    setResetError('');
    setResetMessage('');
    setMode('passwordReset');
  };

  const backToLogin = () => {
    setResetError('');
    setResetMessage('');
    setMode('login');
  };

  return (
    <div className="min-h-screen bg-white text-slate-900 lg:h-screen lg:overflow-hidden">
      <div className="grid min-h-screen w-full grid-cols-1 lg:h-screen lg:grid-cols-[minmax(0,1fr)_auto]">
        <section className="flex min-h-screen flex-col bg-white px-6 py-6 sm:px-10 lg:h-screen lg:px-12">
          <div className="flex shrink-0 flex-col items-start gap-6">
            <button type="button" onClick={onBackToLanding}>
              <img src="/images/anvi_logoname.png" alt="ANVI" className="h-10 w-auto object-contain" />
            </button>
            <button
              type="button"
              onClick={mode === 'passwordReset' ? backToLogin : onBackToLanding}
              aria-label="뒤로가기"
              className="inline-flex items-center gap-2 text-sm font-semibold text-slate-500 transition hover:text-sky-700"
            >
              <BsArrowLeftCircle className="h-5 w-5" />
              <span>뒤로가기</span>
            </button>
          </div>

          <div className="flex min-h-0 flex-1 items-center justify-center overflow-y-auto py-6 sm:py-8">
            <div className="w-full max-w-xl">
              <div className="contents">
                {mode === 'login' ? (
                  <>
                    <div className="mb-11">
                      <h1 className="text-4xl font-bold tracking-[-0.01em] text-slate-950">감독관 로그인</h1>
                    </div>

                    <form
                      autoComplete="off"
                      onSubmit={(event) => {
                        event.preventDefault();

                        setLoginError('');
                        setIsSubmitting(true);

                        onLogin({
                          email: loginEmail.trim(),
                          password: loginPassword
                        })
                          .then(() => {
                            if (rememberLoginId) {
                              localStorage.setItem(SAVED_LOGIN_ID_KEY, loginEmail.trim());
                              return;
                            }

                            localStorage.removeItem(SAVED_LOGIN_ID_KEY);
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
                      <div className="space-y-6">
                        <label className="block">
                          <span className="block text-base font-semibold text-slate-700">아이디(이메일)</span>
                          <input
                            name="anviLoginId"
                            className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50 [&:-webkit-autofill]:shadow-[inset_0_0_0_1000px_white] [&:-webkit-autofill]:[-webkit-text-fill-color:#0f172a]"
                            placeholder="아이디(이메일)을 입력하세요"
                            type="text"
                            autoComplete="new-password"
                            value={loginEmail}
                            onChange={(event) => setLoginEmail(event.target.value)}
                            required
                          />
                        </label>

                        <label className="block">
                          <span className="block text-base font-semibold text-slate-700">비밀번호</span>
                          <input
                            name="anviLoginSecret"
                            className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50 [&:-webkit-autofill]:shadow-[inset_0_0_0_1000px_white] [&:-webkit-autofill]:[-webkit-text-fill-color:#0f172a]"
                            placeholder="비밀번호를 입력하세요"
                            type="password"
                            autoComplete="new-password"
                            value={loginPassword}
                            onChange={(event) => setLoginPassword(event.target.value)}
                            required
                          />
                        </label>
                      </div>

                      <div className="mt-6 flex items-center justify-between gap-4">
                        <label className="flex items-center gap-2 text-base font-medium text-slate-500">
                          <input
                            type="checkbox"
                            className="h-4 w-4 rounded border-slate-300 text-sky-600"
                            checked={rememberLoginId}
                            onChange={(event) => {
                              setRememberLoginId(event.target.checked);

                              if (!event.target.checked) {
                                localStorage.removeItem(SAVED_LOGIN_ID_KEY);
                              }
                            }}
                          />
                          아이디 저장
                        </label>
                        <button type="button" onClick={openPasswordReset} className="text-base font-semibold text-sky-700 transition hover:text-sky-500">
                          비밀번호 재설정
                        </button>
                      </div>

                      {loginError ? <p className="mt-3 text-sm font-medium text-red-600">{loginError}</p> : null}

                      <button
                        type="submit"
                        className="mt-8 w-full rounded-lg bg-[#006FE6] py-4 text-base font-bold text-white shadow-[0_10px_24px_rgba(0,111,230,0.24)] transition hover:bg-[#005BC4] disabled:cursor-not-allowed disabled:opacity-70"
                        disabled={isSubmitting}
                      >
                        {isSubmitting ? '로그인 중...' : '로그인'}
                      </button>
                    </form>

                    <div className="mt-10 flex items-center justify-between text-base">
                      <span className="text-slate-500">계정이 없으신가요?</span>
                      <button type="button" onClick={onSignUp} className="font-semibold text-sky-700 transition hover:text-sky-500">
                        회원가입
                      </button>
                    </div>
                  </>
                ) : (
                  <>
                    <div className="mb-11">
                      <h1 className="text-4xl font-bold tracking-[-0.01em] text-slate-950">비밀번호 재설정</h1>
                    </div>

                    <form
                      className="space-y-4 sm:space-y-5"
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
                      <label className="block">
                        <span className="block text-base font-semibold text-slate-700">아이디(이메일)</span>
                        <input
                          name="resetEmail"
                          className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                          placeholder="admin@anvi.ai"
                          type="email"
                          autoComplete="username"
                          required
                        />
                      </label>

                      <button
                        type="button"
                        className="h-14 w-full rounded-lg border border-sky-200 bg-sky-50 px-5 text-base font-semibold text-sky-700 transition hover:bg-sky-100 disabled:cursor-not-allowed disabled:opacity-60"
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

                      <label className="block">
                        <span className="block text-base font-semibold text-slate-700">인증코드</span>
                        <input
                          name="code"
                          className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                          placeholder="123456"
                          inputMode="numeric"
                          required
                        />
                      </label>

                      <label className="block">
                        <span className="block text-base font-semibold text-slate-700">새 비밀번호</span>
                        <input
                          name="newPassword"
                          className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                          placeholder="새 비밀번호를 입력하세요"
                          type="password"
                          autoComplete="new-password"
                          required
                        />
                        <span className="mt-1 block text-xs font-medium text-slate-500">영문+숫자+특수문자 조합 8~30자</span>
                      </label>

                      <label className="block">
                        <span className="block text-base font-semibold text-slate-700">새 비밀번호 확인</span>
                        <input
                          name="newPasswordConfirm"
                          className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                          placeholder="새 비밀번호를 다시 입력하세요"
                          type="password"
                          autoComplete="new-password"
                          required
                        />
                      </label>

                      {resetError ? <p className="text-sm font-medium text-red-600">{resetError}</p> : null}
                      {resetMessage ? <p className="text-sm font-medium text-emerald-600">{resetMessage}</p> : null}

                      <button
                        type="submit"
                        className="mt-8 w-full rounded-lg bg-[#006FE6] py-4 text-base font-bold text-white shadow-[0_10px_24px_rgba(0,111,230,0.24)] transition hover:bg-[#005BC4] disabled:cursor-not-allowed disabled:opacity-70"
                        disabled={isSubmitting}
                      >
                        {isSubmitting ? '변경 중...' : '비밀번호 변경'}
                      </button>
                    </form>
                  </>
                )}
              </div>
            </div>
          </div>
          <p className="shrink-0 text-xs text-slate-400">© 2026 ANVI. All rights reserved.</p>
        </section>

        <aside className="flex items-center justify-center overflow-hidden px-6 pb-8 lg:h-screen lg:min-h-0 lg:justify-end lg:px-0 lg:py-4 lg:pr-4">
          <img
            src="/images/login-right-photo-ver6.png?v=6"
            alt="AI 시험 감독 서비스 소개"
            className="h-auto w-full max-w-[720px] rounded-[1.5rem] object-contain lg:h-[calc(100vh-2rem)] lg:w-auto lg:max-w-full"
          />
        </aside>
      </div>
    </div>
  );
}
