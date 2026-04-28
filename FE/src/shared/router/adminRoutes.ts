export type AdminRoute =
  | { name: 'landing' }
  | { name: 'login' }
  | { name: 'dashboard'; selectedDate?: string }
  | { name: 'create-exam' }
  | { name: 'edit-exam'; examId: string }
  | { name: 'active-exam-management'; examId?: string }
  | { name: 'monitoring'; examId: string }
  | { name: 'live-report'; examId: string; candidateId?: string }
  | { name: 'managed-exams' }
  | { name: 'history-report'; examId: string };

export function parseAdminRoute(pathname: string, search: string): AdminRoute {
  const params = new URLSearchParams(search);
  const parts = pathname.split('/').filter(Boolean);

  if (pathname === '/' || pathname === '') {
    return { name: 'landing' };
  }

  if (pathname === '/login') {
    return { name: 'login' };
  }

  if (pathname === '/dashboard') {
    return { name: 'dashboard', selectedDate: params.get('date') ?? undefined };
  }

  if (pathname === '/exams') {
    return { name: 'managed-exams' };
  }

  if (pathname === '/exams/new') {
    return { name: 'create-exam' };
  }

  if (parts[0] === 'exams' && parts[1] && parts[2] === 'edit') {
    return { name: 'edit-exam', examId: parts[1] };
  }

  if (parts[0] === 'exams' && parts[1] && parts[2] === 'active-management') {
    return { name: 'active-exam-management', examId: parts[1] };
  }

  if (pathname === '/exams/active-management') {
    return { name: 'active-exam-management' };
  }

  if (parts[0] === 'exams' && parts[1] && parts[2] === 'monitoring') {
    return { name: 'monitoring', examId: parts[1] };
  }

  if (parts[0] === 'exams' && parts[1] && parts[2] === 'live-report') {
    return { name: 'live-report', examId: parts[1], candidateId: params.get('candidateId') ?? undefined };
  }

  if (parts[0] === 'exams' && parts[1] && parts[2] === 'report') {
    return { name: 'history-report', examId: parts[1] };
  }

  return { name: 'landing' };
}

export function routeToPath(route: AdminRoute): string {
  switch (route.name) {
    case 'landing':
      return '/';
    case 'login':
      return '/login';
    case 'dashboard': {
      const params = new URLSearchParams();
      if (route.selectedDate) {
        params.set('date', route.selectedDate);
      }
      const query = params.toString();
      return query ? `/dashboard?${query}` : '/dashboard';
    }
    case 'create-exam':
      return '/exams/new';
    case 'edit-exam':
      return `/exams/${route.examId}/edit`;
    case 'active-exam-management':
      return route.examId ? `/exams/${route.examId}/active-management` : '/exams/active-management';
    case 'monitoring':
      return `/exams/${route.examId}/monitoring`;
    case 'live-report': {
      const params = new URLSearchParams();
      if (route.candidateId) {
        params.set('candidateId', route.candidateId);
      }
      const query = params.toString();
      return `/exams/${route.examId}/live-report${query ? `?${query}` : ''}`;
    }
    case 'managed-exams':
      return '/exams';
    case 'history-report':
      return `/exams/${route.examId}/report`;
  }
}
