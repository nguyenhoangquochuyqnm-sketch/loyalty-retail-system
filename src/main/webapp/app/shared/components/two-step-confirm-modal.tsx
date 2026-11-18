import React from 'react';
import { Button } from 'react-bootstrap';

import NativeModalDialog from './modal-dialog';

export interface TwoStepConfirmModalProps {
  open: boolean;
  title: string;
  message: React.ReactNode;
  confirmLabel?: string;
  cancelLabel?: string;
  confirmVariant?: 'primary' | 'danger' | 'warning';
  destructive?: boolean;
  loading?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
  dataCy?: string;
}

export const TwoStepConfirmModal = ({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  cancelLabel = 'Cancel',
  confirmVariant = 'primary',
  destructive = false,
  loading = false,
  onConfirm,
  onCancel,
  dataCy,
}: TwoStepConfirmModalProps) => {
  return (
    <NativeModalDialog
      open={open}
      title={title}
      onClose={onCancel}
      closedBy={loading ? 'none' : 'closerequest'}
      size="sm"
      dataCy={dataCy}
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={onCancel} disabled={loading} autoFocus={destructive}>
            {cancelLabel}
          </Button>
          <Button
            variant={confirmVariant}
            type="button"
            onClick={onConfirm}
            disabled={loading}
            autoFocus={!destructive}
            data-cy="confirmModalSubmit"
          >
            {loading ? 'Processing...' : confirmLabel}
          </Button>
        </>
      }
    >
      <div>{message}</div>
    </NativeModalDialog>
  );
};

export default TwoStepConfirmModal;
