import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, InputGroup, Row, Spinner } from 'react-bootstrap';

import { faBuilding, faEye, faEyeSlash, faLock, faLockOpen, faPlus, faSearch, faSync, faTimes } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { StoreStatus } from 'app/shared/model/enumerations/store-status.model';
import { PaginationDTO, StoreListItemResponseDTO, StoreManagerResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime } from 'app/shared/util/format-utils';

import { assignStoreManager, createStoreManager, getStoreManagers, getStores, updateStoreManagerStatus } from './admin-api';

interface ManagerFieldErrors {
  name?: string;
  email?: string;
  password?: string;
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const validateManagerFields = (name: string, email: string, password: string): ManagerFieldErrors => {
  const errors: ManagerFieldErrors = {};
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

export const StoreManagersManagement = () => {
  const baseId = useId();

  const [searchInput, setSearchInput] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [unassignedFilter, setUnassignedFilter] = useState<'' | 'true' | 'false'>('');
  const [statusFilter, setStatusFilter] = useState<AccountStatus | ''>('');

  const [managers, setManagers] = useState<StoreManagerResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  // Create Manager modal state
  const [createOpen, setCreateOpen] = useState(false);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [selectedStoreId, setSelectedStoreId] = useState('');
  const [unassignedStores, setUnassignedStores] = useState<StoreListItemResponseDTO[]>([]);
  const [loadingStores, setLoadingStores] = useState(false);
  const [touched, setTouched] = useState<{ name?: boolean; email?: boolean; password?: boolean }>({});
  const [fieldErrors, setFieldErrors] = useState<ManagerFieldErrors>({});
  const [createError, setCreateError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);

  // Assign/Unassign Store modal state
  const [assignTarget, setAssignTarget] = useState<StoreManagerResponseDTO | null>(null);
  const [assignStoreId, setAssignStoreId] = useState('');
  const [assignError, setAssignError] = useState<string | null>(null);
  const [assigning, setAssigning] = useState(false);

  // Lock/Unlock busy state
  const [togglingId, setTogglingId] = useState<number | null>(null);

  const loadManagers = useCallback(
    async (q: string, unassigned: '' | 'true' | 'false', status: AccountStatus | '', page: number, size: number) => {
      setLoading(true);
      setPageError(null);
      try {
        const res = await getStoreManagers({
          q,
          unassigned: unassigned === '' ? undefined : unassigned === 'true',
          status,
          page,
          size,
        });
        setManagers(res.data);
        setPagination(res.pagination);
      } catch (err) {
        setPageError(parseBackendError(err, 'Unable to load store managers.').message);
      } finally {
        setLoading(false);
      }
    },
    [],
  );

  useEffect(() => {
    void loadManagers(appliedQuery, unassignedFilter, statusFilter, 1, pagination.size);
  }, [loadManagers, appliedQuery, unassignedFilter, statusFilter]);

  const fetchUnassignedStores = async () => {
    setLoadingStores(true);
    try {
      const res = await getStores({ hasManager: false, status: StoreStatus.ACTIVE, page: 1, size: 100 });
      setUnassignedStores(res.data);
    } catch {
      setUnassignedStores([]);
    } finally {
      setLoadingStores(false);
    }
  };

  const openCreateModal = () => {
    setName('');
    setEmail('');
    setPassword('');
    setShowPassword(false);
    setSelectedStoreId('');
    setTouched({});
    setFieldErrors({});
    setCreateError(null);
    setCreateOpen(true);
    void fetchUnassignedStores();
  };

  const closeCreateModal = () => {
    if (creating) {
      return;
    }
    setCreateOpen(false);
  };

  const handleCreateSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errors = validateManagerFields(name, email, password);
    setTouched({ name: true, email: true, password: true });
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setCreating(true);
    setCreateError(null);
    try {
      const created = await createStoreManager({
        name: name.trim(),
        email: email.trim(),
        password,
        storeId: selectedStoreId ? Number.parseInt(selectedStoreId, 10) : null,
      });
      setCreateOpen(false);
      setSuccessNotice(`Store Manager "${created.name}" created${created.store ? ` and assigned to ${created.store.name}` : ''}.`);
      await loadManagers(appliedQuery, unassignedFilter, statusFilter, pagination.page, pagination.size);
    } catch (err) {
      setCreateError(parseBackendError(err, 'Unable to create store manager.').message);
    } finally {
      setCreating(false);
    }
  };

  const openAssignModal = (manager: StoreManagerResponseDTO) => {
    setAssignTarget(manager);
    setAssignStoreId(manager.store ? String(manager.store.id) : '');
    setAssignError(null);
    void fetchUnassignedStores();
  };

  const closeAssignModal = () => {
    if (assigning) {
      return;
    }
    setAssignTarget(null);
  };

  const handleAssignSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!assignTarget) {
      return;
    }
    setAssigning(true);
    setAssignError(null);
    try {
      const nextStoreId = assignStoreId ? Number.parseInt(assignStoreId, 10) : null;
      const res = await assignStoreManager(assignTarget.id, { storeId: nextStoreId });
      setAssignTarget(null);
      setSuccessNotice(res.message);
      await loadManagers(appliedQuery, unassignedFilter, statusFilter, pagination.page, pagination.size);
    } catch (err) {
      setAssignError(parseBackendError(err, 'Unable to update store assignment.').message);
    } finally {
      setAssigning(false);
    }
  };

  const handleQuickUnassign = async (manager: StoreManagerResponseDTO) => {
    setTogglingId(manager.id);
    setPageError(null);
    try {
      const res = await assignStoreManager(manager.id, { storeId: null });
      setSuccessNotice(`${manager.name}: ${res.message}`);
      await loadManagers(appliedQuery, unassignedFilter, statusFilter, pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to unassign manager.').message);
    } finally {
      setTogglingId(null);
    }
  };

  const handleToggleStatus = async (manager: StoreManagerResponseDTO) => {
    const nextStatus = manager.status === AccountStatus.ACTIVE ? AccountStatus.LOCKED : AccountStatus.ACTIVE;
    setTogglingId(manager.id);
    setPageError(null);
    try {
      await updateStoreManagerStatus(manager.id, { status: nextStatus });
      setSuccessNotice(`Store Manager "${manager.name}" is now ${nextStatus}.`);
      await loadManagers(appliedQuery, unassignedFilter, statusFilter, pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to update manager status.').message);
    } finally {
      setTogglingId(null);
    }
  };

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setAppliedQuery(searchInput.trim());
  };

  const columns: ResponsiveColumn<StoreManagerResponseDTO>[] = [
    {
      key: 'name',
      header: 'Store Manager',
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
      key: 'store',
      header: 'Assigned Store',
      render: row =>
        row.store ? (
          <Badge bg="primary" className="fw-normal">
            {row.store.name}
          </Badge>
        ) : (
          <Badge bg="secondary">Unassigned</Badge>
        ),
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === AccountStatus.ACTIVE ? 'success' : 'danger'} data-cy={`managerStatus-${row.id}`}>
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
        const isBusy = togglingId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button
              variant="outline-primary"
              size="sm"
              disabled={isBusy}
              onClick={() => openAssignModal(row)}
              data-cy={`assignManagerStoreBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faBuilding} className="me-1" aria-hidden="true" />
              {row.store ? 'Change Store' : 'Assign Store'}
            </Button>
            {row.store && (
              <Button
                variant="outline-secondary"
                size="sm"
                disabled={isBusy}
                onClick={() => void handleQuickUnassign(row)}
                data-cy={`unassignManagerBtn-${row.id}`}
              >
                <FontAwesomeIcon icon={faTimes} className="me-1" aria-hidden="true" />
                Unassign
              </Button>
            )}
            <Button
              variant={isLocked ? 'outline-success' : 'outline-warning'}
              size="sm"
              disabled={isBusy}
              onClick={() => void handleToggleStatus(row)}
              data-cy={`toggleManagerStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={isLocked ? faLockOpen : faLock} className="me-1" aria-hidden="true" />
              {isBusy ? 'Updating...' : isLocked ? 'Unlock' : 'Lock'}
            </Button>
          </div>
        );
      },
    },
  ];

  const createFormId = `${baseId}-create-form`;
  const assignFormId = `${baseId}-assign-form`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="storeManagersManagementPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Store Manager Accounts</h1>
          <p className="text-muted mb-0">Provision store manager credentials, manage store assignments, and lock or unlock accounts.</p>
        </div>
        <div className="d-flex gap-2">
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => void loadManagers(appliedQuery, unassignedFilter, statusFilter, pagination.page, pagination.size)}
            disabled={loading}
          >
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          <Button variant="primary" size="sm" onClick={openCreateModal} data-cy="addStoreManagerBtn">
            <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
            Add Store Manager
          </Button>
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="managerSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="managerErrorAlert">
          {pageError}
        </Alert>
      )}

      <Card className="shadow-sm">
        <Card.Body>
          <search>
            <Form onSubmit={handleSearchSubmit}>
              <Row className="g-2 mb-3 align-items-end">
                <Col md={4}>
                  <Form.Label htmlFor={`${baseId}-q`}>Search Name or Email</Form.Label>
                  <InputGroup size="sm">
                    <Form.Control
                      id={`${baseId}-q`}
                      name="q"
                      type="search"
                      placeholder="Search manager..."
                      autoCorrect="off"
                      autoCapitalize="none"
                      spellCheck={false}
                      value={searchInput}
                      onChange={e => setSearchInput(e.target.value)}
                      data-cy="managerSearchInput"
                    />
                    <Button variant="outline-primary" type="submit" data-cy="managerSearchSubmitBtn">
                      <FontAwesomeIcon icon={faSearch} aria-hidden="true" />
                      <span className="visually-hidden">Search</span>
                    </Button>
                  </InputGroup>
                </Col>
                <Col sm={6} md={3}>
                  <Form.Label htmlFor={`${baseId}-unassigned`}>Assignment</Form.Label>
                  <Form.Select
                    id={`${baseId}-unassigned`}
                    size="sm"
                    value={unassignedFilter}
                    onChange={e => setUnassignedFilter(e.target.value as '' | 'true' | 'false')}
                    data-cy="managerUnassignedFilter"
                  >
                    <option value="">All managers</option>
                    <option value="true">Unassigned only</option>
                    <option value="false">Assigned only</option>
                  </Form.Select>
                </Col>
                <Col sm={6} md={3}>
                  <Form.Label htmlFor={`${baseId}-status`}>Status</Form.Label>
                  <Form.Select
                    id={`${baseId}-status`}
                    size="sm"
                    value={statusFilter}
                    onChange={e => setStatusFilter(e.target.value as AccountStatus | '')}
                    data-cy="managerStatusFilter"
                  >
                    <option value="">All statuses</option>
                    <option value={AccountStatus.ACTIVE}>ACTIVE</option>
                    <option value={AccountStatus.LOCKED}>LOCKED</option>
                  </Form.Select>
                </Col>
              </Row>
            </Form>
          </search>

          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading store managers...</span>
            </div>
          ) : (
            <>
              <ResponsiveTable
                caption="Store Manager Accounts"
                columns={columns}
                rows={managers}
                getRowKey={row => row.id}
                emptyMessage="No store managers found for the selected filters."
                dataCy="storeManagersTable"
              />
              <ApiPagination
                pagination={pagination}
                disabled={loading}
                onPageChange={nextPage => void loadManagers(appliedQuery, unassignedFilter, statusFilter, nextPage, pagination.size)}
                onSizeChange={nextSize => void loadManagers(appliedQuery, unassignedFilter, statusFilter, 1, nextSize)}
              />
            </>
          )}
        </Card.Body>
      </Card>

      <NativeModalDialog
        open={createOpen}
        title="Add New Store Manager"
        onClose={closeCreateModal}
        closedBy={creating ? 'none' : 'closerequest'}
        size="sm"
        dataCy="createManagerDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={closeCreateModal} disabled={creating}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" form={createFormId} disabled={creating} data-cy="createManagerSubmitBtn">
              {creating ? 'Creating...' : 'Create Manager'}
            </Button>
          </>
        }
      >
        <Form id={createFormId} onSubmit={e => void handleCreateSubmit(e)} noValidate className="d-flex flex-column gap-3">
          {createError && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="createManagerErrorAlert">
              {createError}
            </Alert>
          )}
          <div>
            <Form.Label htmlFor={`${baseId}-m-name`}>
              Full Name <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-m-name`}
              name="name"
              type="text"
              autoComplete="name"
              required
              minLength={2}
              maxLength={100}
              value={name}
              autoFocus
              aria-invalid={Boolean(touched.name && fieldErrors.name)}
              aria-describedby={touched.name && fieldErrors.name ? `${baseId}-m-name-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setName(next);
                if (fieldErrors.name && next.trim().length >= 2 && next.trim().length <= 100) {
                  setFieldErrors(prev => ({ ...prev, name: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, name: true }));
                const errs = validateManagerFields(name, email, password);
                setFieldErrors(prev => ({ ...prev, name: errs.name }));
              }}
              data-cy="createManagerNameInput"
            />
            {touched.name && fieldErrors.name && (
              <div id={`${baseId}-m-name-err`} className="text-danger small mt-1">
                {fieldErrors.name}
              </div>
            )}
          </div>

          <div>
            <Form.Label htmlFor={`${baseId}-m-email`}>
              Email <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-m-email`}
              name="email"
              type="email"
              autoComplete="email"
              autoCorrect="off"
              autoCapitalize="none"
              spellCheck={false}
              required
              value={email}
              aria-invalid={Boolean(touched.email && fieldErrors.email)}
              aria-describedby={touched.email && fieldErrors.email ? `${baseId}-m-email-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setEmail(next);
                if (fieldErrors.email && EMAIL_PATTERN.test(next.trim())) {
                  setFieldErrors(prev => ({ ...prev, email: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, email: true }));
                const errs = validateManagerFields(name, email, password);
                setFieldErrors(prev => ({ ...prev, email: errs.email }));
              }}
              data-cy="createManagerEmailInput"
            />
            {touched.email && fieldErrors.email && (
              <div id={`${baseId}-m-email-err`} className="text-danger small mt-1">
                {fieldErrors.email}
              </div>
            )}
          </div>

          <div>
            <Form.Label htmlFor={`${baseId}-m-password`}>
              Temporary Password <span aria-hidden="true">*</span>
            </Form.Label>
            <div className="input-group">
              <Form.Control
                id={`${baseId}-m-password`}
                name="password"
                type={showPassword ? 'text' : 'password'}
                autoComplete="new-password"
                required
                minLength={8}
                maxLength={100}
                value={password}
                aria-invalid={Boolean(touched.password && fieldErrors.password)}
                aria-describedby={`${baseId}-m-pw-help${touched.password && fieldErrors.password ? ` ${baseId}-m-pw-err` : ''}`}
                onChange={e => {
                  const next = e.target.value;
                  setPassword(next);
                  if (fieldErrors.password && next.length >= 8 && next.length <= 100) {
                    setFieldErrors(prev => ({ ...prev, password: undefined }));
                  }
                }}
                onBlur={() => {
                  setTouched(prev => ({ ...prev, password: true }));
                  const errs = validateManagerFields(name, email, password);
                  setFieldErrors(prev => ({ ...prev, password: errs.password }));
                }}
                data-cy="createManagerPasswordInput"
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
            <div id={`${baseId}-m-pw-help`} className="form-text">
              Minimum 8 characters. Credentials will be emailed to the manager.
            </div>
            {touched.password && fieldErrors.password && (
              <div id={`${baseId}-m-pw-err`} className="text-danger small mt-1">
                {fieldErrors.password}
              </div>
            )}
          </div>

          <div>
            <Form.Label htmlFor={`${baseId}-m-store`}>Assign Store (optional)</Form.Label>
            <Form.Select
              id={`${baseId}-m-store`}
              name="storeId"
              value={selectedStoreId}
              disabled={loadingStores}
              onChange={e => setSelectedStoreId(e.target.value)}
              data-cy="createManagerStoreSelect"
            >
              <option value="">Leave unassigned</option>
              {unassignedStores.map(store => (
                <option key={store.id} value={store.id}>
                  {store.name}
                </option>
              ))}
            </Form.Select>
            <div className="form-text">Only active stores without an active manager are available.</div>
          </div>
        </Form>
      </NativeModalDialog>

      <NativeModalDialog
        open={assignTarget !== null}
        title={assignTarget ? `Store Assignment: ${assignTarget.name}` : 'Assign Store'}
        onClose={closeAssignModal}
        closedBy={assigning ? 'none' : 'closerequest'}
        size="sm"
        dataCy="assignManagerStoreDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={closeAssignModal} disabled={assigning}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" form={assignFormId} disabled={assigning} data-cy="assignManagerStoreSubmitBtn">
              {assigning ? 'Saving...' : 'Save Assignment'}
            </Button>
          </>
        }
      >
        <Form id={assignFormId} onSubmit={e => void handleAssignSubmit(e)} className="d-flex flex-column gap-3">
          {assignError && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="assignManagerErrorAlert">
              {assignError}
            </Alert>
          )}
          <div>
            <Form.Label htmlFor={`${baseId}-a-store`}>Assigned Store</Form.Label>
            <Form.Select
              id={`${baseId}-a-store`}
              name="storeId"
              value={assignStoreId}
              disabled={loadingStores}
              autoFocus
              onChange={e => setAssignStoreId(e.target.value)}
              data-cy="assignStoreSelect"
            >
              <option value="">Unassigned (None)</option>
              {assignTarget?.store && !unassignedStores.some(s => s.id === assignTarget.store?.id) && (
                <option value={assignTarget.store.id}>{assignTarget.store.name} (Current)</option>
              )}
              {unassignedStores.map(store => (
                <option key={store.id} value={store.id}>
                  {store.name}
                </option>
              ))}
            </Form.Select>
          </div>
        </Form>
      </NativeModalDialog>
    </div>
  );
};

export default StoreManagersManagement;
