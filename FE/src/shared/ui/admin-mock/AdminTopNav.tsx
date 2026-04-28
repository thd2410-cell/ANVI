const navItems = ['시험 관리', '실시간 감독', '감지 이력', '리포트'] as const;

type NavItem = (typeof navItems)[number];

type AdminTopNavProps = {
  activeItem?: NavItem;
  userName?: string;
  onOpenDashboard?: () => void;
  onOpenMonitoring?: () => void;
  onOpenHistory?: () => void;
};

export function AdminTopNav({
  activeItem = '시험 관리',
  userName = '김감독',
  onOpenDashboard,
  onOpenMonitoring,
  onOpenHistory
}: AdminTopNavProps) {
  const handleItemClick = (item: NavItem) => {
    if (item === '시험 관리') {
      onOpenDashboard?.();
      return;
    }

    if (item === '실시간 감독') {
      onOpenMonitoring?.();
      return;
    }

    if (item === '감지 이력') {
      onOpenHistory?.();
    }
  };

  return (
    <nav className="mx-auto flex max-w-7xl items-center justify-between rounded-2xl bg-white px-7 py-4 shadow-[0_16px_45px_rgba(15,23,42,0.06)]">
      <div className="flex items-center gap-4">
        <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-50 text-sm font-black text-blue-600">AN</div>
        <strong className="text-2xl font-black tracking-tight text-blue-600">ANVI</strong>
        <div className="ml-10 hidden items-center gap-8 text-sm font-bold text-slate-500 md:flex">
          {navItems.map((item) => (
            <button
              key={item}
              type="button"
              onClick={() => handleItemClick(item)}
              className={
                item === activeItem
                  ? 'rounded-xl bg-blue-600 px-4 py-3 text-white'
                  : 'rounded-xl px-4 py-3 transition hover:bg-slate-50 hover:text-slate-700'
              }
            >
              {item}
            </button>
          ))}
        </div>
      </div>
      <div className="flex items-center gap-3">
        <div className="flex h-11 w-11 items-center justify-center rounded-full bg-blue-50 font-bold text-blue-600">{userName.slice(0, 1)}</div>
        <div className="hidden sm:block">
          <p className="text-sm font-extrabold">{userName}</p>
          <p className="text-xs font-semibold text-slate-500">관리자</p>
        </div>
      </div>
    </nav>
  );
}
