import { useLayoutEffect } from 'react';
import { createRoot } from 'react-dom/client';
import { MemoryRouter, useLocation } from 'react-router-dom';

import { App } from './App';
import './styles/global.css';

export function RoutedApp() {
  const location = useLocation();

  useLayoutEffect(() => {
    document.body.dataset.anviRoute = location.pathname === '/' ? 'landing' : location.pathname === '/login' || location.pathname === '/signup' ? 'auth' : 'app';
  }, [location.pathname]);

  return <App />;
}

const initialRoute = `${window.location.pathname}${window.location.search}${window.location.hash}` || '/';
window.history.replaceState(window.history.state, '', '/');

createRoot(document.getElementById('root')!).render(
  <MemoryRouter initialEntries={[initialRoute]}>
    <RoutedApp />
  </MemoryRouter>
);
