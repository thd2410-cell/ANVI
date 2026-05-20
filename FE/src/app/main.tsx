import { useLayoutEffect } from 'react';
import { createRoot } from 'react-dom/client';
import { MemoryRouter, useLocation } from 'react-router-dom';

import { App } from './App';
import './styles/global.css';

const APP_DESIGN_WIDTH = 1360;
const APP_HORIZONTAL_SAFE_GUTTER = 32;
const APP_MAX_SCALE = 0.75;
const APP_MIN_SCALE = 0.54;
const APP_DESKTOP_LAYOUT_MIN_WIDTH = 768;

function syncAppViewportScale(isAppRoute: boolean) {
  if (!isAppRoute || window.innerWidth < APP_DESKTOP_LAYOUT_MIN_WIDTH) {
    document.body.style.removeProperty('--anvi-app-scale');
    document.body.style.removeProperty('--anvi-app-scale-inverse');
    return;
  }

  const availableWidth = Math.max(0, window.innerWidth - APP_HORIZONTAL_SAFE_GUTTER);
  const scale = Math.min(APP_MAX_SCALE, Math.max(APP_MIN_SCALE, availableWidth / APP_DESIGN_WIDTH));

  document.body.style.setProperty('--anvi-app-scale', scale.toFixed(5));
  document.body.style.setProperty('--anvi-app-scale-inverse', (1 / scale).toFixed(5));
}

export function RoutedApp() {
  const location = useLocation();

  useLayoutEffect(() => {
    const routeType = location.pathname === '/' ? 'landing' : location.pathname === '/login' || location.pathname === '/signup' ? 'auth' : 'app';
    const isAppRoute = routeType === 'app';
    let frameId = 0;

    const handleResize = () => {
      window.cancelAnimationFrame(frameId);
      frameId = window.requestAnimationFrame(() => syncAppViewportScale(isAppRoute));
    };

    document.body.dataset.anviRoute = routeType;
    syncAppViewportScale(isAppRoute);
    window.addEventListener('resize', handleResize);

    return () => {
      window.cancelAnimationFrame(frameId);
      window.removeEventListener('resize', handleResize);
    };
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
