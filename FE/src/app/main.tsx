import { useEffect, useLayoutEffect, useRef } from 'react';
import { createRoot } from 'react-dom/client';
import { MemoryRouter, useLocation, useNavigate } from 'react-router-dom';

import { App } from './App';
import './styles/global.css';

const APP_DESIGN_WIDTH = 1360;
const APP_HORIZONTAL_SAFE_GUTTER = 32;
const APP_MAX_SCALE = 0.75;
const APP_MIN_SCALE = 0.54;
const APP_DESKTOP_LAYOUT_MIN_WIDTH = 768;
const FIXED_BROWSER_URL = '/';
const ANVI_HISTORY_MARKER = 'anvi-memory-route';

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

function getRouteKey(location: { pathname: string; search: string; hash: string }) {
  return `${location.pathname}${location.search}${location.hash}`;
}

function getHistoryDepth(state: unknown) {
  if (!state || typeof state !== 'object' || !('anviDepth' in state)) {
    return null;
  }

  const depth = Number((state as { anviDepth: unknown }).anviDepth);
  return Number.isFinite(depth) ? depth : null;
}

function getAppHistoryState(routeKey: string, depth: number) {
  const currentState = window.history.state && typeof window.history.state === 'object' ? window.history.state : {};

  return {
    ...currentState,
    anviHistory: ANVI_HISTORY_MARKER,
    anviRouteKey: routeKey,
    anviDepth: depth
  };
}

export function RoutedApp() {
  const location = useLocation();
  const navigate = useNavigate();
  const lastRouteKeyRef = useRef<string | null>(null);
  const historyDepthRef = useRef(0);
  const syncFromBrowserHistoryRef = useRef(false);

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

  useLayoutEffect(() => {
    const routeKey = getRouteKey(location);

    if (lastRouteKeyRef.current === null) {
      const initialDepth = getHistoryDepth(window.history.state) ?? 0;
      lastRouteKeyRef.current = routeKey;
      historyDepthRef.current = initialDepth;
      window.history.replaceState(getAppHistoryState(routeKey, initialDepth), '', FIXED_BROWSER_URL);
      return;
    }

    if (lastRouteKeyRef.current === routeKey) {
      return;
    }

    if (syncFromBrowserHistoryRef.current) {
      syncFromBrowserHistoryRef.current = false;
      lastRouteKeyRef.current = routeKey;
      window.history.replaceState(getAppHistoryState(routeKey, historyDepthRef.current), '', FIXED_BROWSER_URL);
      return;
    }

    const nextDepth = historyDepthRef.current + 1;
    lastRouteKeyRef.current = routeKey;
    historyDepthRef.current = nextDepth;
    window.history.pushState(getAppHistoryState(routeKey, nextDepth), '', FIXED_BROWSER_URL);
  }, [location]);

  useEffect(() => {
    const handlePopState = (event: PopStateEvent) => {
      const state = event.state as { anviHistory?: unknown } | null;

      if (state?.anviHistory !== ANVI_HISTORY_MARKER) {
        return;
      }

      const targetDepth = getHistoryDepth(state);

      if (targetDepth === null || targetDepth === historyDepthRef.current) {
        return;
      }

      const direction = targetDepth < historyDepthRef.current ? -1 : 1;
      historyDepthRef.current = targetDepth;
      syncFromBrowserHistoryRef.current = true;
      navigate(direction);
    };

    window.addEventListener('popstate', handlePopState);

    return () => {
      window.removeEventListener('popstate', handlePopState);
    };
  }, [navigate]);

  return <App />;
}

const initialRoute = `${window.location.pathname}${window.location.search}${window.location.hash}` || '/';
window.history.replaceState(window.history.state, '', FIXED_BROWSER_URL);

createRoot(document.getElementById('root')!).render(
  <MemoryRouter initialEntries={[initialRoute]}>
    <RoutedApp />
  </MemoryRouter>
);
