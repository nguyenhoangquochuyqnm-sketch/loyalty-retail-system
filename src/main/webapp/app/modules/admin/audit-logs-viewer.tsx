import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import { faEye, faRotateLeft, faSearch, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import { AuditLogResponseDTO, PaginationDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, isValidDateRange } from 'app/shared/util/format-utils';

import { AuditLogQueryParams, getAuditLogs } from './admin-api';

const isPlainRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === 'object' && value !== null && !Array.isArray(value);

const formatSnapshotValue = (value: unknown): string => {
  if (value === null || value === undefined) {
    return '— (none)';
  }
  if (typeof value === 'string') {
    return value;
  }
  return JSON.stringify(value, null, 2);
};

const formatInlineDiffCell = (value: unknown): string => {
  if (value === null || value === undefined) {
    return '—';
  }
  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  return JSON.stringify(value);
};

interface DiffEntry {
  field: string;
  oldVal: string;
  newVal: string;
}

const buildObjectDiff = (oldValue: unknown, newValue: unknown): DiffEntry[] => {
  if (!isPlainRecord(oldValue) || !isPlainRecord(newValue)) {
    return [];
  }
  const keys = Array.from(new Set([...Object.keys(oldValue), ...Object.keys(newValue)])).sort();
  return keys
    .filter(key => JSON.stringify(oldValue[key]) !== JSON.stringify(newValue[key]))
    .map(key => ({
      field: key,
      oldVal: formatInlineDiffCell(oldValue[key]),
      newVal: formatInlineDiffCell(newValue[key]),
    }));
};

interface AuditLogDetailDialogProps {
  log: AuditLogResponseDTO | null;
  onClose: () => void;
}

const AuditLogDetailDialog = ({ log, onClose }: AuditLogDetailDialogProps) => {
  const diffEntries = log ? buildObjectDiff(log.oldValue, log.newValue) : [];
  const diffColumns: ResponsiveColumn<DiffEntry>[] = [
    { key: 'field', header: 'Field', render: row => <code>{row.field}</code> },
    { key: 'oldVal', header: 'Previous Value', render: row => <code className="text-danger">{row.oldVal}</code> },
    { key: 'newVal', header: 'New Value', render: row => <code className="text-success">{row.newVal}</code> },
  ];

  return (
    <NativeModalDialog
      open={log !== null}
      title={log ? `Audit Log #${log.id} — ${log.action}` : 'Audit Log Snapshot'}
      onClose={onClose}
      closedBy="any"
      size="lg"
      dataCy="auditLogDetailDialog"
      footer={
        <Button variant="primary" type="button" onClick={onClose} autoFocus>
          Close
        </Button>
      }
    >
      {log && (
        <div className="d-flex flex-column gap-3">
          <Row className="g-2 small bg-light p-3 rounded border">
            <Col sm={6}>
              <div className="text-muted">Timestamp</div>
              <div className="fw-semibold tabular-nums">{formatBusinessDateTime(log.createdAt)}</div>
            </Col>
            <Col sm={6}>
              <div className="text-muted">Actor</div>
              <div className="fw-semibold">{log.actorName ? `${log.actorName} (#${log.actorId})` : 'System'}</div>
            </Col>
            <Col sm={6}>
              <div className="text-muted">Entity</div>
              <div className="fw-semibold">
                {log.entityType} #{log.entityId}
              </div>
            </Col>
            <Col sm={6}>
              <div className="text-muted">Reason</div>
              <div className="fw-semibold">{log.reason || '—'}</div>
            </Col>
          </Row>

          {diffEntries.length > 0 && (
            <div>
              <h3 className="h6 mb-2">Changed Fields</h3>
              <ResponsiveTable
                caption="Audit Log Changed Fields"
                columns={diffColumns}
                rows={diffEntries}
                getRowKey={row => row.field}
                dataCy="auditLogFieldDiffTable"
              />
            </div>
          )}

          <Row className="g-3">
            <Col md={6}>
              <div className="small fw-semibold text-muted mb-1">Previous Value (oldValue)</div>
              <pre
                className="p-2 rounded border bg-light small mb-0 overflow-auto"
                style={{ maxHeight: '240px' }}
                data-cy="auditOldValuePre"
              >
                {formatSnapshotValue(log.oldValue)}
              </pre>
            </Col>
            <Col md={6}>
              <div className="small fw-semibold text-muted mb-1">New Value (newValue)</div>
              <pre
                className="p-2 rounded border bg-light small mb-0 overflow-auto"
                style={{ maxHeight: '240px' }}
                data-cy="auditNewValuePre"
              >
                {formatSnapshotValue(log.newValue)}
              </pre>
            </Col>
          </Row>
        </div>
      )}
    </NativeModalDialog>
  );
};

export const AuditLogsViewer = () => {
  const baseId = useId();

  const [actorIdInput, setActorIdInput] = useState('');
  const [actionInput, setActionInput] = useState('');
  const [entityTypeInput, setEntityTypeInput] = useState('');
  const [entityIdInput, setEntityIdInput] = useState('');
  const [fromInput, setFromInput] = useState('');
  const [toInput, setToInput] = useState('');
  const [dateError, setDateError] = useState<string | null>(null);

  const [appliedFilters, setAppliedFilters] = useState<Omit<AuditLogQueryParams, 'page' | 'size'>>({});
  const [logs, setLogs] = useState<AuditLogResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [selectedLog, setSelectedLog] = useState<AuditLogResponseDTO | null>(null);

  const loadLogs = useCallback(async (filters: Omit<AuditLogQueryParams, 'page' | 'size'>, page: number, size: number) => {
    setLoading(true);
    setPageError(null);
    try {
      const res = await getAuditLogs({ ...filters, page, size });
      setLogs(res.data);
      setPagination(res.pagination);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load audit logs.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadLogs(appliedFilters, 1, pagination.size);
  }, [loadLogs, appliedFilters]);

  const handleFilterSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (fromInput && toInput && !isValidDateRange(fromInput, toInput)) {
      setDateError('Start date must not be after end date.');
      return;
    }
    setDateError(null);
    const parsedActorId = actorIdInput.trim() ? Number.parseInt(actorIdInput.trim(), 10) : undefined;
    const parsedEntityId = entityIdInput.trim() ? Number.parseInt(entityIdInput.trim(), 10) : undefined;
    setAppliedFilters({
      actorId: parsedActorId != null && !Number.isNaN(parsedActorId) ? parsedActorId : undefined,
      action: actionInput.trim() || undefined,
      entityType: entityTypeInput.trim() || undefined,
      entityId: parsedEntityId != null && !Number.isNaN(parsedEntityId) ? parsedEntityId : undefined,
      from: fromInput || undefined,
      to: toInput || undefined,
    });
  };

  const handleResetFilters = () => {
    setActorIdInput('');
    setActionInput('');
    setEntityTypeInput('');
    setEntityIdInput('');
    setFromInput('');
    setToInput('');
    setDateError(null);
    setAppliedFilters({});
  };

  const columns: ResponsiveColumn<AuditLogResponseDTO>[] = [
    {
      key: 'createdAt',
      header: 'Timestamp',
      render: row => (
        <div>
          <div className="tabular-nums small fw-semibold">{formatBusinessDateTime(row.createdAt)}</div>
          <div className="text-muted small">#{row.id}</div>
        </div>
      ),
    },
    {
      key: 'actor',
      header: 'Actor',
      render: row =>
        row.actorName ? (
          <div className="small">
            <div className="fw-semibold">{row.actorName}</div>
            <div className="text-muted">ID: {row.actorId}</div>
          </div>
        ) : (
          <span className="text-muted small">System</span>
        ),
    },
    {
      key: 'action',
      header: 'Action',
      render: row => (
        <Badge bg={row.action.includes('VIOLATION') ? 'danger' : 'secondary'} className="text-wrap">
          {row.action}
        </Badge>
      ),
    },
    {
      key: 'entity',
      header: 'Target Entity',
      render: row => (
        <div className="small">
          <code>{row.entityType}</code> <span className="text-muted">#{row.entityId}</span>
        </div>
      ),
    },
    {
      key: 'reason',
      header: 'Reason',
      render: row => <span className="small">{row.reason || '—'}</span>,
    },
    {
      key: 'snapshot',
      header: 'Details',
      align: 'end',
      render: row => (
        <Button
          variant="outline-primary"
          size="sm"
          aria-label={`Inspect audit log #${row.id}`}
          onClick={() => setSelectedLog(row)}
          data-cy={`inspectAuditLogBtn-${row.id}`}
        >
          <FontAwesomeIcon icon={faEye} className="me-1" aria-hidden="true" />
          Inspect
        </Button>
      ),
    },
  ];

  const actionListId = `${baseId}-actions-list`;
  const entityTypeListId = `${baseId}-entity-types-list`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="auditLogsPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Audit Logs</h1>
          <p className="text-muted mb-0">Immutable journal of administrative actions, status transitions, and security events.</p>
        </div>
        <Button
          variant="outline-secondary"
          size="sm"
          onClick={() => void loadLogs(appliedFilters, pagination.page, pagination.size)}
          disabled={loading}
        >
          <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
          Refresh
        </Button>
      </div>

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="auditLogsErrorAlert">
          {pageError}
        </Alert>
      )}

      <Card className="shadow-sm">
        <Card.Body>
          <search>
            <Form onSubmit={handleFilterSubmit} noValidate className="mb-3">
              <Row className="g-2 align-items-end">
                <Col sm={6} md={2}>
                  <Form.Label htmlFor={`${baseId}-actor`}>Actor ID</Form.Label>
                  <Form.Control
                    id={`${baseId}-actor`}
                    name="actorId"
                    type="number"
                    size="sm"
                    placeholder="Any"
                    value={actorIdInput}
                    onChange={e => setActorIdInput(e.target.value)}
                    data-cy="auditActorIdFilter"
                  />
                </Col>
                <Col sm={6} md={2}>
                  <Form.Label htmlFor={`${baseId}-action`}>Action</Form.Label>
                  <Form.Control
                    id={`${baseId}-action`}
                    name="action"
                    type="text"
                    size="sm"
                    list={actionListId}
                    placeholder="e.g. TIER_UPDATED"
                    autoCorrect="off"
                    autoCapitalize="none"
                    spellCheck={false}
                    value={actionInput}
                    onChange={e => setActionInput(e.target.value)}
                    data-cy="auditActionFilter"
                  />
                  <datalist id={actionListId}>
                    <option value="TIER_UPDATED" />
                    <option value="TIER_CREATED" />
                    <option value="SYSTEM_CONFIG_UPDATED" />
                    <option value="STORE_STATUS_UPDATED" />
                    <option value="CASHIER_STATUS_UPDATED" />
                    <option value="SECURITY_VIOLATION" />
                  </datalist>
                </Col>
                <Col sm={6} md={2}>
                  <Form.Label htmlFor={`${baseId}-etype`}>Entity Type</Form.Label>
                  <Form.Control
                    id={`${baseId}-etype`}
                    name="entityType"
                    type="text"
                    size="sm"
                    list={entityTypeListId}
                    placeholder="e.g. STORE"
                    autoCorrect="off"
                    autoCapitalize="none"
                    spellCheck={false}
                    value={entityTypeInput}
                    onChange={e => setEntityTypeInput(e.target.value)}
                    data-cy="auditEntityTypeFilter"
                  />
                  <datalist id={entityTypeListId}>
                    <option value="MEMBERSHIP_TIER" />
                    <option value="SYSTEM_CONFIG" />
                    <option value="STORE" />
                    <option value="USER_ACCOUNT" />
                    <option value="REWARD" />
                    <option value="VOUCHER" />
                    <option value="EARNING_RULE" />
                  </datalist>
                </Col>
                <Col sm={6} md={2}>
                  <Form.Label htmlFor={`${baseId}-eid`}>Entity ID</Form.Label>
                  <Form.Control
                    id={`${baseId}-eid`}
                    name="entityId"
                    type="number"
                    size="sm"
                    placeholder="Any"
                    value={entityIdInput}
                    onChange={e => setEntityIdInput(e.target.value)}
                    data-cy="auditEntityIdFilter"
                  />
                </Col>
                <Col sm={6} md={2}>
                  <Form.Label htmlFor={`${baseId}-from`}>From Date</Form.Label>
                  <Form.Control
                    id={`${baseId}-from`}
                    name="from"
                    type="date"
                    size="sm"
                    value={fromInput}
                    aria-invalid={Boolean(dateError)}
                    onChange={e => {
                      setFromInput(e.target.value);
                      if (dateError && isValidDateRange(e.target.value, toInput)) {
                        setDateError(null);
                      }
                    }}
                    data-cy="auditFromFilter"
                  />
                </Col>
                <Col sm={6} md={2}>
                  <Form.Label htmlFor={`${baseId}-to`}>To Date</Form.Label>
                  <Form.Control
                    id={`${baseId}-to`}
                    name="to"
                    type="date"
                    size="sm"
                    value={toInput}
                    aria-invalid={Boolean(dateError)}
                    onChange={e => {
                      setToInput(e.target.value);
                      if (dateError && isValidDateRange(fromInput, e.target.value)) {
                        setDateError(null);
                      }
                    }}
                    data-cy="auditToFilter"
                  />
                </Col>
              </Row>
              {dateError && (
                <div className="text-danger small mt-2" role="alert" data-cy="auditDateError">
                  {dateError}
                </div>
              )}
              <div className="d-flex gap-2 mt-2">
                <Button variant="primary" size="sm" type="submit" disabled={loading} data-cy="auditFilterSubmitBtn">
                  <FontAwesomeIcon icon={faSearch} className="me-1" aria-hidden="true" />
                  Filter Logs
                </Button>
                <Button variant="outline-secondary" size="sm" type="button" onClick={handleResetFilters} data-cy="auditFilterResetBtn">
                  <FontAwesomeIcon icon={faRotateLeft} className="me-1" aria-hidden="true" />
                  Reset
                </Button>
              </div>
            </Form>
          </search>

          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading audit logs...</span>
            </div>
          ) : (
            <>
              <ResponsiveTable
                caption="Audit Logs"
                columns={columns}
                rows={logs}
                getRowKey={row => row.id}
                emptyMessage="No audit log entries match the selected filters."
                dataCy="auditLogsTable"
              />
              <ApiPagination
                pagination={pagination}
                disabled={loading}
                onPageChange={nextPage => void loadLogs(appliedFilters, nextPage, pagination.size)}
                onSizeChange={nextSize => void loadLogs(appliedFilters, 1, nextSize)}
              />
            </>
          )}
        </Card.Body>
      </Card>

      <AuditLogDetailDialog log={selectedLog} onClose={() => setSelectedLog(null)} />
    </div>
  );
};

export default AuditLogsViewer;
