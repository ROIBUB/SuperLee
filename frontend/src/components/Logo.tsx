import { cn } from '@/lib/utils';

export function LogoMark({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 32" className={cn('size-8', className)} aria-hidden>
      <g fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M3.5 14h25l-3 14h-19z" />
        <path d="M10 14l4-8M22 14l-4-8M11.500 19v4M16 19v4M20.5 19v4" />
      </g>
      <path d="M16 9c0-5 4-7 8-7 0 4-3 7-8 7z" fill="#e0855c" />
    </svg>
  );
}

export function Logo({ className }: { className?: string }) {
  return (
    <span className={cn('inline-flex items-center gap-2 font-display text-xl font-semibold', className)}>
      <LogoMark />
      SuperLee
    </span>
  );
}
