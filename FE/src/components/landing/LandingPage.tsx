'use client';

import { ScrollStoryLanding } from './ScrollStoryLanding';

type LandingPageProps = {
  onLoginClick: () => void;
};

export function LandingPage({ onLoginClick }: LandingPageProps) {
  return (
    <main className="min-h-screen overflow-x-hidden bg-[#020617] text-white">
      <ScrollStoryLanding onLoginClick={onLoginClick} />
    </main>
  );
}
