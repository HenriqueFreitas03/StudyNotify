import type { HTMLAttributes, ReactNode } from 'react';

type Tone = 'default' | 'primary' | 'amber' | 'red';

interface StatProps extends HTMLAttributes<HTMLElement> {
  label: string;
  value: ReactNode;
  meta?: ReactNode;
  tone?: Tone;
  wide?: boolean;
}

export default function Stat({
  label,
  value,
  meta,
  tone = 'default',
  wide = false,
  className,
  ...props
}: StatProps) {
  const classes = ['stat', `stat--${tone}`, wide ? 'stat--wide' : '', className]
    .filter(Boolean)
    .join(' ');

  return (
    <article className={classes} {...props}>
      <span className="stat__label">{label}</span>
      <span className="stat__value mono">{value}</span>
      {meta ? <span className="stat__meta">{meta}</span> : null}
    </article>
  );
}
