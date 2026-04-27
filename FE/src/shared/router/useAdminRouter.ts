import { useEffect, useState } from 'react';

import { type AdminRoute, parseAdminRoute, routeToPath } from './adminRoutes';

function getCurrentRoute() {
  return parseAdminRoute(window.location.pathname, window.location.search);
}

export function useAdminRouter() {
  const [route, setRoute] = useState<AdminRoute>(() => getCurrentRoute());

  useEffect(() => {
    const syncRoute = () => setRoute(getCurrentRoute());
    window.addEventListener('popstate', syncRoute);
    window.addEventListener('app:navigate', syncRoute);
    return () => {
      window.removeEventListener('popstate', syncRoute);
      window.removeEventListener('app:navigate', syncRoute);
    };
  }, []);

  const navigate = (nextRoute: AdminRoute) => {
    window.history.pushState(null, '', routeToPath(nextRoute));
    window.dispatchEvent(new Event('app:navigate'));
    setRoute(nextRoute);
  };

  return { route, navigate };
}
