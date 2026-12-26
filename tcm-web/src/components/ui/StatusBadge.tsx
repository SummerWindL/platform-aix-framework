import clsx from 'clsx';

import type { ConsultationStatus } from '../../api/types';
import { STATUS_META } from '../../lib/constants';

export function StatusBadge({
  status,
  className,
}: {
  status: ConsultationStatus;
  className?: string;
}) {
  const meta = STATUS_META[status] ?? STATUS_META.ANALYZED;
  return (
    <span className={clsx('status-badge', className)} data-status={status}>
      <span className="status-badge__dot" aria-hidden="true" />
      {meta.label}
    </span>
  );
}
