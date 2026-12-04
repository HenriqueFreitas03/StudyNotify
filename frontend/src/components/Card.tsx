import type { HTMLAttributes } from 'react';

interface CardProps extends HTMLAttributes<HTMLElement> {
  accent?: boolean;
}

export default function Card({ accent = false, className, children, ...props }: CardProps) {
  const classes = ['card', accent ? 'card--accent' : '', className].filter(Boolean).join(' ');
  return (
    <section className={classes} {...props}>
      {children}
    </section>
  );
}
