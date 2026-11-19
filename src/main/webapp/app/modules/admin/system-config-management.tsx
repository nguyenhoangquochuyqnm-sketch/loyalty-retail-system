import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Form, Spinner } from 'react-bootstrap';

import { faCogs, faPencilAlt, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import { SystemConfigItemResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';

import { getSystemConfigs, updateSystemConfig } from './admin-api';

interface ConfigMetadata {
  label: string;
  unit: string;
  description: string;
}

const CONFIG_METADATA: Record<string, ConfigMetadata> = {
  'voucher.lockTtlMinutes': {
    label: 'Voucher Checkout Lock TTL',
    unit: 'minutes',
    description: 'How long a voucher stays locked in PENDING_USE on a draft invoice before lazy release.',
  },
  'points.expiryMonths': {
    label: 'Earned Points Expiry Window',
    unit: 'months',
    description: 'Number of months after purchase before newly earned points expire.',
  },
  'invoice.draftTtlMinutes': {
    label: 'Draft Invoice Auto-Cancel TTL',
    unit: 'minutes',
    description: 'Duration before abandoned POS draft invoices are automatically cancelled and vouchers released.',
  },
  'report.maxRangeDays': {
    label: 'Maximum Report Date Range',
    unit: 'days',
    description: 'Maximum inclusive span in days permitted when querying analytics reports.',
  },
};

interface EditSystemConfigDialogProps {
  config: SystemConfigItemResponseDTO | null;
  onClose: () => void;
  onUpdated: (updated: SystemConfigItemResponseDTO) => Promise<void>;
}

const EditSystemConfigDialog = ({ config, onClose, onUpdated }: EditSystemConfigDialogProps) => {
  const baseId = useId();
  const [value, setValue] = useState('');
  const [valueError, setValueError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (config) {
      setValue(config.value);
      setValueError(null);
      setSubmitError(null);
    }
  }, [config]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const validatePositiveInt = (raw: string): string | null => {
    const trimmed = raw.trim();
    if (!trimmed) {
      return 'Value is required.';
    }
    const parsed = Number(trimmed);
    if (!Number.isInteger(parsed) || parsed <= 0) {
      return 'Value must be a positive whole number greater than 0.';
    }
    return null;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!config) {
      return;
    }
    const errMsg = validatePositiveInt(value);
    setValueError(errMsg);
    if (errMsg) {
      return;
    }

    setSaving(true);
    setSubmitError(null);
    try {
      const updated = await updateSystemConfig(config.key, { value: String(Number.parseInt(value.trim(), 10)) });
      await onUpdated(updated);
    } catch (err) {
      setSubmitError(parseBackendError(err, 'Unable to update configuration value.').message);
    } finally {
      setSaving(false);
    }
  };

  const meta = config ? CONFIG_METADATA[config.key] : undefined;
  const formId = `${baseId}-config-form`;

  return (
    <NativeModalDialog
      open={config !== null}
      title={config ? `Update ${meta?.label ?? config.key}` : 'Update Configuration'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="sm"
      dataCy="editSystemConfigDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="editConfigSubmitBtn">
            {saving ? 'Saving...' : 'Save Parameter'}
          </Button>
        </>
      }
    >
      {config && (
        <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
          {submitError && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="editConfigErrorAlert">
              {submitError}
            </Alert>
          )}
          <div className="small text-muted">
            Parameter key: <code>{config.key}</code>
          </div>
          <div>
            <Form.Label htmlFor={`${baseId}-sc-val`}>
              Value ({meta?.unit ?? 'integer'}) <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-sc-val`}
              name="value"
              type="number"
              min={1}
              step={1}
              required
              value={value}
              autoFocus
              aria-invalid={Boolean(valueError)}
              aria-describedby={`${baseId}-sc-help${valueError ? ` ${baseId}-sc-err` : ''}`}
              onChange={e => {
                const next = e.target.value;
                setValue(next);
                if (valueError && !validatePositiveInt(next)) {
                  setValueError(null);
                }
              }}
              onBlur={() => setValueError(validatePositiveInt(value))}
              data-cy="editConfigValueInput"
            />
            <div id={`${baseId}-sc-help`} className="form-text">
              {meta?.description ?? 'Positive whole number required.'} Changes apply only to future operations.
            </div>
            {valueError && (
              <div id={`${baseId}-sc-err`} className="text-danger small mt-1" data-cy="editConfigValidationError">
                {valueError}
              </div>
            )}
          </div>
        </Form>
      )}
    </NativeModalDialog>
  );
};

export const SystemConfigManagement = () => {
  const [configs, setConfigs] = useState<SystemConfigItemResponseDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);
  const [editingConfig, setEditingConfig] = useState<SystemConfigItemResponseDTO | null>(null);

  const loadConfigs = useCallback(async () => {
    setLoading(true);
    setPageError(null);
    try {
      const res = await getSystemConfigs();
      setConfigs(res.data);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load system configuration.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadConfigs();
  }, [loadConfigs]);

  const columns: ResponsiveColumn<SystemConfigItemResponseDTO>[] = [
    {
      key: 'key',
      header: 'Parameter Key',
      render(row) {
        const meta = CONFIG_METADATA[row.key];
        return (
          <div>
            <div className="fw-semibold">{meta?.label ?? row.key}</div>
            <code className="small text-muted">{row.key}</code>
          </div>
        );
      },
    },
    {
      key: 'description',
      header: 'Operational Scope',
      render(row) {
        const meta = CONFIG_METADATA[row.key];
        return <span className="small text-muted">{meta?.description ?? 'Runtime loyalty setting'}</span>;
      },
    },
    {
      key: 'value',
      header: 'Current Value',
      align: 'end',
      render(row) {
        const meta = CONFIG_METADATA[row.key];
        return (
          <Badge bg="primary" className="fs-6 fw-normal tabular-nums" data-cy={`configValue-${row.key}`}>
            {row.value} {meta?.unit ?? ''}
          </Badge>
        );
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render: row => (
        <Button
          variant="outline-secondary"
          size="sm"
          aria-label={`Edit ${row.key}`}
          onClick={() => setEditingConfig(row)}
          data-cy={`editConfigBtn-${row.key}`}
        >
          <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
          Edit
        </Button>
      ),
    },
  ];

  return (
    <div className="d-flex flex-column gap-3" data-cy="systemConfigPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">System Configuration</h1>
          <p className="text-muted mb-0">Adjust runtime loyalty TTLs, expiration windows, and reporting limits.</p>
        </div>
        <Button variant="outline-secondary" size="sm" onClick={() => void loadConfigs()} disabled={loading}>
          <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
          Refresh
        </Button>
      </div>

      <Alert variant="info" className="d-flex align-items-center gap-2 mb-0">
        <FontAwesomeIcon icon={faCogs} aria-hidden="true" />
        <span className="small">
          Configuration updates are audited and apply to <strong>future</strong> voucher locks, invoice drafts, earned point entries, and
          report queries only.
        </span>
      </Alert>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="configSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="configErrorAlert">
          {pageError}
        </Alert>
      )}

      <Card className="shadow-sm">
        <Card.Body>
          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading configuration parameters...</span>
            </div>
          ) : (
            <ResponsiveTable
              caption="Runtime System Configuration"
              columns={columns}
              rows={configs}
              getRowKey={row => row.key}
              emptyMessage="No system configuration entries found."
              dataCy="systemConfigTable"
            />
          )}
        </Card.Body>
      </Card>

      <EditSystemConfigDialog
        config={editingConfig}
        onClose={() => setEditingConfig(null)}
        onUpdated={async updated => {
          setEditingConfig(null);
          setSuccessNotice(`Updated "${updated.key}" to ${updated.value}.`);
          await loadConfigs();
        }}
      />
    </div>
  );
};

export default SystemConfigManagement;
