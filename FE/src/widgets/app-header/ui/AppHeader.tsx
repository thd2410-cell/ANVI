import './AppHeader.css';

export function AppHeader() {
  return (
    <header className="app-header">
      <a className="app-header__brand" href="/">
        S14P31S301
      </a>
      <nav className="app-header__nav" aria-label="Main navigation">
        <a href="#pages">Pages</a>
        <a href="#features">Features</a>
        <a href="#shared">Shared</a>
      </nav>
    </header>
  );
}
