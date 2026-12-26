import clsx from 'clsx';
import { AlertCircle, RotateCcw } from 'lucide-react';
import type { ReactNode } from 'react';

import { PulseLine } from './Decorative';

export function LoadingBlock({ label = '正在翻找…' }: { label?: string }) {
  return (
    <div className="loading-block" role="status" aria-live="polite">
      <span className="loading-block__spinner" aria-hidden="true" />
      <span>{label}</span>
    </div>
  );
}

export function Skeleton({ className }: { className?: string }) {
  return <span className={clsx('skeleton', className)} aria-hidden="true" />;
}

export function SkeletonCard() {
  return (
    <div className="skeleton-card" aria-hidden="true">
      <Skeleton className="skeleton--short" />
      <Skeleton className="skeleton--title" />
      <Skeleton className="skeleton--line" />
      <Skeleton className="skeleton--line" />
      <Skeleton className="skeleton--small" />
    </div>
  );
}

export function EmptyState({
  eyebrow,
  title,
  description,
  children,
  className,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  children?: ReactNode;
  className?: string;
}) {
  return (
    <div className={clsx('empty-state', className)}>
      <PulseLine className="empty-state__pulse" />
      {eyebrow ? <p className="eyebrow">{eyebrow}</p> : null}
      <h3>{title}</h3>
      {description ? <p className="empty-state__description">{description}</p> : null}
      {children ? <div className="empty-state__actions">{children}</div> : null}
    </div>
  );
}

export function ErrorState({
  message,
  onRetry,
}: {
  message: string;
  onRetry?: () => void;
}) {
  return (
    <div className="error-state" role="alert">
      <AlertCircle size={22} aria-hidden="true" />
      <div>
        <strong>这一页暂时翻不开</strong>
        <p>{message}</p>
      </div>
      {onRetry ? (
        <button type="button" className="btn btn--ghost btn--sm" onClick={onRetry}>
          <RotateCcw size={15} aria-hidden="true" />
          重试
        </button>
      ) : null}
    </div>
  );
}

export function InlineAlert({
  tone = 'error',
  children,
  role = 'alert',
}: {
  tone?: 'error' | 'success' | 'info';
  children: ReactNode;
  role?: 'alert' | 'status';
}) {
  return (
    <div className="inline-alert" data-tone={tone} role={role}>
      {children}
    </div>
  );
}
