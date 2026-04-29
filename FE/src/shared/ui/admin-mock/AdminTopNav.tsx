type AdminTopNavProps = {
  activeItem?: string;
  userName?: string;
  onOpenDashboard?: () => void;
  onOpenMonitoring?: () => void;
  onOpenHistory?: () => void;
  onOpenExamList?: () => void;
};

export function AdminTopNav({ userName = '김감독', onOpenDashboard, onOpenExamList }: AdminTopNavProps) {
  return (
    <nav className="sticky top-0 z-50 w-full border-b border-slate-200 bg-white shadow-[0_10px_30px_rgba(15,23,42,0.05)]">
      <div className="flex w-full items-center justify-between px-6 py-4">
        <div className="flex items-center gap-4">
          <button type="button" onClick={onOpenDashboard} className="flex items-center gap-0">
            <img src="/images/anvi_icon.png" alt="ANVI 아이콘" className="h-11 w-auto object-contain" />
            <img src="/images/anvi_logo.png" alt="ANVI 로고" className="h-8 w-auto object-contain" />
          </button>
          <div className="ml-10 hidden items-center md:flex">
            <button
              type="button"
              onClick={onOpenExamList}
              className="rounded-xl bg-white px-4 py-3 text-sm font-bold text-blue-600 transition hover:bg-blue-600 hover:text-white"
            >
              시험 목록
            </button>
          </div>
        </div>
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-full bg-blue-50 font-bold text-blue-600">{userName.slice(0, 1)}</div>
          <div className="hidden sm:block">
            <p className="text-sm font-extrabold">{userName}</p>
            <p className="text-xs font-semibold text-slate-500">관리자</p>
          </div>
        </div>
      </div>
    </nav>
  );
}
