import { useState } from 'react';

import { ApiError } from '@shared/api';
import { PrimaryButton, SecondaryButton } from '@shared/ui/admin-mock';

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
    <div className="flex min-h-screen items-center justify-center bg-[radial-gradient(circle_at_top,rgba(59,130,246,0.18),transparent_28%),#f4f8fc] px-5 py-10">
      <div className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-8 shadow-[0_30px_80px_rgba(15,23,42,0.08)]">
        <div className="flex items-center justify-between gap-3">
          <p className="text-xs font-semibold uppercase tracking-[0.28em] text-sky-700">ANVI Sign Up</p>
          <button type="button" onClick={onBack} className="text-sm font-semibold text-slate-500 transition hover:text-slate-900">
            로그인으로
          </button>
        </div>
        <h1 className="mt-4 text-3xl font-semibold">회원가입</h1>
        <p className="mt-3 text-sm leading-6 text-slate-500">시험 감독 계정 생성을 위한 기본 정보를 입력해 주세요.</p>

        <form
          className="mt-8 space-y-3"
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
          <label className="block space-y-1">
            <span className="px-1 text-sm font-semibold text-slate-700">아이디(이메일)</span>
            <input name="email" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="admin@anvi.com" type="email" autoComplete="off" required />
          </label>

          <label className="block space-y-1">
            <span className="px-1 text-sm font-semibold text-slate-700">비밀번호</span>
            <input name="password" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="비밀번호를 입력하세요" type="password" autoComplete="new-password" required />
            <span className="block px-1 text-xs font-medium text-slate-500">영문+숫자+특수문자 조합 8~30자</span>
          </label>

          <label className="block space-y-1">
            <span className="px-1 text-sm font-semibold text-slate-700">비밀번호 확인</span>
            <input name="passwordConfirm" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="비밀번호를 다시 입력하세요" type="password" autoComplete="new-password" required />
          </label>
          {passwordError ? <p className="px-1 text-sm font-medium text-red-600">{passwordError}</p> : null}

          <label className="block space-y-1">
            <span className="px-1 text-sm font-semibold text-slate-700">이름</span>
            <input name="name" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="홍길동" required />
          </label>

          <label className="block space-y-1">
            <span className="px-1 text-sm font-semibold text-slate-700">전화번호</span>
            <input name="phone" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="01012345678" inputMode="numeric" />
          </label>

          <label className="block space-y-1">
            <span className="px-1 text-sm font-semibold text-slate-700">소속 기관</span>
            <input name="organization" className="h-12 w-full rounded-2xl border border-slate-200 px-4 outline-none" placeholder="SSAFY" />
          </label>
          {submitError ? <p className="px-1 text-sm font-medium text-red-600">{submitError}</p> : null}

          <div className="flex gap-3 pt-3">
            <PrimaryButton type="submit">{isSubmitting ? '가입 중...' : '가입하기'}</PrimaryButton>
            <SecondaryButton onClick={onBack}>로그인으로</SecondaryButton>
          </div>
        </form>
      </div>
    </div>
  );
}
