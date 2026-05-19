import { useState } from 'react';
import { BsArrowLeftCircle } from 'react-icons/bs';

import { ApiError } from '@shared/api';

export type SignUpPayload = {
  email: string;
  password: string;
  name: string;
  phone: string;
  organization: string;
};

export function SignUpPage({
  onBack,
  onSubmit
}: {
  onBack: () => void;
  onSubmit: (payload: SignUpPayload) => Promise<void>;
}) {
  const [passwordError, setPasswordError] = useState('');
  const [submitError, setSubmitError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  return (
    <div className="login-page text-slate-900">
      <div className="login-stage">
        <section className="login-pane login-pane--form bg-white">
          <div className="login-auth-header flex shrink-0 flex-col items-start gap-6">
            <button type="button" onClick={onBack}>
              <img src="/images/anvi_logoname.png" alt="ANVI" className="h-10 w-auto object-contain" />
            </button>
            <button type="button" onClick={onBack} aria-label="뒤로가기" className="inline-flex items-center gap-2 text-sm font-semibold text-slate-500 transition hover:text-sky-700">
              <BsArrowLeftCircle className="h-5 w-5" />
              <span>뒤로가기</span>
            </button>
          </div>

          <div className="login-form-body">
            <div className="login-form-panel w-full max-w-[560px]">
              <div className="mb-6">
                <h1 className="text-4xl font-bold tracking-[-0.01em] text-slate-950">회원가입</h1>
              </div>

              <form
                className="space-y-3"
                autoComplete="off"
                onSubmit={(event) => {
                  event.preventDefault();
                  const formData = new FormData(event.currentTarget);
                  const password = String(formData.get('password') ?? '');
                  const passwordConfirm = String(formData.get('passwordConfirm') ?? '');

                  setSubmitError('');

                  if (password !== passwordConfirm) {
                    setPasswordError('비밀번호가 일치하지 않습니다.');
                    return;
                  }

                  setPasswordError('');
                  setIsSubmitting(true);

                  onSubmit({
                    email: String(formData.get('email') ?? '').trim(),
                    password,
                    name: String(formData.get('name') ?? '').trim(),
                    phone: String(formData.get('phone') ?? '').trim(),
                    organization: String(formData.get('organization') ?? '').trim()
                  })
                    .catch((error: unknown) => {
                      if (error instanceof ApiError) {
                        setSubmitError(error.message);
                        return;
                      }

                      setSubmitError('회원가입 요청에 실패했습니다. 잠시 후 다시 시도해 주세요.');
                    })
                    .finally(() => {
                      setIsSubmitting(false);
                    });
                }}
              >
                <label className="block">
                  <span className="block text-base font-semibold text-slate-700">아이디(이메일)</span>
                  <input
                    name="email"
                    className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50 [&:-webkit-autofill]:shadow-[inset_0_0_0_1000px_white] [&:-webkit-autofill]:[-webkit-text-fill-color:#0f172a]"
                    placeholder="admin@anvi.com"
                    type="email"
                    autoComplete="off"
                    required
                  />
                </label>

                <div className="grid gap-3 sm:grid-cols-2">
                  <label className="block">
                    <span className="block text-base font-semibold text-slate-700">비밀번호</span>
                    <input
                      name="password"
                      className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                      placeholder="비밀번호"
                      type="password"
                      autoComplete="new-password"
                      required
                    />
                    <span className="mt-1 block text-xs font-medium text-slate-500">영문+숫자+특수문자 조합 8~30자</span>
                  </label>

                  <label className="block">
                    <span className="block text-base font-semibold text-slate-700">비밀번호 확인</span>
                    <input
                      name="passwordConfirm"
                      className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                      placeholder="비밀번호 확인"
                      type="password"
                      autoComplete="new-password"
                      required
                    />
                  </label>
                </div>
                {passwordError ? <p className="text-sm font-medium text-red-600">{passwordError}</p> : null}

                <div className="grid gap-3 sm:grid-cols-2">
                  <label className="block">
                    <span className="block text-base font-semibold text-slate-700">이름</span>
                    <input
                      name="name"
                      className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                      placeholder="홍길동"
                      required
                    />
                  </label>

                  <label className="block">
                    <span className="block text-base font-semibold text-slate-700">전화번호</span>
                    <input
                      name="phone"
                      className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                      placeholder="01012345678"
                      inputMode="numeric"
                    />
                  </label>
                </div>

                <label className="block">
                  <span className="block text-base font-semibold text-slate-700">소속 기관</span>
                  <input
                    name="organization"
                    className="mt-3 h-14 w-full rounded-lg border border-slate-200 bg-white px-5 text-base font-medium text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-50"
                    placeholder="SSAFY"
                  />
                </label>
                {submitError ? <p className="text-sm font-medium text-red-600">{submitError}</p> : null}

                <button
                  type="submit"
                  className="mt-4 w-full rounded-lg bg-[#006FE6] py-4 text-base font-bold text-white shadow-[0_10px_24px_rgba(0,111,230,0.24)] transition hover:bg-[#005BC4] disabled:cursor-not-allowed disabled:opacity-70"
                  disabled={isSubmitting}
                >
                  {isSubmitting ? '가입 중...' : '가입하기'}
                </button>
              </form>

              <div className="mt-8 flex items-center justify-between text-base">
                <span className="text-slate-500">이미 계정이 있으신가요?</span>
                <button type="button" onClick={onBack} className="font-semibold text-sky-700 transition hover:text-sky-500">
                  로그인으로
                </button>
              </div>
            </div>
          </div>

          <p className="shrink-0 text-xs text-slate-400">© 2026 ANVI. All rights reserved.</p>
        </section>

        <aside className="login-pane login-pane--visual bg-white">
          <img
            src="/images/login-right-photo-ver6.png?v=6"
            alt="AI 시험 감독 서비스 소개"
            className="login-visual-image"
          />
        </aside>
      </div>
    </div>
  );
}
