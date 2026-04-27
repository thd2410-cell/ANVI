export function navigate(to: string) {
  window.history.pushState({}, '', to);
  window.dispatchEvent(new Event('app:navigate'));
}
