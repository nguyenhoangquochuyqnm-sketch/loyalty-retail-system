import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import { faCheckCircle, faPencilAlt, faPlus, faPowerOff, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { StoreStatus } from 'app/shared/model/enumerations/store-status.model';
import { PaginationDTO, StoreListItemResponseDTO, StoreManagerResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime } from 'app/shared/util/format-utils';

import { createStore, getStoreManagers, getStores, updateStore, updateStoreStatus } from './admin-api';

interface StoreFieldErrors {
  name?: string;
  address?: string;
  phone?: string;
}

const validateStoreFields = (name: string, address: string, phone: string): StoreFieldErrors => {
  const errors: StoreFieldErrors = {};
  if (!name.trim()) {
    errors.name = 'Store name is required.';
  } else if (name.trim().length > 255) {
    errors.name = 'Store name must not exceed 255 characters.';
  }
  if (!address.trim()) {
    errors.address = 'Address is required.';
  } else if (address.trim().length > 255) {
    errors.address = 'Address must not exceed 255 characters.';
  }
  if (!phone.trim()) {
    errors.phone = 'Phone number is required.';
  } else if (phone.trim().length > 50) {
    errors.phone = 'Phone number must not exceed 50 characters.';
  }
  return errors;
};

export const StoresManagement = () => {
  const baseId = useId();

  const [statusFilter, setStatusFilter] = useState<StoreStatus | ''>('');
  const [hasManagerFilter, setHasManagerFilter] = useState<'' | 'true' | 'false'>('');

  const [stores, setStores] = useState<StoreListItemResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  // Create / Edit modal state
  const [formModalOpen, setFormModalOpen] = useState(false);
  const [editingStore, setEditingStore] = useState<StoreListItemResponseDTO | null>(null);
  const [name, setName] = useState('');
  const [address, setAddress] = useState('');
  const [phone, setPhone] = useState('');
  const [managerId, setManagerId] = useState<string>('');
  const [availableManagers, setAvailableManagers] = useState<StoreManagerResponseDTO[]>([]);
  const [loadingManagers, setLoadingManagers] = useState(false);
  const [touched, setTouched] = useState<{ name?: boolean; address?: boolean; phone?: boolean }>({});
  const [fieldErrors, setFieldErrors] = useState<StoreFieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  // Status & Two-step deactivate confirmation
  const [togglingId, setTogglingId] = useState<number | null>(null);
  const [confirmDeactivate, setConfirmDeactivate] = useState<{
    store: StoreListItemResponseDTO;
    activeManagers: number;
    activeCashiers: number;
  } | null>(null);
  const [confirmingDeactivate, setConfirmingDeactivate] = useState(false);

  const loadStores = useCallback(async (status: StoreStatus | '', hasManager: '' | 'true' | 'false', page: number, size: number) => {
    setLoading(true);
    setPageError(null);
    try {
      const res = await getStores({
        status,
        hasManager: hasManager === '' ? undefined : hasManager === 'true',
        page,
        size,
      });
      setStores(res.data);
      setPagination(res.pagination);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load stores.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadStores(statusFilter, hasManagerFilter, 1, pagination.size);
  }, [loadStores, statusFilter, hasManagerFilter]);

  const openCreateModal = async () => {
    setEditingStore(null);
    setName('');
    setAddress('');
    setPhone('');
    setManagerId('');
    setTouched({});
    setFieldErrors({});
    setFormError(null);
    setFormModalOpen(true);

    setLoadingManagers(true);
    try {
      const res = await getStoreManagers({ unassigned: true, status: AccountStatus.ACTIVE, page: 1, size: 100 });
      setAvailableManagers(res.data);
    } catch {
      setAvailableManagers([]);
    } finally {
      setLoadingManagers(false);
    }
  };

  const openEditModal = (store: StoreListItemResponseDTO) => {
    setEditingStore(store);
    setName(store.name);
    setAddress(store.address ?? '');
    setPhone(store.phone ?? '');
    setManagerId('');
    setTouched({});
    setFieldErrors({});
    setFormError(null);
    setFormModalOpen(true);
  };

  const closeFormModal = () => {
    if (saving) {
      return;
    }
    setFormModalOpen(false);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errors = validateStoreFields(name, address, phone);
    setTouched({ name: true, address: true, phone: true });
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setSaving(true);
    setFormError(null);
    try {
      if (editingStore) {
        const updated = await updateStore(editingStore.id, {
          name: name.trim(),
          address: address.trim(),
          phone: phone.trim(),
        });
        setFormModalOpen(false);
        setSuccessNotice(`Updated store "${updated.name}".`);
      } else {
        const parsedManagerId = managerId ? Number.parseInt(managerId, 10) : null;
        const created = await createStore({
          name: name.trim(),
          address: address.trim(),
          phone: phone.trim(),
          managerId: parsedManagerId,
        });
        setFormModalOpen(false);
        setSuccessNotice(`Created store "${created.name}".`);
      }
      await loadStores(statusFilter, hasManagerFilter, pagination.page, pagination.size);
    } catch (err) {
      setFormError(parseBackendError(err, 'Unable to save store.').message);
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async (store: StoreListItemResponseDTO) => {
    const nextStatus = store.status === StoreStatus.ACTIVE ? StoreStatus.INACTIVE : StoreStatus.ACTIVE;
    setTogglingId(store.id);
    setPageError(null);
    try {
      await updateStoreStatus(store.id, { status: nextStatus, confirm: false });
      setSuccessNotice(`Store "${store.name}" is now ${nextStatus}.`);
      await loadStores(statusFilter, hasManagerFilter, pagination.page, pagination.size);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to update store status.');
      if (parsed.status === 409 && parsed.code === 'CONFIRMATION_REQUIRED') {
        const detail = parsed.details[0] ?? {};
        const activeManagers = typeof detail.activeManagers === 'number' ? detail.activeManagers : 0;
        const activeCashiers = typeof detail.activeCashiers === 'number' ? detail.activeCashiers : 0;
        setConfirmDeactivate({ store, activeManagers, activeCashiers });
      } else {
        setPageError(parsed.message);
      }
    } finally {
      setTogglingId(null);
    }
  };

  const handleConfirmDeactivate = async () => {
    if (!confirmDeactivate) {
      return;
    }
    const { store } = confirmDeactivate;
    setConfirmingDeactivate(true);
    try {
      await updateStoreStatus(store.id, { status: StoreStatus.INACTIVE, confirm: true });
      setConfirmDeactivate(null);
      setSuccessNotice(`Store "${store.name}" has been deactivated.`);
      await loadStores(statusFilter, hasManagerFilter, pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to deactivate store.').message);
      setConfirmDeactivate(null);
    } finally {
      setConfirmingDeactivate(false);
    }
  };

  const columns: ResponsiveColumn<StoreListItemResponseDTO>[] = [
    {
      key: 'name',
      header: 'Store',
      render: row => (
        <div>
          <div className="fw-semibold">{row.name}</div>
          <div className="text-muted small">#{row.id}</div>
        </div>
      ),
    },
    {
      key: 'contact',
      header: 'Address & Phone',
      render: row => (
        <div className="small">
          <div>{row.address || '—'}</div>
          <div className="text-muted">{row.phone || '—'}</div>
        </div>
      ),
    },
    {
      key: 'manager',
      header: 'Store Manager',
      render: row =>
        row.manager ? (
          <div className="small">
            <div className="fw-semibold">{row.manager.name}</div>
            <div className="text-muted">{row.manager.email}</div>
          </div>
        ) : (
          <Badge bg="secondary">Unassigned</Badge>
        ),
    },
    {
      key: 'cashierCount',
      header: 'Cashiers',
      align: 'center',
      render: row => <span className="tabular-nums fw-semibold">{row.cashierCount}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === StoreStatus.ACTIVE ? 'success' : 'secondary'} data-cy={`storeStatus-${row.id}`}>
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
        const isActive = row.status === StoreStatus.ACTIVE;
        const isToggling = togglingId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button variant="outline-secondary" size="sm" onClick={() => openEditModal(row)} data-cy={`editStoreBtn-${row.id}`}>
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button
              variant={isActive ? 'outline-danger' : 'outline-success'}
              size="sm"
              disabled={isToggling}
              onClick={() => void handleToggleStatus(row)}
              data-cy={`toggleStoreStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={isActive ? faPowerOff : faCheckCircle} className="me-1" aria-hidden="true" />
              {isToggling ? 'Updating...' : isActive ? 'Deactivate' : 'Activate'}
            </Button>
          </div>
        );
      },
    },
  ];

  const formId = `${baseId}-store-form`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="storesManagementPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Stores Management</h1>
          <p className="text-muted mb-0">Register branches, assign store managers, and control branch availability.</p>
        </div>
        <div className="d-flex gap-2">
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => void loadStores(statusFilter, hasManagerFilter, pagination.page, pagination.size)}
            disabled={loading}
          >
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          <Button variant="primary" size="sm" onClick={() => void openCreateModal()} data-cy="addStoreBtn">
            <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
            Add Store
          </Button>
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="storeSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="storeErrorAlert">
          {pageError}
        </Alert>
      )}

      <Card className="shadow-sm">
        <Card.Body>
          <search>
            <Row className="g-2 mb-3 align-items-end">
              <Col sm={6} md={3}>
                <Form.Label htmlFor={`${baseId}-status-filter`}>Status</Form.Label>
                <Form.Select
                  id={`${baseId}-status-filter`}
                  size="sm"
                  value={statusFilter}
                  onChange={e => setStatusFilter(e.target.value as StoreStatus | '')}
                  data-cy="storeStatusFilter"
                >
                  <option value="">All statuses</option>
                  <option value={StoreStatus.ACTIVE}>ACTIVE</option>
                  <option value={StoreStatus.INACTIVE}>INACTIVE</option>
                </Form.Select>
              </Col>
              <Col sm={6} md={3}>
                <Form.Label htmlFor={`${baseId}-manager-filter`}>Manager Assignment</Form.Label>
                <Form.Select
                  id={`${baseId}-manager-filter`}
                  size="sm"
                  value={hasManagerFilter}
                  onChange={e => setHasManagerFilter(e.target.value as '' | 'true' | 'false')}
                  data-cy="storeHasManagerFilter"
                >
                  <option value="">All stores</option>
                  <option value="true">Has active manager</option>
                  <option value="false">Unassigned only</option>
                </Form.Select>
              </Col>
            </Row>
          </search>

          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading stores...</span>
            </div>
          ) : (
            <>
              <ResponsiveTable
                caption="Retail Store Branches"
                columns={columns}
                rows={stores}
                getRowKey={row => row.id}
                emptyMessage="No stores match the selected filters."
                dataCy="storesTable"
              />
              <ApiPagination
                pagination={pagination}
                disabled={loading}
                onPageChange={nextPage => void loadStores(statusFilter, hasManagerFilter, nextPage, pagination.size)}
                onSizeChange={nextSize => void loadStores(statusFilter, hasManagerFilter, 1, nextSize)}
              />
            </>
          )}
        </Card.Body>
      </Card>

      <NativeModalDialog
        open={formModalOpen}
        title={editingStore ? `Edit Store: ${editingStore.name}` : 'Add New Store'}
        onClose={closeFormModal}
        closedBy={saving ? 'none' : 'closerequest'}
        size="md"
        dataCy="storeFormDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={closeFormModal} disabled={saving}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="storeFormSubmitBtn">
              {saving ? 'Saving...' : editingStore ? 'Save Changes' : 'Create Store'}
            </Button>
          </>
        }
      >
        <Form id={formId} onSubmit={e => void handleFormSubmit(e)} noValidate className="d-flex flex-column gap-3">
          {formError && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="storeFormErrorAlert">
              {formError}
            </Alert>
          )}
          <div>
            <Form.Label htmlFor={`${baseId}-s-name`}>
              Store Name <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-s-name`}
              name="name"
              type="text"
              required
              maxLength={255}
              value={name}
              autoFocus
              aria-invalid={Boolean(touched.name && fieldErrors.name)}
              aria-describedby={touched.name && fieldErrors.name ? `${baseId}-s-name-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setName(next);
                if (fieldErrors.name && next.trim()) {
                  setFieldErrors(prev => ({ ...prev, name: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, name: true }));
                const errs = validateStoreFields(name, address, phone);
                setFieldErrors(prev => ({ ...prev, name: errs.name }));
              }}
              data-cy="storeNameInput"
            />
            {touched.name && fieldErrors.name && (
              <div id={`${baseId}-s-name-err`} className="text-danger small mt-1">
                {fieldErrors.name}
              </div>
            )}
          </div>

          <div>
            <Form.Label htmlFor={`${baseId}-s-address`}>
              Address <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-s-address`}
              name="address"
              type="text"
              autoComplete="street-address"
              required
              maxLength={255}
              value={address}
              aria-invalid={Boolean(touched.address && fieldErrors.address)}
              aria-describedby={touched.address && fieldErrors.address ? `${baseId}-s-addr-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setAddress(next);
                if (fieldErrors.address && next.trim()) {
                  setFieldErrors(prev => ({ ...prev, address: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, address: true }));
                const errs = validateStoreFields(name, address, phone);
                setFieldErrors(prev => ({ ...prev, address: errs.address }));
              }}
              data-cy="storeAddressInput"
            />
            {touched.address && fieldErrors.address && (
              <div id={`${baseId}-s-addr-err`} className="text-danger small mt-1">
                {fieldErrors.address}
              </div>
            )}
          </div>

          <div>
            <Form.Label htmlFor={`${baseId}-s-phone`}>
              Phone <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-s-phone`}
              name="phone"
              type="tel"
              autoComplete="tel"
              required
              maxLength={50}
              value={phone}
              aria-invalid={Boolean(touched.phone && fieldErrors.phone)}
              aria-describedby={touched.phone && fieldErrors.phone ? `${baseId}-s-phone-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setPhone(next);
                if (fieldErrors.phone && next.trim()) {
                  setFieldErrors(prev => ({ ...prev, phone: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, phone: true }));
                const errs = validateStoreFields(name, address, phone);
                setFieldErrors(prev => ({ ...prev, phone: errs.phone }));
              }}
              data-cy="storePhoneInput"
            />
            {touched.phone && fieldErrors.phone && (
              <div id={`${baseId}-s-phone-err`} className="text-danger small mt-1">
                {fieldErrors.phone}
              </div>
            )}
          </div>

          {!editingStore && (
            <div>
              <Form.Label htmlFor={`${baseId}-s-manager`}>Assign Store Manager (optional)</Form.Label>
              <Form.Select
                id={`${baseId}-s-manager`}
                name="managerId"
                value={managerId}
                disabled={loadingManagers}
                onChange={e => setManagerId(e.target.value)}
                data-cy="storeManagerSelect"
              >
                <option value="">Leave unassigned</option>
                {availableManagers.map(m => (
                  <option key={m.id} value={m.id}>
                    {m.name} ({m.email})
                  </option>
                ))}
              </Form.Select>
              <div className="form-text">Only active, currently unassigned managers are listed.</div>
            </div>
          )}
        </Form>
      </NativeModalDialog>

      <TwoStepConfirmModal
        open={confirmDeactivate !== null}
        title="Confirm Store Deactivation"
        confirmLabel="Deactivate Store"
        confirmVariant="danger"
        destructive
        loading={confirmingDeactivate}
        dataCy="confirmDeactivateStoreDialog"
        message={
          confirmDeactivate && (
            <div className="d-flex flex-column gap-2">
              <p className="mb-0">
                <strong>{confirmDeactivate.store.name}</strong> currently has active staff assigned:
              </p>
              <ul className="mb-0 ps-3">
                <li>
                  <strong>{confirmDeactivate.activeManagers}</strong> active store manager(s)
                </li>
                <li>
                  <strong>{confirmDeactivate.activeCashiers}</strong> active cashier(s)
                </li>
              </ul>
              <p className="text-muted small mb-0">
                Deactivating the store will block all assigned staff from accessing POS and management endpoints until reactivated.
              </p>
            </div>
          )
        }
        onCancel={() => {
          if (!confirmingDeactivate) {
            setConfirmDeactivate(null);
          }
        }}
        onConfirm={() => void handleConfirmDeactivate()}
      />
    </div>
  );
};

export default StoresManagement;
