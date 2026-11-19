import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Form, Spinner } from 'react-bootstrap';

import { faEye, faEyeSlash, faLock, faLockOpen, faPencilAlt, faPlus, faSync, faTrash } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { CashierResponseDTO, PaginationDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime } from 'app/shared/util/format-utils';

import { createCashier, deleteCashier, getCashiers, updateCashier, updateCashierStatus } from './manager-api';

interface CreateFieldErrors {
  name?: string;
  email?: string;
  password?: string;
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const validateCreateFields = (name: string, email: string, password: string): CreateFieldErrors => {
  const errors: CreateFieldErrors = {};
  const trimmedName = name.trim();
  const trimmedEmail = email.trim();
  if (trimmedName.length < 2 || trimmedName.length > 100) {
    errors.name = 'Full name must be between 2 and 100 characters.';
  }
  if (!trimmedEmail || !EMAIL_PATTERN.test(trimmedEmail) || trimmedEmail.length > 255) {
    errors.email = 'Please enter a valid email address.';
  }
  if (password.length < 8 || password.length > 100) {
    errors.password = 'Temporary password must be between 8 and 100 characters.';
  }
  return errors;
};

interface CreateCashierModalProps {
  open: boolean;
  onClose: () => void;
  onCreated: (created: CashierResponseDTO) => Promise<void>;
}

const CreateCashierModal = ({ open, onClose, onCreated }: CreateCashierModalProps) => {
  const baseId = useId();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [touched, setTouched] = useState<{ name?: boolean; email?: boolean; password?: boolean }>({});
  const [fieldErrors, setFieldErrors] = useState<CreateFieldErrors>({});
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);

  useEffect(() => {
    if (open) {
      setName('');
      setEmail('');
      setPassword('');
      setShowPassword(false);
      setTouched({});
      setFieldErrors({});
      setSubmitError(null);
    }
  }, [open]);

  const handleClose = () => {
    if (!creating) {
      onClose();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errors = validateCreateFields(name, email, password);
    setTouched({ name: true, email: true, password: true });
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setCreating(true);
    setSubmitError(null);
    try {
      const created = await createCashier({ name: name.trim(), email: email.trim(), password });
      await onCreated(created);
    } catch (err) {
      setSubmitError(parseBackendError(err, 'Unable to create cashier account.').message);
    } finally {
      setCreating(false);
    }
  };

  const formId = `${baseId}-create-form`;

  return (
    <NativeModalDialog
      open={open}
      title="Add New Cashier"
      onClose={handleClose}
      closedBy={creating ? 'none' : 'closerequest'}
      size="sm"
      dataCy="createCashierDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={creating}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" form={formId} disabled={creating} data-cy="createCashierSubmitBtn">
            {creating ? 'Creating...' : 'Create Cashier'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {submitError && (
          <Alert variant="danger" className="mb-0" role="alert" data-cy="createCashierErrorAlert">
            {submitError}
          </Alert>
        )}
        <div>
          <Form.Label htmlFor={`${baseId}-c-name`}>
            Full Name <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-c-name`}
            name="name"
            type="text"
            autoComplete="name"
            required
            minLength={2}
            maxLength={100}
            value={name}
            autoFocus
            aria-invalid={Boolean(touched.name && fieldErrors.name)}
            aria-describedby={touched.name && fieldErrors.name ? `${baseId}-c-name-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setName(next);
              if (fieldErrors.name && next.trim().length >= 2 && next.trim().length <= 100) {
                setFieldErrors(prev => ({ ...prev, name: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, name: true }));
              const errs = validateCreateFields(name, email, password);
              setFieldErrors(prev => ({ ...prev, name: errs.name }));
            }}
            data-cy="createCashierNameInput"
          />
          {touched.name && fieldErrors.name && (
            <div id={`${baseId}-c-name-err`} className="text-danger small mt-1">
              {fieldErrors.name}
            </div>
          )}
        </div>

        <div>
          <Form.Label htmlFor={`${baseId}-c-email`}>
            Email <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-c-email`}
            name="email"
            type="email"
            autoComplete="email"
            autoCorrect="off"
            autoCapitalize="none"
            spellCheck={false}
            required
            value={email}
            aria-invalid={Boolean(touched.email && fieldErrors.email)}
            aria-describedby={touched.email && fieldErrors.email ? `${baseId}-c-email-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setEmail(next);
              if (fieldErrors.email && EMAIL_PATTERN.test(next.trim())) {
                setFieldErrors(prev => ({ ...prev, email: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, email: true }));
              const errs = validateCreateFields(name, email, password);
              setFieldErrors(prev => ({ ...prev, email: errs.email }));
            }}
            data-cy="createCashierEmailInput"
          />
          {touched.email && fieldErrors.email && (
            <div id={`${baseId}-c-email-err`} className="text-danger small mt-1">
              {fieldErrors.email}
            </div>
          )}
        </div>

        <div>
          <Form.Label htmlFor={`${baseId}-c-password`}>
            Temporary Password <span aria-hidden="true">*</span>
          </Form.Label>
          <div className="input-group">
            <Form.Control
              id={`${baseId}-c-password`}
              name="password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="new-password"
              required
              minLength={8}
              maxLength={100}
              value={password}
              aria-invalid={Boolean(touched.password && fieldErrors.password)}
              aria-describedby={`${baseId}-c-pw-help${touched.password && fieldErrors.password ? ` ${baseId}-c-pw-err` : ''}`}
              onChange={e => {
                const next = e.target.value;
                setPassword(next);
                if (fieldErrors.password && next.length >= 8 && next.length <= 100) {
                  setFieldErrors(prev => ({ ...prev, password: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, password: true }));
                const errs = validateCreateFields(name, email, password);
                setFieldErrors(prev => ({ ...prev, password: errs.password }));
              }}
              data-cy="createCashierPasswordInput"
            />
            <Button
              variant="outline-secondary"
              type="button"
              aria-pressed={showPassword}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
              onClick={() => setShowPassword(prev => !prev)}
            >
              <FontAwesomeIcon icon={showPassword ? faEyeSlash : faEye} aria-hidden="true" />
            </Button>
          </div>
          <div id={`${baseId}-c-pw-help`} className="form-text">
            Minimum 8 characters. Credentials will be emailed to the cashier.
          </div>
          {touched.password && fieldErrors.password && (
            <div id={`${baseId}-c-pw-err`} className="text-danger small mt-1">
              {fieldErrors.password}
            </div>
          )}
        </div>
      </Form>
    </NativeModalDialog>
  );
};

interface EditCashierModalProps {
  cashier: CashierResponseDTO | null;
  onClose: () => void;
  onUpdated: (updated: CashierResponseDTO) => Promise<void>;
}

const EditCashierModal = ({ cashier, onClose, onUpdated }: EditCashierModalProps) => {
  const baseId = useId();
  const [name, setName] = useState('');
  const [nameError, setNameError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (cashier) {
      setName(cashier.name);
      setNameError(null);
      setSubmitError(null);
    }
  }, [cashier]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!cashier) {
      return;
    }
    const trimmed = name.trim();
    if (trimmed.length < 2 || trimmed.length > 100) {
      setNameError('Full name must be between 2 and 100 characters.');
      return;
    }
    setSaving(true);
    setSubmitError(null);
    try {
      const updated = await updateCashier(cashier.id, { name: trimmed });
      await onUpdated(updated);
    } catch (err) {
      setSubmitError(parseBackendError(err, 'Unable to update cashier.').message);
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-edit-form`;

  return (
    <NativeModalDialog
      open={cashier !== null}
      title={cashier ? `Edit Cashier: ${cashier.name}` : 'Edit Cashier'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="sm"
      dataCy="editCashierDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="editCashierSubmitBtn">
            {saving ? 'Saving...' : 'Save Name'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {submitError && (
          <Alert variant="danger" className="mb-0" role="alert">
            {submitError}
          </Alert>
        )}
        <div>
          <Form.Label htmlFor={`${baseId}-e-name`}>
            Full Name <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-e-name`}
            name="name"
            type="text"
            autoComplete="name"
            required
            minLength={2}
            maxLength={100}
            value={name}
            autoFocus
            aria-invalid={Boolean(nameError)}
            aria-describedby={nameError ? `${baseId}-e-name-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setName(next);
              if (nameError && next.trim().length >= 2 && next.trim().length <= 100) {
                setNameError(null);
              }
            }}
            data-cy="editCashierNameInput"
          />
          {nameError && (
            <div id={`${baseId}-e-name-err`} className="text-danger small mt-1">
              {nameError}
            </div>
          )}
        </div>
      </Form>
    </NativeModalDialog>
  );
};

export const CashierManagement = () => {
  const [cashiers, setCashiers] = useState<CashierResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [editingCashier, setEditingCashier] = useState<CashierResponseDTO | null>(null);
  const [togglingId, setTogglingId] = useState<number | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<CashierResponseDTO | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [historyBlockedTarget, setHistoryBlockedTarget] = useState<CashierResponseDTO | null>(null);
  const [lockingInstead, setLockingInstead] = useState(false);

  const loadCashiers = useCallback(async (page: number, size: number) => {
    setLoading(true);
    setPageError(null);
    try {
      const res = await getCashiers({ page, size });
      setCashiers(res.data);
      setPagination(res.pagination);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load store cashiers.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadCashiers(1, 20);
  }, [loadCashiers]);

  const handleToggleStatus = async (cashier: CashierResponseDTO) => {
    const nextStatus = cashier.status === AccountStatus.ACTIVE ? AccountStatus.LOCKED : AccountStatus.ACTIVE;
    setTogglingId(cashier.id);
    setPageError(null);
    try {
      await updateCashierStatus(cashier.id, { status: nextStatus });
      setSuccessNotice(`${cashier.name} is now ${nextStatus}.`);
      await loadCashiers(pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to update cashier status.').message);
    } finally {
      setTogglingId(null);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) {
      return;
    }
    const target = deleteTarget;
    setDeleting(true);
    setDeleteError(null);
    try {
      await deleteCashier(target.id);
      setDeleteTarget(null);
      setSuccessNotice(`Cashier ${target.name} has been permanently deleted.`);
      await loadCashiers(pagination.page, pagination.size);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to delete cashier.');
      if (parsed.status === 409 && parsed.code === 'HAS_TRANSACTION_HISTORY') {
        setDeleteTarget(null);
        setHistoryBlockedTarget(target);
      } else {
        setDeleteError(parsed.message);
      }
    } finally {
      setDeleting(false);
    }
  };

  const handleLockInstead = async () => {
    if (!historyBlockedTarget) {
      return;
    }
    const target = historyBlockedTarget;
    setLockingInstead(true);
    try {
      await updateCashierStatus(target.id, { status: AccountStatus.LOCKED });
      setHistoryBlockedTarget(null);
      setSuccessNotice(`${target.name} has been locked to preserve transaction history.`);
      await loadCashiers(pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to lock cashier account.').message);
      setHistoryBlockedTarget(null);
    } finally {
      setLockingInstead(false);
    }
  };

  const columns: ResponsiveColumn<CashierResponseDTO>[] = [
    {
      key: 'name',
      header: 'Cashier',
      render: row => (
        <div>
          <div className="fw-semibold">{row.name}</div>
          <div className="text-muted small">#{row.id}</div>
        </div>
      ),
    },
    {
      key: 'email',
      header: 'Email',
      render: row => <span className="text-break">{row.email}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === AccountStatus.ACTIVE ? 'success' : 'danger'} data-cy={`cashierStatus-${row.id}`}>
          {row.status}
        </Badge>
      ),
    },
    {
      key: 'createdAt',
      header: 'Created',
      render: row => <span className="tabular-nums small">{formatBusinessDateTime(row.createdAt)}</span>,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const isLocked = row.status === AccountStatus.LOCKED;
        const isToggling = togglingId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button variant="outline-secondary" size="sm" onClick={() => setEditingCashier(row)} data-cy={`editCashierBtn-${row.id}`}>
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button
              variant={isLocked ? 'outline-success' : 'outline-warning'}
              size="sm"
              disabled={isToggling}
              onClick={() => void handleToggleStatus(row)}
              data-cy={`toggleCashierStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={isLocked ? faLockOpen : faLock} className="me-1" aria-hidden="true" />
              {isToggling ? 'Updating...' : isLocked ? 'Unlock' : 'Lock'}
            </Button>
            <Button
              variant="outline-danger"
              size="sm"
              onClick={() => {
                setDeleteError(null);
                setDeleteTarget(row);
              }}
              data-cy={`deleteCashierBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faTrash} className="me-1" aria-hidden="true" />
              Delete
            </Button>
          </div>
        );
      },
    },
  ];

  return (
    <div className="d-flex flex-column gap-3" data-cy="cashierManagementPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Cashier Accounts</h1>
          <p className="text-muted mb-0">Create, edit, lock, or remove cashiers assigned to your store.</p>
        </div>
        <div className="d-flex gap-2">
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => void loadCashiers(pagination.page, pagination.size)}
            disabled={loading}
          >
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          <Button variant="primary" size="sm" onClick={() => setCreateOpen(true)} data-cy="addCashierBtn">
            <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
            Add Cashier
          </Button>
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="cashierSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="cashierErrorAlert">
          {pageError}
        </Alert>
      )}

      <Card className="shadow-sm">
        <Card.Body>
          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading store cashiers...</span>
            </div>
          ) : (
            <>
              <ResponsiveTable
                caption="Store Cashier Accounts"
                columns={columns}
                rows={cashiers}
                getRowKey={row => row.id}
                emptyMessage="No cashiers are assigned to your store yet."
                dataCy="cashiersTable"
              />
              <ApiPagination
                pagination={pagination}
                disabled={loading}
                onPageChange={nextPage => void loadCashiers(nextPage, pagination.size)}
                onSizeChange={nextSize => void loadCashiers(1, nextSize)}
              />
            </>
          )}
        </Card.Body>
      </Card>

      <CreateCashierModal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={async created => {
          setCreateOpen(false);
          setSuccessNotice(`Cashier account created for ${created.name} (${created.email}).`);
          await loadCashiers(pagination.page, pagination.size);
        }}
      />

      <EditCashierModal
        cashier={editingCashier}
        onClose={() => setEditingCashier(null)}
        onUpdated={async updated => {
          setEditingCashier(null);
          setSuccessNotice(`Updated cashier name to ${updated.name}.`);
          await loadCashiers(pagination.page, pagination.size);
        }}
      />

      <TwoStepConfirmModal
        open={deleteTarget !== null}
        title="Delete Cashier Account"
        confirmLabel="Delete Cashier"
        confirmVariant="danger"
        destructive
        loading={deleting}
        dataCy="deleteCashierConfirmDialog"
        message={
          <div className="d-flex flex-column gap-2">
            {deleteError && <Alert variant="danger">{deleteError}</Alert>}
            <p className="mb-0">
              Are you sure you want to permanently delete <strong>{deleteTarget?.name}</strong> ({deleteTarget?.email})?
            </p>
            <p className="text-muted small mb-0">This is only allowed if the cashier has no processed invoice history.</p>
          </div>
        }
        onCancel={() => {
          if (!deleting) {
            setDeleteTarget(null);
          }
        }}
        onConfirm={() => void handleConfirmDelete()}
      />

      <NativeModalDialog
        open={historyBlockedTarget !== null}
        title="Cannot Delete Cashier With History"
        onClose={() => {
          if (!lockingInstead) {
            setHistoryBlockedTarget(null);
          }
        }}
        closedBy={lockingInstead ? 'none' : 'closerequest'}
        size="sm"
        dataCy="cashierHistoryBlockedDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={() => setHistoryBlockedTarget(null)} disabled={lockingInstead}>
              Cancel
            </Button>
            <Button
              variant="warning"
              type="button"
              onClick={() => void handleLockInstead()}
              disabled={lockingInstead || historyBlockedTarget?.status === AccountStatus.LOCKED}
              data-cy="lockCashierInsteadBtn"
            >
              {lockingInstead ? 'Locking...' : 'Lock Account Instead'}
            </Button>
          </>
        }
      >
        <p className="mb-2">
          <strong>{historyBlockedTarget?.name}</strong> has existing invoice transaction history and cannot be permanently deleted.
        </p>
        <p className="text-muted small mb-0">
          {historyBlockedTarget?.status === AccountStatus.LOCKED
            ? 'This account is already locked and cannot log in.'
            : 'Locking the account immediately revokes active sessions and preserves historical records.'}
        </p>
      </NativeModalDialog>
    </div>
  );
};

export default CashierManagement;
