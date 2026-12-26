import clsx from 'clsx';

import type { KnowledgeSource } from '../../api/types';
import { SOURCE_META } from '../../lib/constants';

export function SourceBadge({
  source,
  withSeal = false,
  className,
}: {
  source: KnowledgeSource;
  withSeal?: boolean;
  className?: string;
}) {
  const meta = SOURCE_META[source];
  return (
    <span className={clsx('source-badge', className)} data-source={source}>
      {withSeal ? (
        <span className="source-badge__seal" aria-hidden="true">
          {meta.seal}
        </span>
      ) : null}
      {meta.label}
    </span>
  );
}
