import { X } from 'lucide-react';
import { useEffect, useRef } from 'react';

import { errorMessage } from '../../api/client';
import { useTemplate, useUpdateIntake } from '../../api/queries';
import type { TcmConsultationDetail, TcmConsultationRequest } from '../../api/types';
import { detailToFormValues } from '../../lib/form';
import { InlineAlert } from '../ui/StateBlock';
import { ConsultationForm } from './ConsultationForm';

export function IntakeSheet({
  detail,
  onClose,
}: {
  detail: TcmConsultationDetail;
  onClose: () => void;
}) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const templateQuery = useTemplate();
  const update = useUpdateIntake(detail.id);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog && !dialog.open) {
      dialog.showModal();
    }
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = previousOverflow;
      if (dialog?.open) {
        dialog.close();
      }
    };
  }, []);

  const handleSubmit = (payload: TcmConsultationRequest) => {
    update.mutate(payload, {
      onSuccess: () => onClose(),
    });
  };

  return (
    <dialog
      ref={dialogRef}
      className="intake-sheet"
      aria-labelledby="intake-sheet-title"
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div className="intake-sheet__panel">
        <header className="intake-sheet__head">
          <div>
            <p className="eyebrow">补充四诊 · REFINE</p>
            <h2 id="intake-sheet-title">再添一笔，线索会更清楚。</h2>
            <p className="intake-sheet__lead">修改只影响当前案卷；保存后会重新做一次知识匹配。</p>
          </div>
          <button
            type="button"
            className="icon-button"
            onClick={onClose}
            aria-label="关闭补充四诊面板"
            autoFocus
          >
            <X size={22} aria-hidden="true" />
          </button>
        </header>

        {update.isError ? (
          <InlineAlert tone="error">{errorMessage(update.error)}</InlineAlert>
        ) : null}

        <div className="intake-sheet__scroll">
          <ConsultationForm
            key={String(detail.updatedAt ?? detail.id)}
            initialValues={detailToFormValues(detail)}
            template={templateQuery.data}
            isSubmitting={update.isPending}
            submitLabel="保存并重新分析"
            submitHint="会覆盖当前分析快照，原输入不会被丢弃"
            onSubmit={handleSubmit}
            onCancel={onClose}
          />
        </div>
      </div>
    </dialog>
  );
}
