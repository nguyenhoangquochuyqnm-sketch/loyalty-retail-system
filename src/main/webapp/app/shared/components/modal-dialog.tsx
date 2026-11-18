import './modal-dialog.scss';

import React, { useEffect, useId, useRef } from 'react';

export interface NativeModalDialogProps {
  open: boolean;
  title: React.ReactNode;
  onClose: () => void;
  closedBy?: 'any' | 'closerequest' | 'none';
  size?: 'sm' | 'md' | 'lg';
  children: React.ReactNode;
  footer?: React.ReactNode;
  dataCy?: string;
}

const isOutsideDialog = (event: PointerEvent, dialog: HTMLDialogElement): boolean => {
  const rect = dialog.getBoundingClientRect();
  return event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom;
};

export const NativeModalDialog = ({
  open,
  title,
  onClose,
  closedBy = 'closerequest',
  size = 'md',
  children,
  footer,
  dataCy,
}: NativeModalDialogProps) => {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleId = useId();

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) {
      return;
    }

    if (open) {
      if (!dialog.open) {
        if (typeof dialog.showModal === 'function') {
          dialog.showModal();
        } else {
          dialog.setAttribute('open', '');
        }
      }
    } else if (dialog.open) {
      if (typeof dialog.close === 'function') {
        dialog.close();
      } else {
        dialog.removeAttribute('open');
      }
    }
  }, [open]);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) {
      return undefined;
    }

    const handleClose = () => {
      dialog.returnValue = '';
      onClose();
    };

    const handleCancel = (event: Event) => {
      if (closedBy === 'none') {
        event.preventDefault();
      }
    };

    dialog.addEventListener('close', handleClose);
    dialog.addEventListener('cancel', handleCancel);

    return () => {
      dialog.removeEventListener('close', handleClose);
      dialog.removeEventListener('cancel', handleCancel);
    };
  }, [closedBy, onClose]);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog || closedBy !== 'any' || typeof HTMLDialogElement === 'undefined' || 'closedBy' in HTMLDialogElement.prototype) {
      return undefined;
    }

    // Fallback light-dismiss when dialog.closedBy is unsupported (e.g. Safari)
    let pressedOutside = false;
    const onPointerDown = (e: PointerEvent) => {
      pressedOutside = isOutsideDialog(e, dialog);
    };
    const onPointerUp = (e: PointerEvent) => {
      if (pressedOutside && isOutsideDialog(e, dialog) && dialog.open) {
        if (typeof dialog.close === 'function') {
          dialog.close();
        } else {
          dialog.removeAttribute('open');
          onClose();
        }
      }
      pressedOutside = false;
    };
    dialog.addEventListener('pointerdown', onPointerDown);
    dialog.addEventListener('pointerup', onPointerUp);
    return () => {
      dialog.removeEventListener('pointerdown', onPointerDown);
      dialog.removeEventListener('pointerup', onPointerUp);
    };
  }, [closedBy, onClose]);

  const handleCloseButton = () => {
    const dialog = dialogRef.current;
    if (dialog && typeof dialog.close === 'function' && dialog.open) {
      dialog.close('dismiss');
    } else {
      dialog?.removeAttribute('open');
      onClose();
    }
  };

  const sizeClass = size === 'sm' ? 'loyalty-dialog--sm' : size === 'lg' ? 'loyalty-dialog--lg' : '';

  return (
    <dialog
      ref={dialogRef}
      className={`loyalty-dialog ${sizeClass}`.trim()}
      aria-labelledby={titleId}
      data-cy={dataCy}
      {...({ closedby: closedBy } as Record<string, string>)}
    >
      <div className="loyalty-dialog__header">
        <h2 id={titleId} className="loyalty-dialog__title">
          {title}
        </h2>
        <button type="button" className="loyalty-dialog__close" aria-label="Close dialog" onClick={handleCloseButton}>
          <span aria-hidden="true">&times;</span>
        </button>
      </div>
      <div className="loyalty-dialog__body">{children}</div>
      {footer ? <div className="loyalty-dialog__footer">{footer}</div> : null}
    </dialog>
  );
};

export default NativeModalDialog;
