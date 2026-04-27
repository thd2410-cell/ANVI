import type { ReactNode } from 'react';

import { navigate } from '@shared/router';

import './AdminShell.css';

type AdminShellProps = {
  activePath: string;
  children: ReactNode;
};

const navigation = [
  { to: '/dashboard', label: '홈 대시보드' },
  { to: '/exams/hosted', label: '주최 시험 관리' },
  { to: '/exams/new', label: '새 시험 생성' },
  { to: '/exams/active', label: '진행중 시험 관리' },
  { to: '/reports/candidate', label: '응시자 리포트' },
  { to: '/reports/final', label: '개별 리포트' }
];

export function AdminShell({ activePath, children }: AdminShellProps) {
  return (
    <div className="admin-shell">
      <header className="admin-shell__header">
        <div className="admin-shell__brand">
          <span>ANVI</span>
          <strong>Exam Admin</strong>
        </div>
        <nav className="admin-shell__nav" aria-label="관리자 메뉴">
          {navigation.map((item) => (
            <button
              key={item.to}
              className={activePath === item.to ? 'active' : ''}
              type="button"
              onClick={() => navigate(item.to)}
            >
              {item.label}
            </button>
          ))}
        </nav>
        <button className="admin-shell__logout" type="button" onClick={() => navigate('/login')}>
          로그아웃
        </button>
      </header>
      <div className="admin-shell__workspace">
        <header className="admin-shell__topbar">
          <div>
            <span>관리자 콘솔</span>
            <strong>하드코딩 화면 검수용</strong>
          </div>
        </header>
        {children}
      </div>
    </div>
  );
}
