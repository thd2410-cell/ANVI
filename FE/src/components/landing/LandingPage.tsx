'use client';

import { ScrollStoryLanding } from './ScrollStoryLanding';

type LandingPageProps = {
  onLoginClick: () => void;
};

export function LandingPage({ onLoginClick }: LandingPageProps) {
  return (
    <main className="min-h-screen overflow-x-hidden bg-white text-slate-900">
      <ScrollStoryLanding onLoginClick={onLoginClick} />
    </main>
  );
}
