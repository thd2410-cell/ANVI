import { useLayoutEffect } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, useLocation } from 'react-router-dom';

import { App } from './App';
import './styles/global.css';

export function RoutedApp() {
  const location = useLocation();

  useLayoutEffect(() => {
    document.body.dataset.anviRoute = location.pathname === '/' ? 'landing' : location.pathname === '/login' || location.pathname === '/signup' ? 'auth' : 'app';
  }, [location.pathname]);

  return <App />;
}

createRoot(document.getElementById('root')!).render(
  <BrowserRouter>
    <RoutedApp />
  </BrowserRouter>
);
