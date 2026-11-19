import React, { useCallback, useEffect, useId, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import { faCheckCircle, faPencilAlt, faPlus, faPowerOff, faSync, faTrash } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { MembershipTierResponseDTO, UpdateMembershipTierRequestDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatPoints, formatVnd } from 'app/shared/util/format-utils';

import {
  createMembershipTier,
  deleteMembershipTier,
  getMembershipTiers,
  updateMembershipTier,
  updateMembershipTierStatus,
} from './admin-api';

interface CreateTierErrors {
  name?: string;
  threshold?: string;
  pointMultiplier?: string;
  evaluationMonths?: string;
  benefits?: string;
  rankOrder?: string;
}

interface EditTierErrors {
  threshold?: string;
  pointMultiplier?: string;
  benefits?: string;
}

const isBaseTier = (tier: MembershipTierResponseDTO): boolean =>
  tier.rankOrder === 1 || tier.name.trim().toLowerCase() === 'silver' || tier.threshold === 0;

const validateCreateTier = (
  name: string,
  threshold: string,
  pointMultiplier: string,
  evaluationMonths: string,
  benefits: string,
  rankOrder: string,
): CreateTierErrors => {
  const errors: CreateTierErrors = {};
  if (!name.trim()) {
    errors.name = 'Tier name is required.';
  } else if (name.trim().length > 255) {
    errors.name = 'Tier name must not exceed 255 characters.';
  }
  const thresholdNum = Number(threshold);
  if (threshold.trim() === '' || Number.isNaN(thresholdNum) || thresholdNum < 0) {
    errors.threshold = 'Spending threshold must be 0 or greater.';
  }
  const multiplierNum = Number(pointMultiplier);
  if (!pointMultiplier.trim() || Number.isNaN(multiplierNum) || multiplierNum <= 0) {
    errors.pointMultiplier = 'Point multiplier must be greater than 0.';
  }
  const monthsNum = Number(evaluationMonths);
  if (!evaluationMonths.trim() || !Number.isInteger(monthsNum) || monthsNum <= 0) {
    errors.evaluationMonths = 'Evaluation period must be a positive whole number of months.';
  }
  if (!benefits.trim()) {
    errors.benefits = 'Benefits description is required.';
  }
  if (rankOrder.trim() !== '') {
    const rankNum = Number(rankOrder);
    if (!Number.isInteger(rankNum) || rankNum < 2) {
      errors.rankOrder = 'Rank order must be an integer of 2 or higher (rank 1 is reserved for the base tier).';
    }
  }
  return errors;
};

const validateEditTier = (threshold: string, pointMultiplier: string, benefits: string): EditTierErrors => {
  const errors: EditTierErrors = {};
  const thresholdNum = Number(threshold);
  if (threshold.trim() === '' || Number.isNaN(thresholdNum) || thresholdNum < 0) {
    errors.threshold = 'Spending threshold must be 0 or greater.';
  }
  const multiplierNum = Number(pointMultiplier);
  if (!pointMultiplier.trim() || Number.isNaN(multiplierNum) || multiplierNum <= 0) {
    errors.pointMultiplier = 'Point multiplier must be greater than 0.';
  }
  if (!benefits.trim()) {
    errors.benefits = 'Benefits description is required.';
  }
  return errors;
};

interface CreateTierDialogProps {
  open: boolean;
  onClose: () => void;
  onCreated: (tier: MembershipTierResponseDTO) => Promise<void>;
}

const CreateTierDialog = ({ open, onClose, onCreated }: CreateTierDialogProps) => {
  const baseId = useId();
  const [name, setName] = useState('');
  const [threshold, setThreshold] = useState('');
  const [pointMultiplier, setPointMultiplier] = useState('');
  const [evaluationMonths, setEvaluationMonths] = useState('12');
  const [benefits, setBenefits] = useState('');
  const [rankOrder, setRankOrder] = useState('');
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [fieldErrors, setFieldErrors] = useState<CreateTierErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open) {
      setName('');
      setThreshold('');
      setPointMultiplier('');
      setEvaluationMonths('12');
      setBenefits('');
      setRankOrder('');
      setTouched({});
      setFieldErrors({});
      setFormError(null);
    }
  }, [open]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const runValidation = () => validateCreateTier(name, threshold, pointMultiplier, evaluationMonths, benefits, rankOrder);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errs = runValidation();
    setTouched({ name: true, threshold: true, pointMultiplier: true, evaluationMonths: true, benefits: true, rankOrder: true });
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) {
      return;
    }

    setSaving(true);
    setFormError(null);
    try {
      const created = await createMembershipTier({
        name: name.trim(),
        threshold: Number(threshold),
        pointMultiplier: Number(pointMultiplier),
        evaluationMonths: Number.parseInt(evaluationMonths, 10),
        benefits: benefits.trim(),
        rankOrder: rankOrder.trim() ? Number.parseInt(rankOrder, 10) : null,
      });
      await onCreated(created);
    } catch (err) {
      setFormError(parseBackendError(err, 'Unable to create membership tier.').message);
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-create-tier-form`;

  return (
    <NativeModalDialog
      open={open}
      title="Add Membership Tier"
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="md"
      dataCy="createTierDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="createTierSubmitBtn">
            {saving ? 'Creating...' : 'Create Tier'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {formError && (
          <Alert variant="danger" className="mb-0" role="alert" data-cy="createTierErrorAlert">
            {formError}
          </Alert>
        )}
        <Row className="g-2">
          <Col sm={8}>
            <Form.Label htmlFor={`${baseId}-ct-name`}>
              Tier Name <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-ct-name`}
              name="name"
              type="text"
              required
              maxLength={255}
              placeholder="e.g. Platinum"
              value={name}
              autoFocus
              aria-invalid={Boolean(touched.name && fieldErrors.name)}
              aria-describedby={touched.name && fieldErrors.name ? `${baseId}-ct-name-err` : undefined}
              onChange={e => {
                const next = e.target.value;
                setName(next);
                if (fieldErrors.name && next.trim()) {
                  setFieldErrors(prev => ({ ...prev, name: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, name: true }));
                setFieldErrors(prev => ({ ...prev, name: runValidation().name }));
              }}
              data-cy="createTierNameInput"
            />
            {touched.name && fieldErrors.name && (
              <div id={`${baseId}-ct-name-err`} className="text-danger small mt-1">
                {fieldErrors.name}
              </div>
            )}
          </Col>
          <Col sm={4}>
            <Form.Label htmlFor={`${baseId}-ct-rank`}>Rank Order (optional)</Form.Label>
            <Form.Control
              id={`${baseId}-ct-rank`}
              name="rankOrder"
              type="number"
              min={2}
              step={1}
              placeholder="Auto"
              value={rankOrder}
              aria-invalid={Boolean(touched.rankOrder && fieldErrors.rankOrder)}
              aria-describedby={`${baseId}-ct-rank-help${touched.rankOrder && fieldErrors.rankOrder ? ` ${baseId}-ct-rank-err` : ''}`}
              onChange={e => {
                setRankOrder(e.target.value);
                if (fieldErrors.rankOrder) {
                  setFieldErrors(prev => ({ ...prev, rankOrder: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, rankOrder: true }));
                setFieldErrors(prev => ({ ...prev, rankOrder: runValidation().rankOrder }));
              }}
              data-cy="createTierRankInput"
            />
            <div id={`${baseId}-ct-rank-help`} className="form-text">
              Leave blank to derive from threshold.
            </div>
            {touched.rankOrder && fieldErrors.rankOrder && (
              <div id={`${baseId}-ct-rank-err`} className="text-danger small mt-1">
                {fieldErrors.rankOrder}
              </div>
            )}
          </Col>
        </Row>

        <Row className="g-2">
          <Col sm={4}>
            <Form.Label htmlFor={`${baseId}-ct-threshold`}>
              Threshold (VND) <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-ct-threshold`}
              name="threshold"
              type="number"
              min={0}
              step="any"
              required
              value={threshold}
              aria-invalid={Boolean(touched.threshold && fieldErrors.threshold)}
              aria-describedby={touched.threshold && fieldErrors.threshold ? `${baseId}-ct-thresh-err` : undefined}
              onChange={e => {
                setThreshold(e.target.value);
                if (fieldErrors.threshold && Number(e.target.value) >= 0) {
                  setFieldErrors(prev => ({ ...prev, threshold: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, threshold: true }));
                setFieldErrors(prev => ({ ...prev, threshold: runValidation().threshold }));
              }}
              data-cy="createTierThresholdInput"
            />
            {touched.threshold && fieldErrors.threshold && (
              <div id={`${baseId}-ct-thresh-err`} className="text-danger small mt-1">
                {fieldErrors.threshold}
              </div>
            )}
          </Col>
          <Col sm={4}>
            <Form.Label htmlFor={`${baseId}-ct-mult`}>
              Point Multiplier <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-ct-mult`}
              name="pointMultiplier"
              type="number"
              min={0.1}
              step="0.1"
              required
              value={pointMultiplier}
              aria-invalid={Boolean(touched.pointMultiplier && fieldErrors.pointMultiplier)}
              aria-describedby={touched.pointMultiplier && fieldErrors.pointMultiplier ? `${baseId}-ct-mult-err` : undefined}
              onChange={e => {
                setPointMultiplier(e.target.value);
                if (fieldErrors.pointMultiplier && Number(e.target.value) > 0) {
                  setFieldErrors(prev => ({ ...prev, pointMultiplier: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, pointMultiplier: true }));
                setFieldErrors(prev => ({ ...prev, pointMultiplier: runValidation().pointMultiplier }));
              }}
              data-cy="createTierMultiplierInput"
            />
            {touched.pointMultiplier && fieldErrors.pointMultiplier && (
              <div id={`${baseId}-ct-mult-err`} className="text-danger small mt-1">
                {fieldErrors.pointMultiplier}
              </div>
            )}
          </Col>
          <Col sm={4}>
            <Form.Label htmlFor={`${baseId}-ct-months`}>
              Eval Months <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-ct-months`}
              name="evaluationMonths"
              type="number"
              min={1}
              step={1}
              required
              value={evaluationMonths}
              aria-invalid={Boolean(touched.evaluationMonths && fieldErrors.evaluationMonths)}
              aria-describedby={touched.evaluationMonths && fieldErrors.evaluationMonths ? `${baseId}-ct-months-err` : undefined}
              onChange={e => {
                setEvaluationMonths(e.target.value);
                if (fieldErrors.evaluationMonths && Number(e.target.value) > 0) {
                  setFieldErrors(prev => ({ ...prev, evaluationMonths: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, evaluationMonths: true }));
                setFieldErrors(prev => ({ ...prev, evaluationMonths: runValidation().evaluationMonths }));
              }}
              data-cy="createTierMonthsInput"
            />
            {touched.evaluationMonths && fieldErrors.evaluationMonths && (
              <div id={`${baseId}-ct-months-err`} className="text-danger small mt-1">
                {fieldErrors.evaluationMonths}
              </div>
            )}
          </Col>
        </Row>

        <div>
          <Form.Label htmlFor={`${baseId}-ct-benefits`}>
            Benefits <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-ct-benefits`}
            name="benefits"
            as="textarea"
            rows={2}
            required
            placeholder="Describe member perks for this tier"
            value={benefits}
            aria-invalid={Boolean(touched.benefits && fieldErrors.benefits)}
            aria-describedby={touched.benefits && fieldErrors.benefits ? `${baseId}-ct-ben-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setBenefits(next);
              if (fieldErrors.benefits && next.trim()) {
                setFieldErrors(prev => ({ ...prev, benefits: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, benefits: true }));
              setFieldErrors(prev => ({ ...prev, benefits: runValidation().benefits }));
            }}
            data-cy="createTierBenefitsInput"
          />
          {touched.benefits && fieldErrors.benefits && (
            <div id={`${baseId}-ct-ben-err`} className="text-danger small mt-1">
              {fieldErrors.benefits}
            </div>
          )}
        </div>
      </Form>
    </NativeModalDialog>
  );
};

interface EditTierDialogProps {
  tier: MembershipTierResponseDTO | null;
  onClose: () => void;
  onReloadAfterConflict: () => Promise<void>;
  onConfirmationRequired: (tier: MembershipTierResponseDTO, payload: UpdateMembershipTierRequestDTO, affectedCount: number) => void;
  onUpdated: (updated: MembershipTierResponseDTO) => Promise<void>;
}

const EditTierDialog = ({ tier, onClose, onReloadAfterConflict, onConfirmationRequired, onUpdated }: EditTierDialogProps) => {
  const baseId = useId();
  const [threshold, setThreshold] = useState('');
  const [pointMultiplier, setPointMultiplier] = useState('');
  const [benefits, setBenefits] = useState('');
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [fieldErrors, setFieldErrors] = useState<EditTierErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [versionConflict, setVersionConflict] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (tier) {
      setThreshold(String(tier.threshold));
      setPointMultiplier(String(tier.pointMultiplier));
      setBenefits(tier.benefits ?? '');
      setTouched({});
      setFieldErrors({});
      setFormError(null);
      setVersionConflict(false);
    }
  }, [tier]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const runValidation = () => validateEditTier(threshold, pointMultiplier, benefits);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!tier) {
      return;
    }
    const errs = runValidation();
    setTouched({ threshold: true, pointMultiplier: true, benefits: true });
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) {
      return;
    }

    const payload: UpdateMembershipTierRequestDTO = {
      threshold: Number(threshold),
      pointMultiplier: Number(pointMultiplier),
      benefits: benefits.trim(),
      version: tier.version,
      confirm: false,
    };

    setSaving(true);
    setFormError(null);
    setVersionConflict(false);
    try {
      const updated = await updateMembershipTier(tier.id, payload);
      await onUpdated(updated);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to update membership tier.');
      if (parsed.status === 409 && parsed.code === 'CONFIRMATION_REQUIRED') {
        const rawCount = parsed.details[0]?.affectedCount;
        const affectedCount = typeof rawCount === 'number' ? rawCount : 0;
        onConfirmationRequired(tier, payload, affectedCount);
      } else {
        setFormError(parsed.message);
        if (parsed.status === 409 && parsed.code === 'VERSION_CONFLICT') {
          setVersionConflict(true);
        }
      }
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-edit-tier-form`;
  const baseTier = tier ? isBaseTier(tier) : false;

  return (
    <NativeModalDialog
      open={tier !== null}
      title={tier ? `Edit Tier: ${tier.name} (Rank #${tier.rankOrder})` : 'Edit Tier'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="md"
      dataCy="editTierDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          {versionConflict && (
            <Button variant="warning" type="button" onClick={() => void onReloadAfterConflict()} data-cy="reloadTierConflictBtn">
              Reload Tiers
            </Button>
          )}
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="editTierSubmitBtn">
            {saving ? 'Saving...' : 'Save Changes'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {formError && (
          <Alert variant="danger" className="mb-0" role="alert" data-cy="editTierErrorAlert">
            {formError}
          </Alert>
        )}
        <Row className="g-2">
          <Col sm={6}>
            <Form.Label htmlFor={`${baseId}-et-threshold`}>
              Threshold (VND) <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-et-threshold`}
              name="threshold"
              type="number"
              min={0}
              step="any"
              required
              readOnly={baseTier}
              value={threshold}
              autoFocus={!baseTier}
              aria-invalid={Boolean(touched.threshold && fieldErrors.threshold)}
              aria-describedby={`${baseId}-et-thresh-help${touched.threshold && fieldErrors.threshold ? ` ${baseId}-et-thresh-err` : ''}`}
              onChange={e => {
                setThreshold(e.target.value);
                if (fieldErrors.threshold && Number(e.target.value) >= 0) {
                  setFieldErrors(prev => ({ ...prev, threshold: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, threshold: true }));
                setFieldErrors(prev => ({ ...prev, threshold: runValidation().threshold }));
              }}
              data-cy="editTierThresholdInput"
            />
            <div id={`${baseId}-et-thresh-help`} className="form-text">
              {baseTier ? 'Base tier threshold must remain 0 VND.' : 'Thresholds must remain strictly increasing across ranks.'}
            </div>
            {touched.threshold && fieldErrors.threshold && (
              <div id={`${baseId}-et-thresh-err`} className="text-danger small mt-1">
                {fieldErrors.threshold}
              </div>
            )}
          </Col>
          <Col sm={6}>
            <Form.Label htmlFor={`${baseId}-et-mult`}>
              Point Multiplier <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-et-mult`}
              name="pointMultiplier"
              type="number"
              min={0.1}
              step="0.1"
              required
              value={pointMultiplier}
              autoFocus={baseTier}
              aria-invalid={Boolean(touched.pointMultiplier && fieldErrors.pointMultiplier)}
              aria-describedby={touched.pointMultiplier && fieldErrors.pointMultiplier ? `${baseId}-et-mult-err` : undefined}
              onChange={e => {
                setPointMultiplier(e.target.value);
                if (fieldErrors.pointMultiplier && Number(e.target.value) > 0) {
                  setFieldErrors(prev => ({ ...prev, pointMultiplier: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, pointMultiplier: true }));
                setFieldErrors(prev => ({ ...prev, pointMultiplier: runValidation().pointMultiplier }));
              }}
              data-cy="editTierMultiplierInput"
            />
            {touched.pointMultiplier && fieldErrors.pointMultiplier && (
              <div id={`${baseId}-et-mult-err`} className="text-danger small mt-1">
                {fieldErrors.pointMultiplier}
              </div>
            )}
          </Col>
        </Row>

        <div>
          <Form.Label htmlFor={`${baseId}-et-benefits`}>
            Benefits <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-et-benefits`}
            name="benefits"
            as="textarea"
            rows={2}
            required
            value={benefits}
            aria-invalid={Boolean(touched.benefits && fieldErrors.benefits)}
            aria-describedby={touched.benefits && fieldErrors.benefits ? `${baseId}-et-ben-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setBenefits(next);
              if (fieldErrors.benefits && next.trim()) {
                setFieldErrors(prev => ({ ...prev, benefits: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, benefits: true }));
              setFieldErrors(prev => ({ ...prev, benefits: runValidation().benefits }));
            }}
            data-cy="editTierBenefitsInput"
          />
          {touched.benefits && fieldErrors.benefits && (
            <div id={`${baseId}-et-ben-err`} className="text-danger small mt-1">
              {fieldErrors.benefits}
            </div>
          )}
        </div>
      </Form>
    </NativeModalDialog>
  );
};

export const MembershipTiersManagement = () => {
  const [tiers, setTiers] = useState<MembershipTierResponseDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [editingTier, setEditingTier] = useState<MembershipTierResponseDTO | null>(null);
  const [pendingConfirmUpdate, setPendingConfirmUpdate] = useState<{
    tier: MembershipTierResponseDTO;
    payload: UpdateMembershipTierRequestDTO;
    affectedCount: number;
  } | null>(null);
  const [confirmingUpdate, setConfirmingUpdate] = useState(false);

  const [togglingId, setTogglingId] = useState<number | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<MembershipTierResponseDTO | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [membersBlockedTarget, setMembersBlockedTarget] = useState<MembershipTierResponseDTO | null>(null);
  const [deactivatingInstead, setDeactivatingInstead] = useState(false);

  const loadTiers = useCallback(async () => {
    setLoading(true);
    setPageError(null);
    try {
      const res = await getMembershipTiers();
      setTiers(res.data);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load membership tiers.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadTiers();
  }, [loadTiers]);

  const handleConfirmTierUpdate = async () => {
    if (!pendingConfirmUpdate) {
      return;
    }
    const { tier, payload } = pendingConfirmUpdate;
    setConfirmingUpdate(true);
    try {
      const updated = await updateMembershipTier(tier.id, { ...payload, confirm: true });
      setPendingConfirmUpdate(null);
      setSuccessNotice(`Updated tier "${updated.name}" (${formatVnd(updated.threshold)}, ${updated.pointMultiplier}x).`);
      await loadTiers();
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to update membership tier.');
      setPendingConfirmUpdate(null);
      setPageError(parsed.message);
      if (parsed.status === 409 && parsed.code === 'VERSION_CONFLICT') {
        await loadTiers();
      }
    } finally {
      setConfirmingUpdate(false);
    }
  };

  const handleToggleStatus = async (tier: MembershipTierResponseDTO) => {
    const nextActive = !tier.isActive;
    setTogglingId(tier.id);
    setPageError(null);
    try {
      await updateMembershipTierStatus(tier.id, { isActive: nextActive });
      setSuccessNotice(`Tier "${tier.name}" is now ${nextActive ? 'ACTIVE' : 'INACTIVE'}.`);
      await loadTiers();
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to update tier status.').message);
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
      await deleteMembershipTier(target.id);
      setDeleteTarget(null);
      setSuccessNotice(`Deleted membership tier "${target.name}".`);
      await loadTiers();
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to delete membership tier.');
      if (parsed.status === 409 && parsed.code === 'HAS_MEMBERS') {
        setDeleteTarget(null);
        setMembersBlockedTarget(target);
      } else {
        setDeleteError(parsed.message);
      }
    } finally {
      setDeleting(false);
    }
  };

  const handleDeactivateInstead = async () => {
    if (!membersBlockedTarget) {
      return;
    }
    const target = membersBlockedTarget;
    setDeactivatingInstead(true);
    try {
      await updateMembershipTierStatus(target.id, { isActive: false });
      setMembersBlockedTarget(null);
      setSuccessNotice(`Tier "${target.name}" has been deactivated.`);
      await loadTiers();
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to deactivate tier.').message);
      setMembersBlockedTarget(null);
    } finally {
      setDeactivatingInstead(false);
    }
  };

  const columns: ResponsiveColumn<MembershipTierResponseDTO>[] = [
    {
      key: 'name',
      header: 'Tier & Rank',
      render(row) {
        const base = isBaseTier(row);
        return (
          <div>
            <div className="d-flex align-items-center gap-2 flex-wrap">
              <span className="fw-semibold">
                #{row.rankOrder} {row.name}
              </span>
              {base && (
                <Badge bg="info" text="dark">
                  Base Tier
                </Badge>
              )}
            </div>
            <div className="text-muted small">v{row.version}</div>
          </div>
        );
      },
    },
    {
      key: 'threshold',
      header: 'Spending Threshold',
      align: 'end',
      render: row => <span className="tabular-nums fw-semibold">{formatVnd(row.threshold)}</span>,
    },
    {
      key: 'multiplier',
      header: 'Multiplier',
      align: 'center',
      render: row => <Badge bg="primary">{row.pointMultiplier}x</Badge>,
    },
    {
      key: 'evaluation',
      header: 'Eval Period',
      align: 'center',
      render: row => <span className="tabular-nums">{row.evaluationMonths} mo</span>,
    },
    {
      key: 'benefits',
      header: 'Benefits',
      render: row => <span className="small">{row.benefits || '—'}</span>,
    },
    {
      key: 'members',
      header: 'Members',
      align: 'end',
      render: row => <span className="tabular-nums fw-semibold">{formatPoints(row.memberCount)}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.isActive ? 'success' : 'secondary'} data-cy={`tierStatus-${row.id}`}>
          {row.isActive ? 'ACTIVE' : 'INACTIVE'}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const base = isBaseTier(row);
        const isBusy = togglingId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button
              variant="outline-secondary"
              size="sm"
              aria-label={`Edit ${row.name}`}
              onClick={() => setEditingTier(row)}
              data-cy={`editTierBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button
              variant={row.isActive ? 'outline-warning' : 'outline-success'}
              size="sm"
              disabled={isBusy || base}
              aria-label={`${row.isActive ? 'Deactivate' : 'Activate'} ${row.name}`}
              title={base ? 'Base tier cannot be deactivated' : undefined}
              onClick={() => void handleToggleStatus(row)}
              data-cy={`toggleTierStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={row.isActive ? faPowerOff : faCheckCircle} className="me-1" aria-hidden="true" />
              {isBusy ? 'Updating...' : row.isActive ? 'Deactivate' : 'Activate'}
            </Button>
            <Button
              variant="outline-danger"
              size="sm"
              disabled={base}
              aria-label={`Delete ${row.name}`}
              title={base ? 'Base tier cannot be deleted' : undefined}
              onClick={() => {
                setDeleteError(null);
                setDeleteTarget(row);
              }}
              data-cy={`deleteTierBtn-${row.id}`}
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
    <div className="d-flex flex-column gap-3" data-cy="membershipTiersPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Membership Tiers</h1>
          <p className="text-muted mb-0">Configure spending thresholds, point multipliers, and member benefits across ranks.</p>
        </div>
        <div className="d-flex gap-2">
          <Button variant="outline-secondary" size="sm" onClick={() => void loadTiers()} disabled={loading}>
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          <Button variant="primary" size="sm" onClick={() => setCreateOpen(true)} data-cy="addTierBtn">
            <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
            Add Tier
          </Button>
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="tierSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="tierErrorAlert">
          {pageError}
        </Alert>
      )}

      <Card className="shadow-sm">
        <Card.Body>
          {loading ? (
            <div className="d-flex align-items-center justify-content-center py-5 gap-2">
              <Spinner animation="border" size="sm" role="status" />
              <span>Loading membership tiers...</span>
            </div>
          ) : (
            <ResponsiveTable
              caption="Membership Tiers Ordered by Rank"
              columns={columns}
              rows={tiers}
              getRowKey={row => row.id}
              emptyMessage="No membership tiers configured."
              dataCy="membershipTiersTable"
            />
          )}
        </Card.Body>
      </Card>

      <CreateTierDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={async created => {
          setCreateOpen(false);
          setSuccessNotice(`Created membership tier "${created.name}" at rank #${created.rankOrder}.`);
          await loadTiers();
        }}
      />

      <EditTierDialog
        tier={editingTier}
        onClose={() => setEditingTier(null)}
        onReloadAfterConflict={async () => {
          setEditingTier(null);
          await loadTiers();
        }}
        onConfirmationRequired={(tier, payload, affectedCount) => {
          setEditingTier(null);
          setPendingConfirmUpdate({ tier, payload, affectedCount });
        }}
        onUpdated={async updated => {
          setEditingTier(null);
          setSuccessNotice(`Updated membership tier "${updated.name}".`);
          await loadTiers();
        }}
      />

      <TwoStepConfirmModal
        open={pendingConfirmUpdate !== null}
        title="Confirm Membership Tier Update"
        confirmLabel="Apply Tier Update"
        confirmVariant="warning"
        destructive
        loading={confirmingUpdate}
        dataCy="confirmTierUpdateDialog"
        message={
          pendingConfirmUpdate && (
            <div className="d-flex flex-column gap-2">
              <p className="mb-0">
                Updating <strong>{pendingConfirmUpdate.tier.name}</strong> threshold to{' '}
                <strong>{formatVnd(pendingConfirmUpdate.payload.threshold)}</strong> would change the tier qualification of{' '}
                <strong>{pendingConfirmUpdate.affectedCount}</strong> member(s) at the next tier evaluation.
              </p>
              <p className="text-muted small mb-0">
                Existing balances remain untouched; members are re-evaluated after their next paid invoice or end-of-day evaluation job.
              </p>
            </div>
          )
        }
        onCancel={() => {
          if (!confirmingUpdate) {
            setPendingConfirmUpdate(null);
          }
        }}
        onConfirm={() => void handleConfirmTierUpdate()}
      />

      <TwoStepConfirmModal
        open={deleteTarget !== null}
        title="Delete Membership Tier"
        confirmLabel="Delete Tier"
        confirmVariant="danger"
        destructive
        loading={deleting}
        dataCy="deleteTierConfirmDialog"
        message={
          <div className="d-flex flex-column gap-2">
            {deleteError && <Alert variant="danger">{deleteError}</Alert>}
            <p className="mb-0">
              Are you sure you want to permanently delete <strong>{deleteTarget?.name}</strong>?
            </p>
            <p className="text-muted small mb-0">Tiers with assigned members or historical tier transitions cannot be deleted.</p>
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
        open={membersBlockedTarget !== null}
        title="Cannot Delete Tier With Members"
        onClose={() => {
          if (!deactivatingInstead) {
            setMembersBlockedTarget(null);
          }
        }}
        closedBy={deactivatingInstead ? 'none' : 'closerequest'}
        size="sm"
        dataCy="tierHasMembersDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={() => setMembersBlockedTarget(null)} disabled={deactivatingInstead}>
              Cancel
            </Button>
            <Button
              variant="warning"
              type="button"
              onClick={() => void handleDeactivateInstead()}
              disabled={deactivatingInstead || !membersBlockedTarget?.isActive}
              data-cy="deactivateTierInsteadBtn"
            >
              {deactivatingInstead ? 'Deactivating...' : 'Deactivate Tier Instead'}
            </Button>
          </>
        }
      >
        <p className="mb-2">
          <strong>{membersBlockedTarget?.name}</strong> currently has assigned members or historical tier records and cannot be deleted.
        </p>
        <p className="text-muted small mb-0">
          {membersBlockedTarget?.isActive === false
            ? 'This tier is already inactive.'
            : 'Deactivating prevents new upgrades to this tier while preserving member history.'}
        </p>
      </NativeModalDialog>
    </div>
  );
};

export default MembershipTiersManagement;
