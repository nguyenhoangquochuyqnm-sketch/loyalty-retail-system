import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import { faCheckCircle, faPencilAlt, faPlus, faPowerOff, faSync, faTrash } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { CategoryStatus } from 'app/shared/model/enumerations/category-status.model';
import { RuleStatus } from 'app/shared/model/enumerations/rule-status.model';
import { CategoryResponseDTO, EarningRuleResponseDTO, PaginationDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatPlainDate, formatVnd, isValidDateRange, isValidTimeWindow } from 'app/shared/util/format-utils';

import {
  createEarningRule,
  deleteEarningRule,
  getCategories,
  getEarningRules,
  updateEarningRule,
  updateEarningRuleStatus,
} from './admin-api';

interface RuleFieldErrors {
  name?: string;
  amountPerPoint?: string;
  timeWindow?: string;
  dateRange?: string;
}

const normalizeTimeValue = (val?: string | null): string => {
  if (!val) {
    return '';
  }
  return val.length >= 5 ? val.slice(0, 5) : val;
};

const validateRuleFields = (
  name: string,
  amountPerPoint: string,
  timeFrom: string,
  timeTo: string,
  validFrom: string,
  validTo: string,
): RuleFieldErrors => {
  const errors: RuleFieldErrors = {};
  if (!name.trim()) {
    errors.name = 'Rule name is required.';
  } else if (name.trim().length > 255) {
    errors.name = 'Rule name must not exceed 255 characters.';
  }
  const amount = Number(amountPerPoint);
  if (!amountPerPoint.trim() || Number.isNaN(amount) || amount <= 0) {
    errors.amountPerPoint = 'Amount per point must be greater than 0 VND.';
  }
  if (!isValidTimeWindow(timeFrom, timeTo)) {
    errors.timeWindow = 'Provide both start and end times with start strictly before end, or leave both blank for all day.';
  }
  if (!validFrom || !validTo) {
    errors.dateRange = 'Both valid-from and valid-to dates are required.';
  } else if (!isValidDateRange(validFrom, validTo)) {
    errors.dateRange = 'Start date must not be after end date.';
  }
  return errors;
};

export const EarningRulesManagement = () => {
  const baseId = useId();

  const [statusFilter, setStatusFilter] = useState<RuleStatus | ''>('');
  const [rules, setRules] = useState<EarningRuleResponseDTO[]>([]);
  const [categories, setCategories] = useState<CategoryResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  // Create / Edit modal state
  const [modalOpen, setModalOpen] = useState(false);
  const [editingRule, setEditingRule] = useState<EarningRuleResponseDTO | null>(null);
  const [name, setName] = useState('');
  const [amountPerPoint, setAmountPerPoint] = useState('10000');
  const [categoryId, setCategoryId] = useState('');
  const [timeFrom, setTimeFrom] = useState('');
  const [timeTo, setTimeTo] = useState('');
  const [validFrom, setValidFrom] = useState('');
  const [validTo, setValidTo] = useState('');
  const [touched, setTouched] = useState<{ name?: boolean; amountPerPoint?: boolean; timeWindow?: boolean; dateRange?: boolean }>({});
  const [fieldErrors, setFieldErrors] = useState<RuleFieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [versionConflict, setVersionConflict] = useState(false);
  const [saving, setSaving] = useState(false);

  // Status toggle & delete / HAS_HISTORY modal state
  const [togglingId, setTogglingId] = useState<number | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<EarningRuleResponseDTO | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [historyBlockedTarget, setHistoryBlockedTarget] = useState<EarningRuleResponseDTO | null>(null);
  const [deactivatingInstead, setDeactivatingInstead] = useState(false);

  const loadRules = useCallback(async (status: RuleStatus | '', page: number, size: number) => {
    setLoading(true);
    setPageError(null);
    try {
      const [rulesRes, catsRes] = await Promise.all([getEarningRules({ status, page, size }), getCategories()]);
      setRules(rulesRes.data);
      setPagination(rulesRes.pagination);
      setCategories(catsRes.data);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load earning rules.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadRules(statusFilter, 1, pagination.size);
  }, [loadRules, statusFilter]);

  const activeCategories = categories.filter(c => c.status === CategoryStatus.ACTIVE);

  const openCreateModal = () => {
    setEditingRule(null);
    setName('');
    setAmountPerPoint('10000');
    setCategoryId('');
    setTimeFrom('');
    setTimeTo('');
    setValidFrom('');
    setValidTo('');
    setTouched({});
    setFieldErrors({});
    setFormError(null);
    setVersionConflict(false);
    setModalOpen(true);
  };

  const openEditModal = (rule: EarningRuleResponseDTO) => {
    setEditingRule(rule);
    setName(rule.name);
    setAmountPerPoint(String(rule.amountPerPoint));
    setCategoryId(rule.categoryId != null ? String(rule.categoryId) : '');
    setTimeFrom(normalizeTimeValue(rule.timeFrom));
    setTimeTo(normalizeTimeValue(rule.timeTo));
    setValidFrom(rule.validFrom);
    setValidTo(rule.validTo);
    setTouched({});
    setFieldErrors({});
    setFormError(null);
    setVersionConflict(false);
    setModalOpen(true);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
    setTouched({ name: true, amountPerPoint: true, timeWindow: true, dateRange: true });
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) {
      return;
    }

    setSaving(true);
    setFormError(null);
    setVersionConflict(false);

    const basePayload = {
      name: name.trim(),
      amountPerPoint: Number(amountPerPoint),
      categoryId: categoryId ? Number.parseInt(categoryId, 10) : null,
      timeFrom: timeFrom.trim() || null,
      timeTo: timeTo.trim() || null,
      validFrom,
      validTo,
    };

    try {
      if (editingRule) {
        const updated = await updateEarningRule(editingRule.id, {
          ...basePayload,
          version: editingRule.version,
        });
        setModalOpen(false);
        setSuccessNotice(`Updated earning rule "${updated.name}".`);
      } else {
        const created = await createEarningRule(basePayload);
        setModalOpen(false);
        setSuccessNotice(`Created earning rule "${created.name}".`);
      }
      await loadRules(statusFilter, pagination.page, pagination.size);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to save earning rule.');
      setFormError(parsed.message);
      if (parsed.status === 409 && parsed.code === 'VERSION_CONFLICT') {
        setVersionConflict(true);
      }
    } finally {
      setSaving(false);
    }
  };

  const handleReloadAfterConflict = async () => {
    setModalOpen(false);
    await loadRules(statusFilter, pagination.page, pagination.size);
  };

  const handleToggleStatus = async (rule: EarningRuleResponseDTO) => {
    const nextStatus = rule.status === RuleStatus.ACTIVE ? RuleStatus.INACTIVE : RuleStatus.ACTIVE;
    setTogglingId(rule.id);
    setPageError(null);
    try {
      await updateEarningRuleStatus(rule.id, { status: nextStatus });
      setSuccessNotice(`Rule "${rule.name}" is now ${nextStatus}.`);
      await loadRules(statusFilter, pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to update rule status.').message);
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
      await deleteEarningRule(target.id);
      setDeleteTarget(null);
      setSuccessNotice(`Deleted earning rule "${target.name}".`);
      await loadRules(statusFilter, pagination.page, pagination.size);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to delete earning rule.');
      if (parsed.status === 409 && parsed.code === 'HAS_HISTORY') {
        setDeleteTarget(null);
        setHistoryBlockedTarget(target);
      } else {
        setDeleteError(parsed.message);
      }
    } finally {
      setDeleting(false);
    }
  };

  const handleDeactivateInstead = async () => {
    if (!historyBlockedTarget) {
      return;
    }
    const target = historyBlockedTarget;
    setDeactivatingInstead(true);
    try {
      await updateEarningRuleStatus(target.id, { status: RuleStatus.INACTIVE });
      setHistoryBlockedTarget(null);
      setSuccessNotice(`Rule "${target.name}" has been deactivated.`);
      await loadRules(statusFilter, pagination.page, pagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to deactivate rule.').message);
      setHistoryBlockedTarget(null);
    } finally {
      setDeactivatingInstead(false);
    }
  };

  const columns: ResponsiveColumn<EarningRuleResponseDTO>[] = [
    {
      key: 'name',
      header: 'Rule',
      render: row => (
        <div>
          <div className="fw-semibold">{row.name}</div>
          <div className="text-muted small">v{row.version}</div>
        </div>
      ),
    },
    {
      key: 'ratio',
      header: 'Earn Rate',
      render: row => <span className="tabular-nums">1 pt / {formatVnd(row.amountPerPoint)}</span>,
    },
    {
      key: 'scope',
      header: 'Category Scope',
      render: row =>
        row.categoryName ? (
          <Badge bg="info">{row.categoryName}</Badge>
        ) : (
          <Badge bg="light" text="dark">
            Whole Invoice
          </Badge>
        ),
    },
    {
      key: 'schedule',
      header: 'Date & Time Window',
      render: row => (
        <div className="small tabular-nums">
          <div>
            {formatPlainDate(row.validFrom)} &ndash; {formatPlainDate(row.validTo)}
          </div>
          <div className="text-muted">
            {row.timeFrom && row.timeTo ? `${normalizeTimeValue(row.timeFrom)} – ${normalizeTimeValue(row.timeTo)}` : 'All day'}
          </div>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === RuleStatus.ACTIVE ? 'success' : 'secondary'} data-cy={`ruleStatus-${row.id}`}>
          {row.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const isActive = row.status === RuleStatus.ACTIVE;
        const isBusy = togglingId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button variant="outline-secondary" size="sm" onClick={() => openEditModal(row)} data-cy={`editRuleBtn-${row.id}`}>
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button
              variant={isActive ? 'outline-warning' : 'outline-success'}
              size="sm"
              disabled={isBusy}
              onClick={() => void handleToggleStatus(row)}
              data-cy={`toggleRuleStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={isActive ? faPowerOff : faCheckCircle} className="me-1" aria-hidden="true" />
              {isBusy ? 'Updating...' : isActive ? 'Deactivate' : 'Activate'}
            </Button>
            <Button
              variant="outline-danger"
              size="sm"
              onClick={() => {
                setDeleteError(null);
                setDeleteTarget(row);
              }}
              data-cy={`deleteRuleBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faTrash} className="me-1" aria-hidden="true" />
              Delete
            </Button>
          </div>
        );
      },
    },
  ];

  const formId = `${baseId}-rule-form`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="earningRulesManagementPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Earning Rules Engine</h1>
          <p className="text-muted mb-0">Configure point accrual ratios, category scopes, and promotional schedules.</p>
        </div>
        <div className="d-flex gap-2">
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => void loadRules(statusFilter, pagination.page, pagination.size)}
            disabled={loading}
          >
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          <Button variant="primary" size="sm" onClick={openCreateModal} data-cy="addRuleBtn">
            <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
            Create Rule
          </Button>
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="ruleSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="ruleErrorAlert">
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
                  onChange={e => setStatusFilter(e.target.value as RuleStatus | '')}
                  data-cy="ruleStatusFilter"
                >
                  <option value="">All rules</option>
                  <option value={RuleStatus.ACTIVE}>ACTIVE</option>
                  <option value={RuleStatus.INACTIVE}>INACTIVE</option>
                </Form.Select>
              </Col>
            </Row>
          </search>

          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading earning rules...</span>
            </div>
          ) : (
            <>
              <ResponsiveTable
                caption="Earning Rules"
                columns={columns}
                rows={rules}
                getRowKey={row => row.id}
                emptyMessage="No earning rules configured."
                dataCy="earningRulesTable"
              />
              <ApiPagination
                pagination={pagination}
                disabled={loading}
                onPageChange={nextPage => void loadRules(statusFilter, nextPage, pagination.size)}
                onSizeChange={nextSize => void loadRules(statusFilter, 1, nextSize)}
              />
            </>
          )}
        </Card.Body>
      </Card>

      <NativeModalDialog
        open={modalOpen}
        title={editingRule ? `Edit Rule: ${editingRule.name}` : 'Create Earning Rule'}
        onClose={() => {
          if (!saving) {
            setModalOpen(false);
          }
        }}
        closedBy={saving ? 'none' : 'closerequest'}
        size="md"
        dataCy="ruleFormDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancel
            </Button>
            {versionConflict && (
              <Button variant="warning" type="button" onClick={() => void handleReloadAfterConflict()} data-cy="reloadRuleConflictBtn">
                Reload Rules
              </Button>
            )}
            <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="ruleFormSubmitBtn">
              {saving ? 'Saving...' : editingRule ? 'Save Rule' : 'Create Rule'}
            </Button>
          </>
        }
      >
        <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
          {formError && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="ruleFormErrorAlert">
              {formError}
            </Alert>
          )}
          <div>
            <Form.Label htmlFor={`${baseId}-r-name`}>
              Rule Name <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-r-name`}
              name="name"
              type="text"
              required
              maxLength={255}
              value={name}
              autoFocus
              aria-invalid={Boolean(touched.name && fieldErrors.name)}
              aria-describedby={touched.name && fieldErrors.name ? `${baseId}-r-name-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setName(next);
                if (fieldErrors.name && next.trim()) {
                  setFieldErrors(prev => ({ ...prev, name: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, name: true }));
                const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
                setFieldErrors(prev => ({ ...prev, name: errs.name }));
              }}
              data-cy="ruleNameInput"
            />
            {touched.name && fieldErrors.name && (
              <div id={`${baseId}-r-name-err`} className="text-danger small mt-1">
                {fieldErrors.name}
              </div>
            )}
          </div>

          <Row className="g-2">
            <Col sm={6}>
              <Form.Label htmlFor={`${baseId}-r-ratio`}>
                VND per 1 Point <span aria-hidden="true">*</span>
              </Form.Label>
              <Form.Control
                id={`${baseId}-r-ratio`}
                name="amountPerPoint"
                type="number"
                min={1}
                step="any"
                required
                value={amountPerPoint}
                aria-invalid={Boolean(touched.amountPerPoint && fieldErrors.amountPerPoint)}
                aria-describedby={`${baseId}-r-ratio-help${touched.amountPerPoint && fieldErrors.amountPerPoint ? ` ${baseId}-r-ratio-err` : ''}`}
                onChange={e => {
                  const next = e.target.value;
                  setAmountPerPoint(next);
                  if (fieldErrors.amountPerPoint && Number(next) > 0) {
                    setFieldErrors(prev => ({ ...prev, amountPerPoint: undefined }));
                  }
                }}
                onBlur={() => {
                  setTouched(prev => ({ ...prev, amountPerPoint: true }));
                  const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
                  setFieldErrors(prev => ({ ...prev, amountPerPoint: errs.amountPerPoint }));
                }}
                data-cy="ruleAmountInput"
              />
              <div id={`${baseId}-r-ratio-help`} className="form-text">
                Example: 10000 = 1 point per 10,000 VND.
              </div>
              {touched.amountPerPoint && fieldErrors.amountPerPoint && (
                <div id={`${baseId}-r-ratio-err`} className="text-danger small mt-1">
                  {fieldErrors.amountPerPoint}
                </div>
              )}
            </Col>
            <Col sm={6}>
              <Form.Label htmlFor={`${baseId}-r-cat`}>Category Scope</Form.Label>
              <Form.Select
                id={`${baseId}-r-cat`}
                name="categoryId"
                value={categoryId}
                onChange={e => setCategoryId(e.target.value)}
                data-cy="ruleCategorySelect"
              >
                <option value="">Whole Invoice (All Categories)</option>
                {activeCategories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </Form.Select>
            </Col>
          </Row>

          <Row className="g-2">
            <Col sm={6}>
              <Form.Label htmlFor={`${baseId}-r-vfrom`}>
                Valid From <span aria-hidden="true">*</span>
              </Form.Label>
              <Form.Control
                id={`${baseId}-r-vfrom`}
                name="validFrom"
                type="date"
                required
                value={validFrom}
                aria-invalid={Boolean(touched.dateRange && fieldErrors.dateRange)}
                onChange={e => {
                  const next = e.target.value;
                  setValidFrom(next);
                  if (fieldErrors.dateRange && next && validTo && isValidDateRange(next, validTo)) {
                    setFieldErrors(prev => ({ ...prev, dateRange: undefined }));
                  }
                }}
                onBlur={() => {
                  setTouched(prev => ({ ...prev, dateRange: true }));
                  const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
                  setFieldErrors(prev => ({ ...prev, dateRange: errs.dateRange }));
                }}
                data-cy="ruleValidFromInput"
              />
            </Col>
            <Col sm={6}>
              <Form.Label htmlFor={`${baseId}-r-vto`}>
                Valid To <span aria-hidden="true">*</span>
              </Form.Label>
              <Form.Control
                id={`${baseId}-r-vto`}
                name="validTo"
                type="date"
                required
                value={validTo}
                aria-invalid={Boolean(touched.dateRange && fieldErrors.dateRange)}
                onChange={e => {
                  const next = e.target.value;
                  setValidTo(next);
                  if (fieldErrors.dateRange && validFrom && next && isValidDateRange(validFrom, next)) {
                    setFieldErrors(prev => ({ ...prev, dateRange: undefined }));
                  }
                }}
                onBlur={() => {
                  setTouched(prev => ({ ...prev, dateRange: true }));
                  const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
                  setFieldErrors(prev => ({ ...prev, dateRange: errs.dateRange }));
                }}
                data-cy="ruleValidToInput"
              />
            </Col>
            {touched.dateRange && fieldErrors.dateRange && <div className="text-danger small mt-1">{fieldErrors.dateRange}</div>}
          </Row>

          <Row className="g-2">
            <Col sm={6}>
              <Form.Label htmlFor={`${baseId}-r-tfrom`}>Daily Time From (optional)</Form.Label>
              <Form.Control
                id={`${baseId}-r-tfrom`}
                name="timeFrom"
                type="time"
                value={timeFrom}
                aria-invalid={Boolean(touched.timeWindow && fieldErrors.timeWindow)}
                onChange={e => {
                  const next = e.target.value;
                  setTimeFrom(next);
                  if (fieldErrors.timeWindow && isValidTimeWindow(next, timeTo)) {
                    setFieldErrors(prev => ({ ...prev, timeWindow: undefined }));
                  }
                }}
                onBlur={() => {
                  setTouched(prev => ({ ...prev, timeWindow: true }));
                  const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
                  setFieldErrors(prev => ({ ...prev, timeWindow: errs.timeWindow }));
                }}
                data-cy="ruleTimeFromInput"
              />
            </Col>
            <Col sm={6}>
              <Form.Label htmlFor={`${baseId}-r-tto`}>Daily Time To (optional)</Form.Label>
              <Form.Control
                id={`${baseId}-r-tto`}
                name="timeTo"
                type="time"
                value={timeTo}
                aria-invalid={Boolean(touched.timeWindow && fieldErrors.timeWindow)}
                onChange={e => {
                  const next = e.target.value;
                  setTimeTo(next);
                  if (fieldErrors.timeWindow && isValidTimeWindow(timeFrom, next)) {
                    setFieldErrors(prev => ({ ...prev, timeWindow: undefined }));
                  }
                }}
                onBlur={() => {
                  setTouched(prev => ({ ...prev, timeWindow: true }));
                  const errs = validateRuleFields(name, amountPerPoint, timeFrom, timeTo, validFrom, validTo);
                  setFieldErrors(prev => ({ ...prev, timeWindow: errs.timeWindow }));
                }}
                data-cy="ruleTimeToInput"
              />
            </Col>
            <div className="form-text">Leave both times blank for an all-day rule (Asia/Ho_Chi_Minh).</div>
            {touched.timeWindow && fieldErrors.timeWindow && <div className="text-danger small mt-1">{fieldErrors.timeWindow}</div>}
          </Row>
        </Form>
      </NativeModalDialog>

      <TwoStepConfirmModal
        open={deleteTarget !== null}
        title="Delete Earning Rule"
        confirmLabel="Delete Rule"
        confirmVariant="danger"
        destructive
        loading={deleting}
        dataCy="deleteRuleConfirmDialog"
        message={
          <div className="d-flex flex-column gap-2">
            {deleteError && <Alert variant="danger">{deleteError}</Alert>}
            <p className="mb-0">
              Are you sure you want to permanently delete <strong>{deleteTarget?.name}</strong>?
            </p>
            <p className="text-muted small mb-0">Rules referenced by past paid invoices cannot be deleted.</p>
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
        title="Cannot Delete Rule With History"
        onClose={() => {
          if (!deactivatingInstead) {
            setHistoryBlockedTarget(null);
          }
        }}
        closedBy={deactivatingInstead ? 'none' : 'closerequest'}
        size="sm"
        dataCy="ruleHistoryBlockedDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={() => setHistoryBlockedTarget(null)} disabled={deactivatingInstead}>
              Cancel
            </Button>
            <Button
              variant="warning"
              type="button"
              onClick={() => void handleDeactivateInstead()}
              disabled={deactivatingInstead || historyBlockedTarget?.status === RuleStatus.INACTIVE}
              data-cy="deactivateRuleInsteadBtn"
            >
              {deactivatingInstead ? 'Deactivating...' : 'Deactivate Rule Instead'}
            </Button>
          </>
        }
      >
        <p className="mb-2">
          <strong>{historyBlockedTarget?.name}</strong> has already been applied to past invoices and cannot be permanently deleted.
        </p>
        <p className="text-muted small mb-0">
          {historyBlockedTarget?.status === RuleStatus.INACTIVE
            ? 'This rule is already inactive.'
            : 'Deactivating this rule stops future point accrual while preserving historical invoice rule hits.'}
        </p>
      </NativeModalDialog>
    </div>
  );
};

export default EarningRulesManagement;
