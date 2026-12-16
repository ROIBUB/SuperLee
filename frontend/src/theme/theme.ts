import { useSyncExternalStore } from 'react';

export type ThemeChoice = 'light' | 'dark' | 'system';

const listeners = new Set<() => void>();
const media = () => window.matchMedia('(prefers-color-scheme: dark)');

export const themeChoice = (): ThemeChoice => (localStorage.getItem('superlee-theme') as ThemeChoice | null) ?? 'system';

export function applyTheme(choice: ThemeChoice) {
  localStorage.setItem('superlee-theme', choice);
  document.documentElement.classList.toggle('dark', choice === 'dark' || (choice === 'system' && media().matches));
  listeners.forEach((listener) => listener());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useTheme() {
  const choice = useSyncExternalStore(subscribe, themeChoice);
  const dark = useSyncExternalStore(subscribe, () => document.documentElement.classList.contains('dark'));
  return { choice, dark, setTheme: applyTheme };
}
