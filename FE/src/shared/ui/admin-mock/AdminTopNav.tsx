import { useEffect, useRef, useState, type ReactNode } from 'react';
import { LuCalendar, LuChevronDown, LuPlus } from 'react-icons/lu';
import { useLocation, useNavigate } from 'react-router-dom';

import { ApiError, changePassword, getMe, sendWithdrawalCode, updateMe, withdraw, type ProctorMeResponse } from '@shared/api';

type AdminTopNavProps = {
  activeItem?: string;
  userName?: string;
  userEmail?: string | null;
  userOrganization?: string | null;
  onOpenDashboard?: () => void;
  onOpenMonitoring?: () => void;
  onOpenHistory?: () => void;
  onOpenExamList?: () => void;
  onOpenTodayExams?: () => void;
  onCreateExam?: () => void;
  todayExamCount?: number;
  onLogout?: () => Promise<void> | void;
  onProfileRefresh?: () => Promise<ProctorMeResponse>;
  headerActions?: ReactNode;
  hideTodayExamCount?: boolean;
};

type EditableField = 'name' | 'phone' | 'organization' | null;

type ProfileDraft = {
  name: string;
  email: string;
  phone: string;
  organization: string;
};

type PasswordDraft = {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
};

type WithdrawDraft = {
  code: string;
  currentPassword: string;
};

const PASSWORD_RULE = /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,30}$/;
const WITHDRAW_CODE_RULE = /^\d{6}$/;

function ProfileIcon() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-5 w-5">
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 12a4 4 0 1 0-4-4 4 4 0 0 0 4 4Zm-7 8a7 7 0 0 1 14 0" />
    </svg>
  );
}

function LogoutIcon() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-5 w-5">
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 3a9 9 0 1 0 9 9" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 7V3m0 0-2 2m2-2 2 2" />
    </svg>
  );
}

function ChevronIcon({ open }: { open: boolean }) {
  return <LuChevronDown className={`h-4 w-4 transition ${open ? 'rotate-180' : ''}`} />;
}

function toProfileDraft(profile: ProctorMeResponse): ProfileDraft {
  return {
    name: profile.name,
    email: profile.email,
    phone: profile.phone ?? '',
    organization: profile.organization ?? ''
  };
}

function getProfileFieldError(field: EditableField, draft: ProfileDraft) {
  if (field === 'name') {
    const name = draft.name.trim();

    if (!name) {
      return '이름을 입력해주세요.';
    }

    if (name.length > 10) {
      return '이름은 10자 이하여야 합니다.';
    }
  }

  if (field === 'phone' && draft.phone && !/^\d{11}$/.test(draft.phone)) {
    return '전화번호는 숫자 11자리여야 합니다.';
  }

  if (field === 'organization' && draft.organization.length > 20) {
    return '조직은 20자 이하여야 합니다.';
  }

  return null;
}

function getPasswordError(draft: PasswordDraft) {
  if (!draft.currentPassword) {
    return '현재 비밀번호를 입력해주세요.';
  }

  if (!draft.newPassword) {
    return '새 비밀번호를 입력해주세요.';
  }

  if (!PASSWORD_RULE.test(draft.newPassword)) {
    return '새 비밀번호는 영문, 숫자, 특수문자를 포함한 8~30자여야 합니다.';
  }

  if (!draft.confirmPassword) {
    return '새 비밀번호 확인을 입력해주세요.';
  }

  if (draft.newPassword !== draft.confirmPassword) {
    return '새 비밀번호와 확인 값이 일치하지 않습니다.';
  }

  return null;
}

function getWithdrawError(draft: WithdrawDraft) {
  if (!draft.code) {
    return '인증 코드를 입력해주세요.';
  }

  if (!WITHDRAW_CODE_RULE.test(draft.code)) {
    return '인증 코드는 6자리 숫자여야 합니다.';
  }

  if (!draft.currentPassword) {
    return '현재 비밀번호를 입력해주세요.';
  }

  return null;
}

function getWithdrawalCodeErrorMessage(error: unknown) {
  if (!(error instanceof ApiError)) {
    return '인증 코드 발송 중 오류가 발생했습니다.';
  }

  if (error.code === 'AUTH-006') {
    return '인증 코드를 너무 자주 요청하고 있습니다. 잠시 후 다시 시도해주세요.';
  }

  if (error.code === 'AUTH-009') {
    return '인증 코드 메일 발송에 실패했습니다. 잠시 후 다시 시도해주세요.';
  }

  if (error.code === 'PROCTOR-001') {
    return '회원 정보를 찾을 수 없습니다. 다시 로그인 후 시도해주세요.';
  }

  if (error.code === 'AUTH-001') {
    return '로그인이 만료되었습니다. 다시 로그인해주세요.';
  }

  return error.message || '인증 코드 발송 중 오류가 발생했습니다.';
}

function getWithdrawSubmitErrorMessage(error: unknown) {
  if (!(error instanceof ApiError)) {
    return '회원 탈퇴 처리 중 오류가 발생했습니다.';
  }

  if (error.code === 'PROCTOR-003') {
    return '현재 비밀번호가 일치하지 않습니다.';
  }

  if (error.code === 'AUTH-007') {
    return '인증 코드가 올바르지 않거나 만료되었습니다.';
  }

  if (error.code === 'PROCTOR-001') {
    return '회원 정보를 찾을 수 없습니다. 다시 로그인 후 시도해주세요.';
  }

  if (error.code === 'AUTH-001') {
    return '로그인이 만료되었습니다. 다시 로그인해주세요.';
  }

  if (error.code === 'COMMON-002') {
    const codeFieldError = error.errors?.find((item) => item.field === 'code');
    if (codeFieldError?.reason) {
      return codeFieldError.reason;
    }

    const passwordFieldError = error.errors?.find((item) => item.field === 'currentPassword');
    if (passwordFieldError?.reason) {
      return passwordFieldError.reason;
    }

    return '입력값을 다시 확인해주세요.';
  }

  return error.message || '회원 탈퇴 처리 중 오류가 발생했습니다.';
}


export function AdminTopNav({
  activeItem,
  userName = '관리자',
  userEmail,
  userOrganization,
  onOpenDashboard,
  onOpenExamList,
  onOpenTodayExams,
  onCreateExam,
  todayExamCount = 0,
  onLogout,
  onProfileRefresh,
  headerActions,
  hideTodayExamCount = false
}: AdminTopNavProps) {
  const navigate = useNavigate();
  const location = useLocation();
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [isProfileOpen, setIsProfileOpen] = useState(false);
  const [isPasswordModalOpen, setIsPasswordModalOpen] = useState(false);
  const [isPasswordSuccessOpen, setIsPasswordSuccessOpen] = useState(false);
  const [isWithdrawModalOpen, setIsWithdrawModalOpen] = useState(false);
  const [isWithdrawSuccessOpen, setIsWithdrawSuccessOpen] = useState(false);
  const [isLogoutConfirmOpen, setIsLogoutConfirmOpen] = useState(false);
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const [isProfileLoading, setIsProfileLoading] = useState(false);
  const [isProfileSaving, setIsProfileSaving] = useState(false);
  const [isPasswordSaving, setIsPasswordSaving] = useState(false);
  const [isSendingWithdrawalCode, setIsSendingWithdrawalCode] = useState(false);
  const [isWithdrawing, setIsWithdrawing] = useState(false);
  const [editingField, setEditingField] = useState<EditableField>(null);
  const [profileError, setProfileError] = useState<string | null>(null);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [withdrawError, setWithdrawError] = useState<string | null>(null);
  const [withdrawInfo, setWithdrawInfo] = useState<string | null>(null);
  const [profileDraft, setProfileDraft] = useState<ProfileDraft>({
    name: userName,
    email: userEmail ?? '',
    phone: '',
    organization: userOrganization ?? ''
  });
  const [passwordDraft, setPasswordDraft] = useState<PasswordDraft>({
    currentPassword: '',
    newPassword: '',
    confirmPassword: ''
  });
  const [withdrawDraft, setWithdrawDraft] = useState<WithdrawDraft>({
    code: '',
    currentPassword: ''
  });
  const menuRef = useRef<HTMLDivElement>(null);
  const derivedActiveItem =
    activeItem ??
    (location.pathname === '/history'
      ? 'exam-list'
      : location.pathname.includes('/active-management')
        ? 'today'
        : null);

  useEffect(() => {
    const handlePointerDown = (event: MouseEvent) => {
      if (!menuRef.current?.contains(event.target as Node)) {
        setIsMenuOpen(false);
      }
    };

    const handleEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsMenuOpen(false);
        setIsProfileOpen(false);
        setIsPasswordModalOpen(false);
        setIsPasswordSuccessOpen(false);
        setIsWithdrawModalOpen(false);
        setIsWithdrawSuccessOpen(false);
        setIsLogoutConfirmOpen(false);
        setEditingField(null);
        setProfileError(null);
        setPasswordError(null);
        setWithdrawError(null);
      }
    };

    window.addEventListener('mousedown', handlePointerDown);
    window.addEventListener('keydown', handleEscape);

    return () => {
      window.removeEventListener('mousedown', handlePointerDown);
      window.removeEventListener('keydown', handleEscape);
    };
  }, []);

  useEffect(() => {
    if (!isProfileOpen) {
      return;
    }

    let isMounted = true;

    setIsProfileLoading(true);
    setProfileError(null);

    void getMe()
      .then((profile) => {
        if (!isMounted) {
          return;
        }

        setProfileDraft(toProfileDraft(profile));
      })
      .catch(() => {
        if (!isMounted) {
          return;
        }

        setProfileError('회원 정보를 불러오지 못했습니다.');
      })
      .finally(() => {
        if (isMounted) {
          setIsProfileLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [isProfileOpen]);

  const handleLogout = async () => {
    setIsLogoutConfirmOpen(false);
    setIsMenuOpen(false);
    setIsLoggingOut(true);

    try {
      await onLogout?.();
    } finally {
      setIsLoggingOut(false);
    }

    navigate('/login');
  };

  const handleStartEdit = (field: Exclude<EditableField, null>) => {
    setEditingField(field);
    setProfileError(null);
  };

  const handleCancelEdit = () => {
    setEditingField(null);
    setProfileError(null);

    void getMe().then((profile) => {
      setProfileDraft(toProfileDraft(profile));
    });
  };

  const handleSaveProfile = async (field: Exclude<EditableField, null>) => {
    const validationError = getProfileFieldError(field, profileDraft);

    if (validationError) {
      setProfileError(validationError);
      return;
    }

    setIsProfileSaving(true);
    setProfileError(null);

    try {
      await updateMe({
        name: profileDraft.name.trim(),
        phone: profileDraft.phone.trim(),
        organization: profileDraft.organization.trim()
      });

      const refreshedProfile = onProfileRefresh ? await onProfileRefresh() : await getMe();
      setProfileDraft(toProfileDraft(refreshedProfile));
      setEditingField(null);
    } catch (error) {
      if (error instanceof ApiError) {
        setProfileError(error.message);
      } else {
        setProfileError('회원 정보 저장 중 오류가 발생했습니다.');
      }
    } finally {
      setIsProfileSaving(false);
    }
  };

  const handleOpenPasswordModal = () => {
    setPasswordDraft({
      currentPassword: '',
      newPassword: '',
      confirmPassword: ''
    });
    setPasswordError(null);
    setIsPasswordModalOpen(true);
  };

  const handleOpenWithdrawModal = () => {
    setWithdrawDraft({
      code: '',
      currentPassword: ''
    });
    setWithdrawError(null);
    setWithdrawInfo(null);
    setIsWithdrawModalOpen(true);
  };

  const handleChangePassword = async () => {
    const validationError = getPasswordError(passwordDraft);

    if (validationError) {
      setPasswordError(validationError);
      return;
    }

    setIsPasswordSaving(true);
    setPasswordError(null);

    try {
      await changePassword({
        currentPassword: passwordDraft.currentPassword,
        newPassword: passwordDraft.newPassword
      });

      setIsPasswordModalOpen(false);
      setIsProfileOpen(false);
      setIsPasswordSuccessOpen(true);
    } catch (error) {
      if (error instanceof ApiError) {
        setPasswordError(error.message);
      } else {
        setPasswordError('비밀번호 수정 중 오류가 발생했습니다.');
      }
    } finally {
      setIsPasswordSaving(false);
    }
  };

  const handlePasswordSuccessConfirm = async () => {
    setIsPasswordSuccessOpen(false);
    await onLogout?.();
    navigate('/login');
  };

  const handleWithdrawSuccessConfirm = async () => {
    setIsWithdrawSuccessOpen(false);
    setWithdrawDraft({
      code: '',
      currentPassword: ''
    });
    setWithdrawError(null);
    setWithdrawInfo(null);
    await onLogout?.();
    navigate('/login');
  };

  const handleSendWithdrawalVerificationCode = async () => {
    setIsSendingWithdrawalCode(true);
    setWithdrawError(null);
    setWithdrawInfo(null);

    try {
      const response = await sendWithdrawalCode();
      setWithdrawInfo(response.message);
    } catch (error) {
      setWithdrawError(getWithdrawalCodeErrorMessage(error));
    } finally {
      setIsSendingWithdrawalCode(false);
    }
  };

  const handleWithdraw = async () => {
    const validationError = getWithdrawError(withdrawDraft);

    if (validationError) {
      setWithdrawError(validationError);
      return;
    }

    setIsWithdrawing(true);
    setWithdrawError(null);
    setWithdrawInfo(null);

    try {
      await withdraw({
        code: withdrawDraft.code,
        currentPassword: withdrawDraft.currentPassword
      });

      setWithdrawDraft({
        code: '',
        currentPassword: ''
      });
      setWithdrawError(null);
      setWithdrawInfo(null);
      setIsWithdrawModalOpen(false);
      setIsProfileOpen(false);
      setIsWithdrawSuccessOpen(true);
    } catch (error) {
      setWithdrawError(getWithdrawSubmitErrorMessage(error));
    } finally {
      setIsWithdrawing(false);
    }
  };

  return (
    <>
      <nav className="sticky top-0 z-50 w-full border-b border-[#E5EAF2] bg-white shadow-[0_6px_20px_rgba(15,23,42,0.035)]">
        <div className="flex h-14 w-full items-center justify-between px-6">
          <div className="flex min-w-0 items-center gap-7">
            <button type="button" onClick={onOpenDashboard} className="flex shrink-0 items-center gap-0">
              <img src="/images/anvi_icon.png" alt="ANVI icon" className="h-8 w-auto object-contain" />
              <img src="/images/anvi_logo.png" alt="ANVI logo" className="h-6 w-auto object-contain" />
            </button>
            <div className="hidden items-center gap-1 md:flex">
              <button
                type="button"
                onClick={onOpenExamList}
                className={`relative rounded-lg px-3 py-2 text-base font-semibold transition-colors duration-200 after:absolute after:bottom-0 after:left-3 after:right-3 after:h-0.5 after:rounded-full after:bg-blue-600 after:transition-opacity after:duration-200 hover:text-blue-600 hover:after:opacity-100 ${
                  derivedActiveItem === 'exam-list' ? 'text-blue-600 after:opacity-100' : 'text-slate-600 after:opacity-0'
                }`}
              >
                종료시험관리
              </button>
              <button
                type="button"
                onClick={onOpenTodayExams ?? onOpenDashboard}
                className={`relative rounded-lg px-3 py-2 text-base font-semibold transition-colors duration-200 after:absolute after:bottom-0 after:left-3 after:right-3 after:h-0.5 after:rounded-full after:bg-blue-600 after:transition-opacity after:duration-200 hover:text-blue-600 hover:after:opacity-100 ${
                  derivedActiveItem === 'today' ? 'text-blue-600 after:opacity-100' : 'text-slate-600 after:opacity-0'
                }`}
              >
                진행중시험
              </button>
              <button
                type="button"
                onClick={onOpenExamList}
                className={`relative rounded-lg px-3 py-2 text-base font-semibold transition-colors duration-200 after:absolute after:bottom-0 after:left-3 after:right-3 after:h-0.5 after:rounded-full after:bg-blue-600 after:transition-opacity after:duration-200 hover:text-blue-600 hover:after:opacity-100 ${
                  derivedActiveItem === 'exam-list' ? 'text-blue-600 after:opacity-100' : 'text-slate-600 after:opacity-0'
                }`}
              >
                종료시험관리
              </button>
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-4">
            {!hideTodayExamCount ? (
              <span className="hidden rounded-full bg-slate-50 px-3 py-1.5 text-sm font-semibold text-slate-500 md:inline-flex">
                <LuCalendar className="mr-1.5 h-4 w-4 text-slate-400" />
                오늘 시험 {todayExamCount}건
              </span>
            ) : null}
            {headerActions}
            {onCreateExam ? (
              <button
                type="button"
                onClick={onCreateExam}
                className="hidden h-9 items-center justify-center gap-1.5 rounded-lg bg-blue-600 px-3.5 text-sm font-semibold text-white shadow-[0_8px_18px_rgba(37,99,235,0.16)] transition hover:bg-blue-700 md:inline-flex"
              >
                <LuPlus className="h-4 w-4" />
                새 시험 만들기
              </button>
            ) : null}
            <div ref={menuRef} className="relative">
            <button
              type="button"
              onClick={() => setIsMenuOpen((current) => !current)}
              className="flex items-center gap-2 rounded-lg px-2 py-1.5 transition hover:bg-slate-50"
              aria-haspopup="menu"
              aria-expanded={isMenuOpen}
            >
              <div className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-sm font-bold text-blue-600">{userName.slice(0, 1)}</div>
              <div className="hidden text-left sm:block">
                <p className="text-base font-semibold text-slate-800">{userName}</p>
                <p className="hidden text-xs font-semibold text-slate-500">관리자</p>
              </div>
              <div className="hidden text-slate-400 sm:block">
                <ChevronIcon open={isMenuOpen} />
              </div>
            </button>

            {isMenuOpen ? (
              <div className="absolute right-0 top-[calc(100%+10px)] z-50 w-48 rounded-[1.25rem] border border-slate-200 bg-white p-2 shadow-[0_18px_40px_rgba(15,23,42,0.12)]">
                <button
                  type="button"
                  onClick={() => {
                    setIsMenuOpen(false);
                    setIsProfileOpen(true);
                  }}
                  className="flex w-full items-center gap-3 rounded-2xl px-3 py-3 text-left text-slate-800 transition hover:bg-slate-50"
                >
                  <span className="text-slate-500">
                    <ProfileIcon />
                  </span>
                  <span className="text-base font-extrabold tracking-tight">회원정보</span>
                </button>
                <button
                  type="button"
                  onClick={() => setIsLogoutConfirmOpen(true)}
                  disabled={isLoggingOut}
                  className="flex w-full items-center gap-3 rounded-2xl px-3 py-3 text-left text-slate-800 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  <span className="text-slate-500">
                    <LogoutIcon />
                  </span>
                  <span className="text-base font-extrabold tracking-tight">{isLoggingOut ? '로그아웃 중...' : '로그아웃'}</span>
                </button>
              </div>
            ) : null}
            </div>
          </div>
        </div>
      </nav>

      {isProfileOpen ? (
        <div className="fixed inset-0 z-[60] flex items-center justify-center bg-slate-950/28 px-5">
          <div className="w-full max-w-xl rounded-[2rem] border border-slate-200 bg-white p-7 shadow-[0_32px_80px_rgba(15,23,42,0.18)]">
            <div className="flex items-start justify-between gap-4">
              <div className="flex items-center gap-4">
                <div className="flex h-16 w-16 items-center justify-center rounded-full bg-blue-50 text-3xl font-bold text-blue-600">
                  {profileDraft.name.slice(0, 1) || userName.slice(0, 1)}
                </div>
                <div>
                  <p className="text-2xl font-black tracking-tight text-slate-900">{profileDraft.name || userName}</p>
                  <p className="mt-1 text-sm font-semibold text-blue-500">{profileDraft.organization || '관리자 계정'}</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => {
                  setIsProfileOpen(false);
                  setEditingField(null);
                  setProfileError(null);
                }}
                className="rounded-full bg-slate-100 px-3 py-1 text-sm font-bold text-slate-500 transition hover:bg-slate-200"
              >
                닫기
              </button>
            </div>

            {isProfileLoading ? (
              <div className="mt-6 rounded-2xl border border-slate-200 bg-slate-50 px-5 py-10 text-center text-sm font-semibold text-slate-500">
                회원 정보를 불러오는 중입니다.
              </div>
            ) : (
              <div className="mt-6 space-y-3">
                {profileError ? <p className="rounded-2xl bg-rose-50 px-4 py-3 text-sm font-semibold text-rose-600">{profileError}</p> : null}

                <div className="rounded-2xl border border-slate-200 bg-white px-5 py-4">
                  <div className="flex items-start justify-between gap-4">
                    <div className="min-w-0 flex-1">
                      <p className="text-xs font-extrabold uppercase tracking-[0.22em] text-slate-400">이름</p>
                      {editingField === 'name' ? (
                        <input
                          value={profileDraft.name}
                          onChange={(event) => setProfileDraft((current) => ({ ...current, name: event.target.value }))}
                          className="mt-2 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm font-bold text-slate-900 outline-none transition focus:border-sky-400"
                          placeholder="이름을 입력하세요"
                        />
                      ) : (
                        <p className="mt-2 text-sm font-bold text-slate-800">{profileDraft.name || '-'}</p>
                      )}
                    </div>
                    {editingField === 'name' ? (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => void handleSaveProfile('name')}
                          disabled={isProfileSaving}
                          className="rounded-full bg-sky-600 px-3 py-1.5 text-xs font-bold text-white transition hover:bg-sky-500 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          확인
                        </button>
                        <button
                          type="button"
                          onClick={handleCancelEdit}
                          disabled={isProfileSaving}
                          className="rounded-full border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                        >
                          취소
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => handleStartEdit('name')}
                        className="rounded-full border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                      >
                        수정
                      </button>
                    )}
                  </div>
                </div>

                <div className="rounded-2xl border border-slate-200 bg-white px-5 py-4">
                  <div className="flex items-start justify-between gap-4">
                    <div className="min-w-0 flex-1">
                      <p className="text-xs font-extrabold uppercase tracking-[0.22em] text-slate-400">Email</p>
                      <p className="mt-2 break-all text-sm font-bold text-slate-800">{profileDraft.email || '로그인 직후 동기화 중'}</p>
                    </div>
                  </div>
                </div>

                <div className="rounded-2xl border border-slate-200 bg-white px-5 py-4">
                  <div className="flex items-start justify-between gap-4">
                    <div className="min-w-0 flex-1">
                      <p className="text-xs font-extrabold uppercase tracking-[0.22em] text-slate-400">전화번호</p>
                      {editingField === 'phone' ? (
                        <input
                          value={profileDraft.phone}
                          onChange={(event) => setProfileDraft((current) => ({ ...current, phone: event.target.value }))}
                          className="mt-2 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm font-bold text-slate-900 outline-none transition focus:border-sky-400"
                          placeholder="숫자 11자리를 입력하세요"
                        />
                      ) : (
                        <p className="mt-2 text-sm font-bold text-slate-800">{profileDraft.phone || '-'}</p>
                      )}
                    </div>
                    {editingField === 'phone' ? (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => void handleSaveProfile('phone')}
                          disabled={isProfileSaving}
                          className="rounded-full bg-sky-600 px-3 py-1.5 text-xs font-bold text-white transition hover:bg-sky-500 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          확인
                        </button>
                        <button
                          type="button"
                          onClick={handleCancelEdit}
                          disabled={isProfileSaving}
                          className="rounded-full border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                        >
                          취소
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => handleStartEdit('phone')}
                        className="rounded-full border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                      >
                        수정
                      </button>
                    )}
                  </div>
                </div>

                <div className="rounded-2xl border border-slate-200 bg-white px-5 py-4">
                  <div className="flex items-start justify-between gap-4">
                    <div className="min-w-0 flex-1">
                      <p className="text-xs font-extrabold uppercase tracking-[0.22em] text-slate-400">조직</p>
                      {editingField === 'organization' ? (
                        <input
                          value={profileDraft.organization}
                          onChange={(event) => setProfileDraft((current) => ({ ...current, organization: event.target.value }))}
                          className="mt-2 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm font-bold text-slate-900 outline-none transition focus:border-sky-400"
                          placeholder="조직을 입력하세요"
                        />
                      ) : (
                        <p className="mt-2 text-sm font-bold text-slate-800">{profileDraft.organization || '-'}</p>
                      )}
                    </div>
                    {editingField === 'organization' ? (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => void handleSaveProfile('organization')}
                          disabled={isProfileSaving}
                          className="rounded-full bg-sky-600 px-3 py-1.5 text-xs font-bold text-white transition hover:bg-sky-500 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          확인
                        </button>
                        <button
                          type="button"
                          onClick={handleCancelEdit}
                          disabled={isProfileSaving}
                          className="rounded-full border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                        >
                          취소
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => handleStartEdit('organization')}
                        className="rounded-full border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-600 transition hover:bg-slate-50"
                      >
                        수정
                      </button>
                    )}
                  </div>
                </div>

                <div className="rounded-2xl border border-slate-200 bg-slate-50/80 px-5 py-5">
                  <p className="text-sm font-extrabold text-slate-900">계정 관리</p>
                  <p className="mt-1 text-sm font-semibold text-slate-500">비밀번호 수정이나 회원 탈퇴를 진행할 수 있습니다.</p>
                  <div className="mt-4 grid gap-3 sm:grid-cols-2">
                    <button
                      type="button"
                      onClick={handleOpenPasswordModal}
                      className="inline-flex h-12 items-center justify-center rounded-2xl border border-slate-200 bg-white px-4 text-sm font-bold text-slate-700 transition hover:bg-slate-100"
                    >
                      비밀번호 수정
                    </button>
                    <button
                      type="button"
                      onClick={handleOpenWithdrawModal}
                      className="inline-flex h-12 items-center justify-center rounded-2xl border border-rose-200 bg-rose-50 px-4 text-sm font-bold text-rose-600 transition hover:bg-rose-100"
                    >
                      회원 탈퇴
                    </button>
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>
      ) : null}

      {isPasswordModalOpen ? (
        <div className="fixed inset-0 z-[70] flex items-center justify-center bg-slate-950/32 px-5">
          <div className="w-full max-w-lg rounded-[2rem] border border-slate-200 bg-white p-7 shadow-[0_32px_80px_rgba(15,23,42,0.22)]">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-2xl font-black tracking-tight text-slate-900">비밀번호 수정</p>
                <p className="mt-2 text-sm font-semibold text-slate-500">현재 비밀번호를 입력하고 새 비밀번호로 변경하세요.</p>
              </div>
              <button
                type="button"
                onClick={() => {
                  setIsPasswordModalOpen(false);
                  setPasswordError(null);
                }}
                className="rounded-full bg-slate-100 px-3 py-1 text-sm font-bold text-slate-500 transition hover:bg-slate-200"
              >
                닫기
              </button>
            </div>

            <div className="mt-6 space-y-4">
              {passwordError ? <p className="rounded-2xl bg-rose-50 px-4 py-3 text-sm font-semibold text-rose-600">{passwordError}</p> : null}

              <label className="block">
                <span className="text-sm font-bold text-slate-700">현재 비밀번호</span>
                <input
                  type="password"
                  value={passwordDraft.currentPassword}
                  onChange={(event) => setPasswordDraft((current) => ({ ...current, currentPassword: event.target.value }))}
                  className="mt-2 h-12 w-full rounded-xl border border-slate-200 px-4 text-sm font-semibold text-slate-900 outline-none transition focus:border-sky-400"
                  placeholder="현재 비밀번호를 입력하세요"
                />
              </label>

              <label className="block">
                <span className="text-sm font-bold text-slate-700">새 비밀번호</span>
                <input
                  type="password"
                  value={passwordDraft.newPassword}
                  onChange={(event) => setPasswordDraft((current) => ({ ...current, newPassword: event.target.value }))}
                  className="mt-2 h-12 w-full rounded-xl border border-slate-200 px-4 text-sm font-semibold text-slate-900 outline-none transition focus:border-sky-400"
                  placeholder="새 비밀번호를 입력하세요"
                />
                <p className="mt-2 text-xs font-semibold text-slate-500">영문, 숫자, 특수문자를 포함한 8~30자여야 합니다.</p>
              </label>

              <label className="block">
                <span className="text-sm font-bold text-slate-700">새 비밀번호 확인</span>
                <input
                  type="password"
                  value={passwordDraft.confirmPassword}
                  onChange={(event) => setPasswordDraft((current) => ({ ...current, confirmPassword: event.target.value }))}
                  className="mt-2 h-12 w-full rounded-xl border border-slate-200 px-4 text-sm font-semibold text-slate-900 outline-none transition focus:border-sky-400"
                  placeholder="새 비밀번호를 다시 입력하세요"
                />
              </label>
            </div>

            <div className="mt-6 flex justify-end gap-3">
              <button
                type="button"
                onClick={() => {
                  setIsPasswordModalOpen(false);
                  setPasswordError(null);
                }}
                className="rounded-full border border-slate-200 px-5 py-2.5 text-sm font-bold text-slate-600 transition hover:bg-slate-50"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void handleChangePassword()}
                disabled={isPasswordSaving}
                className="rounded-full bg-sky-600 px-5 py-2.5 text-sm font-bold text-white transition hover:bg-sky-500 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {isPasswordSaving ? '수정 중...' : '비밀번호 수정'}
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {isPasswordSuccessOpen ? (
        <div className="fixed inset-0 z-[80] flex items-center justify-center bg-slate-950/36 px-5">
          <div className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-7 text-center shadow-[0_32px_80px_rgba(15,23,42,0.22)]">
            <p className="text-2xl font-black tracking-tight text-slate-900">비밀번호 수정 완료</p>
            <p className="mt-3 text-sm font-semibold leading-6 text-slate-500">비밀번호 수정으로 로그아웃됩니다. 다시 로그인 해주세요.</p>
            <button
              type="button"
              onClick={() => void handlePasswordSuccessConfirm()}
              className="mt-6 inline-flex h-12 items-center justify-center rounded-full bg-sky-600 px-6 text-sm font-bold text-white transition hover:bg-sky-500"
            >
              확인
            </button>
          </div>
        </div>
      ) : null}

      {isWithdrawSuccessOpen ? (
        <div className="fixed inset-0 z-[80] flex items-center justify-center bg-slate-950/36 px-5">
          <div className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-7 text-center shadow-[0_32px_80px_rgba(15,23,42,0.22)]">
            <p className="text-2xl font-black tracking-tight text-slate-900">회원 탈퇴 완료</p>
            <p className="mt-3 text-sm font-semibold leading-6 text-slate-500">회원 탈퇴가 완료되었습니다. 로그인 화면으로 이동합니다.</p>
            <button
              type="button"
              onClick={() => void handleWithdrawSuccessConfirm()}
              className="mt-6 inline-flex h-12 items-center justify-center rounded-full bg-sky-600 px-6 text-sm font-bold text-white transition hover:bg-sky-500"
            >
              확인
            </button>
          </div>
        </div>
      ) : null}

      {isLogoutConfirmOpen ? (
        <div className="fixed inset-0 z-[80] flex items-center justify-center bg-slate-950/36 px-5">
          <div className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-7 text-center shadow-[0_32px_80px_rgba(15,23,42,0.22)]">
            <p className="text-2xl font-black tracking-tight text-slate-900">로그아웃</p>
            <p className="mt-3 text-sm font-semibold leading-6 text-slate-500">현재 계정에서 로그아웃하시겠습니까?</p>
            <div className="mt-6 flex justify-center gap-3">
              <button
                type="button"
                onClick={() => setIsLogoutConfirmOpen(false)}
                disabled={isLoggingOut}
                className="rounded-full border border-slate-200 px-5 py-2.5 text-sm font-bold text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void handleLogout()}
                disabled={isLoggingOut}
                className="rounded-full bg-sky-600 px-5 py-2.5 text-sm font-bold text-white transition hover:bg-sky-500 disabled:cursor-not-allowed disabled:bg-sky-300"
              >
                {isLoggingOut ? '로그아웃 중...' : '로그아웃'}
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {isWithdrawModalOpen ? (
        <div className="fixed inset-0 z-[75] flex items-center justify-center bg-slate-950/34 px-5">
          <div className="w-full max-w-lg rounded-[2rem] border border-slate-200 bg-white p-7 shadow-[0_32px_80px_rgba(15,23,42,0.22)]">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-2xl font-black tracking-tight text-slate-900">회원 탈퇴</p>
              </div>
              <button
                type="button"
                onClick={() => setIsWithdrawModalOpen(false)}
                className="rounded-full bg-slate-100 px-3 py-1 text-sm font-bold text-slate-500 transition hover:bg-slate-200"
              >
                닫기
              </button>
            </div>

            <div className="mt-6 rounded-2xl border border-rose-100 bg-rose-50 px-5 py-4">
              <p className="text-sm font-bold text-rose-700">회원 탈퇴 시 계정 정보와 접근 권한이 비활성화되며 복구가 어렵습니다.</p>
              <p className="mt-2 text-sm font-semibold text-rose-600">탈퇴를 진행하려면 인증 코드와 현재 비밀번호를 모두 입력해야 합니다.</p>
            </div>

            <div className="mt-6 space-y-4">
              <div className="rounded-2xl border border-slate-200 bg-slate-50/80 px-5 py-4">
                <p className="text-xs font-bold uppercase tracking-[0.2em] text-slate-400">Email</p>
                <p className="mt-2 text-base font-bold text-slate-900">{profileDraft.email || userEmail || '-'}</p>
                <p className="mt-1 text-sm font-semibold text-slate-500">가입한 이메일로 인증 코드가 전송됩니다.</p>
              </div>

              <label className="block">
                <span className="mb-2 block text-sm font-bold text-slate-700">인증 코드</span>
                <input
                  type="text"
                  inputMode="numeric"
                  maxLength={6}
                  value={withdrawDraft.code}
                  onChange={(event) => {
                    setWithdrawDraft((current) => ({
                      ...current,
                      code: event.target.value.replace(/\D/g, '').slice(0, 6)
                    }));
                    setWithdrawError(null);
                  }}
                  placeholder="이메일로 받은 6자리 코드를 입력하세요"
                  className="h-12 w-full rounded-2xl border border-slate-200 bg-white px-4 text-sm font-semibold text-slate-900 outline-none transition focus:border-sky-400 focus:ring-4 focus:ring-sky-100"
                />
              </label>

              <label className="block">
                <span className="mb-2 block text-sm font-bold text-slate-700">현재 비밀번호</span>
                <input
                  type="password"
                  value={withdrawDraft.currentPassword}
                  onChange={(event) => {
                    setWithdrawDraft((current) => ({
                      ...current,
                      currentPassword: event.target.value
                    }));
                    setWithdrawError(null);
                  }}
                  placeholder="현재 비밀번호를 입력하세요"
                  className="h-12 w-full rounded-2xl border border-slate-200 bg-white px-4 text-sm font-semibold text-slate-900 outline-none transition focus:border-sky-400 focus:ring-4 focus:ring-sky-100"
                />
              </label>

              {withdrawError ? (
                <div className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-semibold text-rose-600">{withdrawError}</div>
              ) : null}

              {withdrawInfo ? (
                <div className="rounded-2xl border border-sky-200 bg-sky-50 px-4 py-3 text-sm font-semibold text-sky-700">{withdrawInfo}</div>
              ) : null}

            </div>

            <div className="mt-6 flex flex-wrap justify-end gap-3">
              <button
                type="button"
                onClick={() => setIsWithdrawModalOpen(false)}
                className="rounded-full border border-slate-200 px-5 py-2.5 text-sm font-bold text-slate-600 transition hover:bg-slate-50"
              >
                취소
              </button>
              <button
                type="button"
                onClick={() => void handleSendWithdrawalVerificationCode()}
                disabled={isSendingWithdrawalCode || isWithdrawing}
                className="rounded-full border border-blue-200 bg-white px-5 py-2.5 text-sm font-bold text-blue-600 transition hover:bg-blue-50"
              >
                {isSendingWithdrawalCode ? '전송 중...' : '인증 코드 보내기'}
              </button>
              <button
                type="button"
                onClick={() => void handleWithdraw()}
                disabled={isWithdrawing || isSendingWithdrawalCode}
                className="rounded-full bg-rose-600 px-5 py-2.5 text-sm font-bold text-white transition hover:bg-rose-500 disabled:cursor-not-allowed disabled:bg-rose-300"
              >
                {isWithdrawing ? '처리 중...' : '회원 탈퇴'}
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </>
  );
}
