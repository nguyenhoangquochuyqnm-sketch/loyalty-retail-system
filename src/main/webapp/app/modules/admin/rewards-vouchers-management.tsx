import React, { useCallback, useEffect, useId, useRef, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import {
  faBan,
  faBoxesStacked,
  faCheckCircle,
  faPencilAlt,
  faPlus,
  faPowerOff,
  faSearch,
  faSync,
  faTicket,
  faTrash,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';
import { PaginationDTO, RewardResponseDTO, VoucherResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatDiscountLabel, formatPoints, formatVnd } from 'app/shared/util/format-utils';

import {
  cancelVoucher,
  createReward,
  deleteReward,
  getRewards,
  getVouchers,
  updateReward,
  updateRewardStatus,
  updateRewardStock,
} from './admin-api';

type RewardsTab = 'REWARDS' | 'VOUCHERS';

interface RewardFieldErrors {
  name?: string;
  discountValue?: string;
  minInvoiceAmount?: string;
  pointsRequired?: string;
  stockQuantity?: string;
  validityDays?: string;
}

const validateRewardFields = (
  isEdit: boolean,
  name: string,
  discountType: DiscountType,
  discountValue: string,
  minInvoiceAmount: string,
  pointsRequired: string,
  stockQuantity: string,
  validityDays: string,
): RewardFieldErrors => {
  const errors: RewardFieldErrors = {};
  if (!name.trim()) {
    errors.name = 'Reward name is required.';
  } else if (name.trim().length > 255) {
    errors.name = 'Reward name must not exceed 255 characters.';
  }

  const discountNum = Number(discountValue);
  if (!discountValue.trim() || Number.isNaN(discountNum) || discountNum <= 0) {
    errors.discountValue = 'Discount value must be greater than 0.';
  } else if (discountType === DiscountType.PERCENT && discountNum > 100) {
    errors.discountValue = 'Percentage discount cannot exceed 100%.';
  }

  const minInvNum = minInvoiceAmount.trim() === '' ? 0 : Number(minInvoiceAmount);
  if (Number.isNaN(minInvNum) || minInvNum < 0) {
    errors.minInvoiceAmount = 'Minimum invoice amount must be 0 or greater.';
  }

  const ptsNum = Number(pointsRequired);
  if (!pointsRequired.trim() || !Number.isInteger(ptsNum) || ptsNum <= 0) {
    errors.pointsRequired = 'Points required must be a positive whole number.';
  }

  if (!isEdit) {
    const stockNum = Number(stockQuantity);
    if (stockQuantity.trim() === '' || !Number.isInteger(stockNum) || stockNum < 0) {
      errors.stockQuantity = 'Initial stock must be 0 or a positive whole number.';
    }
  }

  const daysNum = Number(validityDays);
  if (!validityDays.trim() || !Number.isInteger(daysNum) || daysNum <= 0) {
    errors.validityDays = 'Validity days must be a positive whole number.';
  }

  return errors;
};

const getVoucherBadge = (status: VoucherStatus): { bg: string; label: string } => {
  switch (status) {
    case VoucherStatus.ACTIVE:
      return { bg: 'success', label: 'ACTIVE' };
    case VoucherStatus.PENDING_USE:
      return { bg: 'warning', label: 'PENDING_USE' };
    case VoucherStatus.USED:
      return { bg: 'primary', label: 'USED' };
    case VoucherStatus.EXPIRED:
      return { bg: 'secondary', label: 'EXPIRED' };
    case VoucherStatus.CANCELLED:
      return { bg: 'danger', label: 'CANCELLED' };
    default:
      return { bg: 'secondary', label: status };
  }
};

interface RewardFormDialogProps {
  open: boolean;
  editingReward: RewardResponseDTO | null;
  onClose: () => void;
  onReloadAfterConflict: () => Promise<void>;
  onSaved: (message: string) => Promise<void>;
}

const RewardFormDialog = ({ open, editingReward, onClose, onReloadAfterConflict, onSaved }: RewardFormDialogProps) => {
  const baseId = useId();
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [discountType, setDiscountType] = useState<DiscountType>(DiscountType.FIXED);
  const [discountValue, setDiscountValue] = useState('');
  const [minInvoiceAmount, setMinInvoiceAmount] = useState('0');
  const [pointsRequired, setPointsRequired] = useState('');
  const [stockQuantity, setStockQuantity] = useState('50');
  const [validityDays, setValidityDays] = useState('30');
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [fieldErrors, setFieldErrors] = useState<RewardFieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [versionConflict, setVersionConflict] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open) {
      if (editingReward) {
        setName(editingReward.name);
        setDescription(editingReward.description ?? '');
        setDiscountType(editingReward.discountType);
        setDiscountValue(String(editingReward.discountValue));
        setMinInvoiceAmount(String(editingReward.minInvoiceAmount ?? 0));
        setPointsRequired(String(editingReward.pointsRequired));
        setStockQuantity(String(editingReward.stockQuantity));
        setValidityDays(String(editingReward.validityDays));
      } else {
        setName('');
        setDescription('');
        setDiscountType(DiscountType.FIXED);
        setDiscountValue('');
        setMinInvoiceAmount('0');
        setPointsRequired('');
        setStockQuantity('50');
        setValidityDays('30');
      }
      setTouched({});
      setFieldErrors({});
      setFormError(null);
      setVersionConflict(false);
    }
  }, [open, editingReward]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const runValidation = () =>
    validateRewardFields(
      editingReward !== null,
      name,
      discountType,
      discountValue,
      minInvoiceAmount,
      pointsRequired,
      stockQuantity,
      validityDays,
    );

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errs = runValidation();
    setTouched({
      name: true,
      discountValue: true,
      minInvoiceAmount: true,
      pointsRequired: true,
      stockQuantity: true,
      validityDays: true,
    });
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) {
      return;
    }

    setSaving(true);
    setFormError(null);
    setVersionConflict(false);

    const common = {
      name: name.trim(),
      description: description.trim() || null,
      discountType,
      discountValue: Number(discountValue),
      minInvoiceAmount: minInvoiceAmount.trim() === '' ? 0 : Number(minInvoiceAmount),
      pointsRequired: Number.parseInt(pointsRequired, 10),
      validityDays: Number.parseInt(validityDays, 10),
    };

    try {
      if (editingReward) {
        const updated = await updateReward(editingReward.id, { ...common, version: editingReward.version ?? 0 });
        await onSaved(`Updated reward "${updated.name}".`);
      } else {
        const created = await createReward({ ...common, stockQuantity: Number.parseInt(stockQuantity, 10) });
        await onSaved(`Created reward "${created.name}".`);
      }
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to save reward.');
      setFormError(parsed.message);
      if (parsed.status === 409 && parsed.code === 'VERSION_CONFLICT') {
        setVersionConflict(true);
      }
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-reward-form`;

  return (
    <NativeModalDialog
      open={open}
      title={editingReward ? `Edit Reward: ${editingReward.name}` : 'Add New Reward'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="md"
      dataCy="rewardFormDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          {versionConflict && (
            <Button variant="warning" type="button" onClick={() => void onReloadAfterConflict()} data-cy="reloadRewardConflictBtn">
              Reload Rewards
            </Button>
          )}
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="rewardFormSubmitBtn">
            {saving ? 'Saving...' : editingReward ? 'Save Changes' : 'Create Reward'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {formError && (
          <Alert variant="danger" className="mb-0" role="alert" data-cy="rewardFormErrorAlert">
            {formError}
          </Alert>
        )}
        <div>
          <Form.Label htmlFor={`${baseId}-rf-name`}>
            Reward Name <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-rf-name`}
            name="name"
            type="text"
            required
            maxLength={255}
            value={name}
            autoFocus
            aria-invalid={Boolean(touched.name && fieldErrors.name)}
            aria-describedby={touched.name && fieldErrors.name ? `${baseId}-rf-name-err` : undefined}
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
            data-cy="rewardNameInput"
          />
          {touched.name && fieldErrors.name && (
            <div id={`${baseId}-rf-name-err`} className="text-danger small mt-1">
              {fieldErrors.name}
            </div>
          )}
        </div>

        <div>
          <Form.Label htmlFor={`${baseId}-rf-desc`}>Description</Form.Label>
          <Form.Control
            id={`${baseId}-rf-desc`}
            name="description"
            as="textarea"
            rows={2}
            value={description}
            onChange={e => setDescription(e.target.value)}
            data-cy="rewardDescriptionInput"
          />
        </div>

        <fieldset>
          <legend className="col-form-label pt-0">
            Discount Type <span aria-hidden="true">*</span>
          </legend>
          <div className="d-flex gap-4">
            <Form.Check
              type="radio"
              id={`${baseId}-rf-type-fixed`}
              name="discountType"
              label="Fixed Amount (VND)"
              checked={discountType === DiscountType.FIXED}
              onChange={() => setDiscountType(DiscountType.FIXED)}
              data-cy="rewardTypeFixed"
            />
            <Form.Check
              type="radio"
              id={`${baseId}-rf-type-percent`}
              name="discountType"
              label="Percentage (%)"
              checked={discountType === DiscountType.PERCENT}
              onChange={() => setDiscountType(DiscountType.PERCENT)}
              data-cy="rewardTypePercent"
            />
          </div>
        </fieldset>

        <Row className="g-2">
          <Col sm={6}>
            <Form.Label htmlFor={`${baseId}-rf-dval`}>
              {discountType === DiscountType.PERCENT ? 'Discount (%)' : 'Discount (VND)'} <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-rf-dval`}
              name="discountValue"
              type="number"
              min={1}
              max={discountType === DiscountType.PERCENT ? 100 : undefined}
              step="any"
              required
              value={discountValue}
              aria-invalid={Boolean(touched.discountValue && fieldErrors.discountValue)}
              onChange={e => {
                setDiscountValue(e.target.value);
                if (fieldErrors.discountValue) {
                  setFieldErrors(prev => ({ ...prev, discountValue: undefined }));
                }
              }}
              onBlur={() => {
                setTouched(prev => ({ ...prev, discountValue: true }));
                setFieldErrors(prev => ({ ...prev, discountValue: runValidation().discountValue }));
              }}
              data-cy="rewardDiscountValueInput"
            />
            {touched.discountValue && fieldErrors.discountValue && (
              <div className="text-danger small mt-1">{fieldErrors.discountValue}</div>
            )}
          </Col>
          <Col sm={6}>
            <Form.Label htmlFor={`${baseId}-rf-min`}>Min Invoice Amount (VND)</Form.Label>
            <Form.Control
              id={`${baseId}-rf-min`}
              name="minInvoiceAmount"
              type="number"
              min={0}
              step="any"
              value={minInvoiceAmount}
              aria-invalid={Boolean(touched.minInvoiceAmount && fieldErrors.minInvoiceAmount)}
              onChange={e => setMinInvoiceAmount(e.target.value)}
              data-cy="rewardMinInvoiceInput"
            />
            {touched.minInvoiceAmount && fieldErrors.minInvoiceAmount && (
              <div className="text-danger small mt-1">{fieldErrors.minInvoiceAmount}</div>
            )}
          </Col>
        </Row>

        <Row className="g-2">
          <Col sm={editingReward ? 6 : 4}>
            <Form.Label htmlFor={`${baseId}-rf-pts`}>
              Points Required <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-rf-pts`}
              name="pointsRequired"
              type="number"
              min={1}
              step={1}
              required
              value={pointsRequired}
              aria-invalid={Boolean(touched.pointsRequired && fieldErrors.pointsRequired)}
              onChange={e => {
                const next = e.target.value;
                setPointsRequired(next);
                if (fieldErrors.pointsRequired && Number(next) > 0) {
                  setFieldErrors(prev => ({ ...prev, pointsRequired: undefined }));
                }
              }}
              data-cy="rewardPointsInput"
            />
            {touched.pointsRequired && fieldErrors.pointsRequired && (
              <div className="text-danger small mt-1">{fieldErrors.pointsRequired}</div>
            )}
          </Col>
          {!editingReward && (
            <Col sm={4}>
              <Form.Label htmlFor={`${baseId}-rf-stock`}>
                Initial Stock <span aria-hidden="true">*</span>
              </Form.Label>
              <Form.Control
                id={`${baseId}-rf-stock`}
                name="stockQuantity"
                type="number"
                min={0}
                step={1}
                required
                value={stockQuantity}
                aria-invalid={Boolean(touched.stockQuantity && fieldErrors.stockQuantity)}
                onChange={e => setStockQuantity(e.target.value)}
                data-cy="rewardStockInput"
              />
              {touched.stockQuantity && fieldErrors.stockQuantity && (
                <div className="text-danger small mt-1">{fieldErrors.stockQuantity}</div>
              )}
            </Col>
          )}
          <Col sm={editingReward ? 6 : 4}>
            <Form.Label htmlFor={`${baseId}-rf-days`}>
              Validity (Days) <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-rf-days`}
              name="validityDays"
              type="number"
              min={1}
              step={1}
              required
              value={validityDays}
              aria-invalid={Boolean(touched.validityDays && fieldErrors.validityDays)}
              onChange={e => setValidityDays(e.target.value)}
              data-cy="rewardValidityInput"
            />
            {touched.validityDays && fieldErrors.validityDays && <div className="text-danger small mt-1">{fieldErrors.validityDays}</div>}
          </Col>
        </Row>
      </Form>
    </NativeModalDialog>
  );
};

interface StockAdjustDialogProps {
  reward: RewardResponseDTO | null;
  onClose: () => void;
  onReloadAfterConflict: () => Promise<void>;
  onAdjusted: (message: string) => Promise<void>;
}

const StockAdjustDialog = ({ reward, onClose, onReloadAfterConflict, onAdjusted }: StockAdjustDialogProps) => {
  const baseId = useId();
  const [delta, setDelta] = useState('');
  const [reason, setReason] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [versionConflict, setVersionConflict] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (reward) {
      setDelta('');
      setReason('');
      setError(null);
      setVersionConflict(false);
    }
  }, [reward]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reward) {
      return;
    }
    const parsedDelta = Number(delta);
    if (!delta.trim() || !Number.isInteger(parsedDelta) || parsedDelta === 0) {
      setError('Delta must be a non-zero integer (positive to add, negative to deduct).');
      return;
    }
    if (!reason.trim()) {
      setError('Adjustment reason is required.');
      return;
    }

    setSaving(true);
    setError(null);
    setVersionConflict(false);
    try {
      const res = await updateRewardStock(reward.id, {
        delta: parsedDelta,
        reason: reason.trim(),
        version: reward.version ?? 0,
      });
      await onAdjusted(`Updated stock for "${reward.name}": ${res.previousQuantity} → ${res.stockQuantity}.`);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to adjust stock.');
      setError(parsed.message);
      if (parsed.status === 409 && parsed.code === 'VERSION_CONFLICT') {
        setVersionConflict(true);
      }
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-stock-form`;
  const parsedDeltaPreview = delta.trim() !== '' && Number.isInteger(Number(delta)) ? Number(delta) : null;

  return (
    <NativeModalDialog
      open={reward !== null}
      title={reward ? `Adjust Stock: ${reward.name}` : 'Adjust Stock'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="sm"
      dataCy="adjustStockDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          {versionConflict && (
            <Button variant="warning" type="button" onClick={() => void onReloadAfterConflict()} data-cy="reloadStockConflictBtn">
              Reload Rewards
            </Button>
          )}
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="adjustStockSubmitBtn">
            {saving ? 'Updating...' : 'Apply Adjustment'}
          </Button>
        </>
      }
    >
      {reward && (
        <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
          {error && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="adjustStockErrorAlert">
              {error}
            </Alert>
          )}
          <div className="p-2 rounded bg-light border small d-flex justify-content-between">
            <span>
              Current stock: <strong>{reward.stockQuantity}</strong>
            </span>
            {parsedDeltaPreview !== null && (
              <span>
                Projected: <strong>{reward.stockQuantity + parsedDeltaPreview}</strong>
              </span>
            )}
          </div>
          <div>
            <Form.Label htmlFor={`${baseId}-st-delta`}>
              Stock Change (Delta) <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-st-delta`}
              name="delta"
              type="number"
              step={1}
              required
              placeholder="e.g. 25 or -5"
              value={delta}
              autoFocus
              onChange={e => setDelta(e.target.value)}
              data-cy="stockDeltaInput"
            />
            <div className="form-text">Positive numbers add stock; negative numbers deduct stock.</div>
          </div>
          <div>
            <Form.Label htmlFor={`${baseId}-st-reason`}>
              Reason <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-st-reason`}
              name="reason"
              type="text"
              required
              maxLength={255}
              placeholder="e.g. Restock, Inventory audit correction"
              value={reason}
              onChange={e => setReason(e.target.value)}
              data-cy="stockReasonInput"
            />
          </div>
        </Form>
      )}
    </NativeModalDialog>
  );
};

interface CancelVoucherDialogProps {
  voucher: VoucherResponseDTO | null;
  onClose: () => void;
  onCancelled: (message: string) => Promise<void>;
}

const CancelVoucherDialog = ({ voucher, onClose, onCancelled }: CancelVoucherDialogProps) => {
  const baseId = useId();
  const [reason, setReason] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [cancelling, setCancelling] = useState(false);

  useEffect(() => {
    if (voucher) {
      setReason('');
      setError(null);
    }
  }, [voucher]);

  const handleClose = () => {
    if (!cancelling) {
      onClose();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!voucher) {
      return;
    }
    if (!reason.trim()) {
      setError('Cancellation reason is required.');
      return;
    }
    setCancelling(true);
    setError(null);
    try {
      await cancelVoucher(voucher.id, { reason: reason.trim() });
      await onCancelled(`Voucher ${voucher.code ?? `#${voucher.id}`} has been cancelled.`);
    } catch (err) {
      setError(parseBackendError(err, 'Unable to cancel voucher.').message);
    } finally {
      setCancelling(false);
    }
  };

  const formId = `${baseId}-cancel-voucher-form`;

  return (
    <NativeModalDialog
      open={voucher !== null}
      title="Cancel Issued Voucher"
      onClose={handleClose}
      closedBy={cancelling ? 'none' : 'closerequest'}
      size="sm"
      dataCy="cancelVoucherDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={cancelling}>
            Keep Voucher
          </Button>
          <Button variant="danger" type="submit" form={formId} disabled={cancelling} data-cy="cancelVoucherSubmitBtn">
            {cancelling ? 'Cancelling...' : 'Cancel Voucher'}
          </Button>
        </>
      }
    >
      {voucher && (
        <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
          {error && (
            <Alert variant="danger" className="mb-0" role="alert" data-cy="cancelVoucherErrorAlert">
              {error}
            </Alert>
          )}
          <p className="mb-0 small">
            You are cancelling voucher <code>{voucher.code ?? `#${voucher.id}`}</code> ({voucher.rewardName}) issued to{' '}
            <strong>{voucher.memberName}</strong>. Redeemed points are <strong>not</strong> refunded.
          </p>
          <div>
            <Form.Label htmlFor={`${baseId}-cv-reason`}>
              Reason <span aria-hidden="true">*</span>
            </Form.Label>
            <Form.Control
              id={`${baseId}-cv-reason`}
              name="reason"
              type="text"
              required
              maxLength={255}
              placeholder="e.g. Issued by mistake"
              value={reason}
              autoFocus
              onChange={e => setReason(e.target.value)}
              data-cy="cancelVoucherReasonInput"
            />
          </div>
        </Form>
      )}
    </NativeModalDialog>
  );
};

export const RewardsVouchersManagement = () => {
  const baseId = useId();
  const rewardsTabRef = useRef<HTMLButtonElement>(null);
  const vouchersTabRef = useRef<HTMLButtonElement>(null);

  const [activeTab, setActiveTab] = useState<RewardsTab>('REWARDS');

  const [rewardStatusFilter, setRewardStatusFilter] = useState<RewardStatus>(RewardStatus.ACTIVE);
  const [rewards, setRewards] = useState<RewardResponseDTO[]>([]);
  const [rewardPagination, setRewardPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loadingRewards, setLoadingRewards] = useState(true);

  const [voucherRewardIdInput, setVoucherRewardIdInput] = useState('');
  const [voucherMemberIdInput, setVoucherMemberIdInput] = useState('');
  const [voucherCodeInput, setVoucherCodeInput] = useState('');
  const [voucherStatusFilter, setVoucherStatusFilter] = useState<VoucherStatus | ''>('');
  const [appliedVoucherFilters, setAppliedVoucherFilters] = useState<{
    rewardId?: number;
    memberId?: number;
    code?: string;
    status: VoucherStatus | '';
  }>({ status: '' });
  const [vouchers, setVouchers] = useState<VoucherResponseDTO[]>([]);
  const [voucherPagination, setVoucherPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loadingVouchers, setLoadingVouchers] = useState(true);

  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  const [rewardModalOpen, setRewardModalOpen] = useState(false);
  const [editingReward, setEditingReward] = useState<RewardResponseDTO | null>(null);
  const [stockTarget, setStockTarget] = useState<RewardResponseDTO | null>(null);

  const [togglingRewardId, setTogglingRewardId] = useState<number | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<RewardResponseDTO | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [historyBlockedTarget, setHistoryBlockedTarget] = useState<RewardResponseDTO | null>(null);
  const [deactivatingInstead, setDeactivatingInstead] = useState(false);

  const [cancelTarget, setCancelTarget] = useState<VoucherResponseDTO | null>(null);

  const loadRewardsList = useCallback(async (status: RewardStatus, page: number, size: number) => {
    setLoadingRewards(true);
    setPageError(null);
    try {
      const res = await getRewards({ status, page, size });
      setRewards(res.data);
      setRewardPagination(res.pagination);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load rewards inventory.').message);
    } finally {
      setLoadingRewards(false);
    }
  }, []);

  const loadVouchersList = useCallback(
    async (filters: { rewardId?: number; memberId?: number; code?: string; status: VoucherStatus | '' }, page: number, size: number) => {
      setLoadingVouchers(true);
      setPageError(null);
      try {
        const res = await getVouchers({
          rewardId: filters.rewardId,
          memberId: filters.memberId,
          code: filters.code,
          status: filters.status,
          page,
          size,
        });
        setVouchers(res.data);
        setVoucherPagination(res.pagination);
      } catch (err) {
        setPageError(parseBackendError(err, 'Unable to load issued vouchers.').message);
      } finally {
        setLoadingVouchers(false);
      }
    },
    [],
  );

  useEffect(() => {
    void loadRewardsList(rewardStatusFilter, 1, rewardPagination.size);
  }, [loadRewardsList, rewardStatusFilter]);

  useEffect(() => {
    void loadVouchersList(appliedVoucherFilters, 1, voucherPagination.size);
  }, [loadVouchersList, appliedVoucherFilters]);

  const handleTabKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>) => {
    if (e.key === 'ArrowRight' || e.key === 'ArrowLeft' || e.key === 'Home' || e.key === 'End') {
      e.preventDefault();
      const nextTab: RewardsTab =
        e.key === 'Home' ? 'REWARDS' : e.key === 'End' ? 'VOUCHERS' : activeTab === 'REWARDS' ? 'VOUCHERS' : 'REWARDS';
      setActiveTab(nextTab);
      if (nextTab === 'REWARDS') {
        rewardsTabRef.current?.focus();
      } else {
        vouchersTabRef.current?.focus();
      }
    }
  };

  const handleToggleRewardStatus = async (reward: RewardResponseDTO) => {
    const nextStatus = reward.status === RewardStatus.ACTIVE ? RewardStatus.INACTIVE : RewardStatus.ACTIVE;
    setTogglingRewardId(reward.id);
    setPageError(null);
    try {
      await updateRewardStatus(reward.id, { status: nextStatus });
      setSuccessNotice(`Reward "${reward.name}" is now ${nextStatus}.`);
      await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to update reward status.').message);
    } finally {
      setTogglingRewardId(null);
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
      await deleteReward(target.id);
      setDeleteTarget(null);
      setSuccessNotice(`Deleted reward "${target.name}".`);
      await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to delete reward.');
      if (parsed.status === 409 && parsed.code === 'HAS_REDEMPTION_HISTORY') {
        setDeleteTarget(null);
        setHistoryBlockedTarget(target);
      } else {
        setDeleteError(parsed.message);
      }
    } finally {
      setDeleting(false);
    }
  };

  const handleDeactivateRewardInstead = async () => {
    if (!historyBlockedTarget) {
      return;
    }
    const target = historyBlockedTarget;
    setDeactivatingInstead(true);
    try {
      await updateRewardStatus(target.id, { status: RewardStatus.INACTIVE });
      setHistoryBlockedTarget(null);
      setSuccessNotice(`Reward "${target.name}" has been deactivated.`);
      await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to deactivate reward.').message);
      setHistoryBlockedTarget(null);
    } finally {
      setDeactivatingInstead(false);
    }
  };

  const handleViewRewardVouchers = (reward: RewardResponseDTO) => {
    setVoucherRewardIdInput(String(reward.id));
    setAppliedVoucherFilters({
      rewardId: reward.id,
      memberId: voucherMemberIdInput.trim() ? Number.parseInt(voucherMemberIdInput.trim(), 10) : undefined,
      code: voucherCodeInput.trim() || undefined,
      status: voucherStatusFilter,
    });
    setActiveTab('VOUCHERS');
  };

  const handleVoucherFilterSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedRewardId = voucherRewardIdInput.trim() ? Number.parseInt(voucherRewardIdInput.trim(), 10) : undefined;
    const parsedMemberId = voucherMemberIdInput.trim() ? Number.parseInt(voucherMemberIdInput.trim(), 10) : undefined;
    setAppliedVoucherFilters({
      rewardId: parsedRewardId != null && !Number.isNaN(parsedRewardId) ? parsedRewardId : undefined,
      memberId: parsedMemberId != null && !Number.isNaN(parsedMemberId) ? parsedMemberId : undefined,
      code: voucherCodeInput.trim() || undefined,
      status: voucherStatusFilter,
    });
  };

  const rewardColumns: ResponsiveColumn<RewardResponseDTO>[] = [
    {
      key: 'name',
      header: 'Reward',
      render: row => (
        <div>
          <div className="fw-semibold">{row.name}</div>
          {row.description && <div className="text-muted small">{row.description}</div>}
          <div className="text-muted small">
            #{row.id} &middot; v{row.version ?? 0}
          </div>
        </div>
      ),
    },
    {
      key: 'terms',
      header: 'Discount & Terms',
      render: row => (
        <div className="small">
          <Badge bg="success" className="me-1">
            {formatDiscountLabel(row.discountType, row.discountValue)}
          </Badge>
          <div className="text-muted mt-1">
            Min invoice: {row.minInvoiceAmount > 0 ? formatVnd(row.minInvoiceAmount) : 'None'} &middot; {row.validityDays} days
          </div>
        </div>
      ),
    },
    {
      key: 'points',
      header: 'Cost',
      align: 'end',
      render: row => <span className="tabular-nums fw-semibold">{formatPoints(row.pointsRequired)} pts</span>,
    },
    {
      key: 'stock',
      header: 'Stock',
      align: 'center',
      render: row => (
        <Badge bg={row.stockQuantity > 0 ? 'light' : 'danger'} text={row.stockQuantity > 0 ? 'dark' : undefined} className="border">
          <span className="tabular-nums">{row.stockQuantity}</span>
        </Badge>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === RewardStatus.ACTIVE ? 'success' : 'secondary'} data-cy={`rewardStatus-${row.id}`}>
          {row.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const isActive = row.status === RewardStatus.ACTIVE;
        const isBusy = togglingRewardId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button
              variant="outline-secondary"
              size="sm"
              onClick={() => {
                setEditingReward(row);
                setRewardModalOpen(true);
              }}
              data-cy={`editRewardBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button variant="outline-primary" size="sm" onClick={() => setStockTarget(row)} data-cy={`adjustStockBtn-${row.id}`}>
              <FontAwesomeIcon icon={faBoxesStacked} className="me-1" aria-hidden="true" />
              Stock
            </Button>
            <Button
              variant="outline-info"
              size="sm"
              onClick={() => handleViewRewardVouchers(row)}
              data-cy={`viewRewardVouchersBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faTicket} className="me-1" aria-hidden="true" />
              Vouchers
            </Button>
            <Button
              variant={isActive ? 'outline-warning' : 'outline-success'}
              size="sm"
              disabled={isBusy}
              onClick={() => void handleToggleRewardStatus(row)}
              data-cy={`toggleRewardStatusBtn-${row.id}`}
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
              data-cy={`deleteRewardBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faTrash} className="me-1" aria-hidden="true" />
              Delete
            </Button>
          </div>
        );
      },
    },
  ];

  const voucherColumns: ResponsiveColumn<VoucherResponseDTO>[] = [
    {
      key: 'code',
      header: 'Voucher Code',
      render: row => (
        <div>
          <code className="small">{row.code || `#${row.id}`}</code>
          <div className="text-muted small">#{row.id}</div>
        </div>
      ),
    },
    {
      key: 'rewardName',
      header: 'Reward',
      render: row => <span>{row.rewardName || '—'}</span>,
    },
    {
      key: 'memberName',
      header: 'Member',
      render: row => <span>{row.memberName || '—'}</span>,
    },
    {
      key: 'dates',
      header: 'Issued / Expires',
      render: row => (
        <div className="small tabular-nums">
          <div>Issued: {formatBusinessDateTime(row.issuedAt)}</div>
          <div className="text-muted">Expires: {formatBusinessDateTime(row.expiryDate)}</div>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render(row) {
        const badge = getVoucherBadge(row.status);
        return (
          <Badge bg={badge.bg} text={badge.bg === 'warning' ? 'dark' : undefined} data-cy={`adminVoucherStatus-${row.id}`}>
            {badge.label}
          </Badge>
        );
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const isExpiredByTime = row.expiryDate ? Date.parse(row.expiryDate) <= Date.now() : false;
        const canCancel = row.status === VoucherStatus.ACTIVE && !isExpiredByTime;
        return canCancel ? (
          <Button variant="outline-danger" size="sm" onClick={() => setCancelTarget(row)} data-cy={`cancelVoucherBtn-${row.id}`}>
            <FontAwesomeIcon icon={faBan} className="me-1" aria-hidden="true" />
            Cancel
          </Button>
        ) : (
          <span className="text-muted small">—</span>
        );
      },
    },
  ];

  const rewardsTabId = `${baseId}-tab-rewards`;
  const vouchersTabId = `${baseId}-tab-vouchers`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="rewardsVouchersManagementPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Rewards &amp; Issued Vouchers</h1>
          <p className="text-muted mb-0">Manage catalog rewards, audit stock adjustments, and revoke active vouchers when needed.</p>
        </div>
        <div className="d-flex gap-2">
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => {
              if (activeTab === 'REWARDS') {
                void loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
              } else {
                void loadVouchersList(appliedVoucherFilters, voucherPagination.page, voucherPagination.size);
              }
            }}
            disabled={loadingRewards || loadingVouchers}
          >
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          {activeTab === 'REWARDS' && (
            <Button
              variant="primary"
              size="sm"
              onClick={() => {
                setEditingReward(null);
                setRewardModalOpen(true);
              }}
              data-cy="addRewardBtn"
            >
              <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
              Add Reward
            </Button>
          )}
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="rewardsAdminSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="rewardsAdminErrorAlert">
          {pageError}
        </Alert>
      )}

      <div role="tablist" aria-label="Rewards and vouchers sections" className="loyalty-tablist">
        <button
          ref={rewardsTabRef}
          type="button"
          role="tab"
          id={rewardsTabId}
          aria-selected={activeTab === 'REWARDS'}
          tabIndex={activeTab === 'REWARDS' ? 0 : -1}
          className="loyalty-tab"
          onClick={() => setActiveTab('REWARDS')}
          onKeyDown={handleTabKeyDown}
          data-cy="rewardsInventoryTab"
        >
          Rewards Inventory
        </button>
        <button
          ref={vouchersTabRef}
          type="button"
          role="tab"
          id={vouchersTabId}
          aria-selected={activeTab === 'VOUCHERS'}
          tabIndex={activeTab === 'VOUCHERS' ? 0 : -1}
          className="loyalty-tab"
          onClick={() => setActiveTab('VOUCHERS')}
          onKeyDown={handleTabKeyDown}
          data-cy="issuedVouchersTab"
        >
          Issued Vouchers
        </button>
      </div>

      <div role="tabpanel" aria-labelledby={rewardsTabId} hidden={activeTab !== 'REWARDS'}>
        <Card className="shadow-sm">
          <Card.Body>
            <search>
              <Row className="g-2 mb-3 align-items-end">
                <Col sm={6} md={3}>
                  <Form.Label htmlFor={`${baseId}-r-status`}>Status</Form.Label>
                  <Form.Select
                    id={`${baseId}-r-status`}
                    size="sm"
                    value={rewardStatusFilter}
                    onChange={e => setRewardStatusFilter(e.target.value as RewardStatus)}
                    data-cy="rewardStatusFilter"
                  >
                    <option value={RewardStatus.ACTIVE}>ACTIVE</option>
                    <option value={RewardStatus.INACTIVE}>INACTIVE</option>
                  </Form.Select>
                </Col>
              </Row>
            </search>

            {loadingRewards ? (
              <div className="d-flex align-items-center justify-content-center py-5 gap-2">
                <Spinner animation="border" size="sm" role="status" />
                <span>Loading rewards...</span>
              </div>
            ) : (
              <>
                <ResponsiveTable
                  caption="Rewards Inventory"
                  columns={rewardColumns}
                  rows={rewards}
                  getRowKey={row => row.id}
                  emptyMessage={`No ${rewardStatusFilter.toLowerCase()} rewards found.`}
                  dataCy="adminRewardsTable"
                />
                <ApiPagination
                  pagination={rewardPagination}
                  disabled={loadingRewards}
                  onPageChange={nextPage => void loadRewardsList(rewardStatusFilter, nextPage, rewardPagination.size)}
                  onSizeChange={nextSize => void loadRewardsList(rewardStatusFilter, 1, nextSize)}
                />
              </>
            )}
          </Card.Body>
        </Card>
      </div>

      <div role="tabpanel" aria-labelledby={vouchersTabId} hidden={activeTab !== 'VOUCHERS'}>
        <Card className="shadow-sm">
          <Card.Body>
            <search>
              <Form onSubmit={handleVoucherFilterSubmit}>
                <Row className="g-2 mb-3 align-items-end">
                  <Col sm={6} md={2}>
                    <Form.Label htmlFor={`${baseId}-vf-reward`}>Reward ID</Form.Label>
                    <Form.Control
                      id={`${baseId}-vf-reward`}
                      name="rewardId"
                      type="number"
                      size="sm"
                      placeholder="Any"
                      value={voucherRewardIdInput}
                      onChange={e => setVoucherRewardIdInput(e.target.value)}
                      data-cy="voucherRewardIdFilter"
                    />
                  </Col>
                  <Col sm={6} md={2}>
                    <Form.Label htmlFor={`${baseId}-vf-member`}>Member ID</Form.Label>
                    <Form.Control
                      id={`${baseId}-vf-member`}
                      name="memberId"
                      type="number"
                      size="sm"
                      placeholder="Any"
                      value={voucherMemberIdInput}
                      onChange={e => setVoucherMemberIdInput(e.target.value)}
                      data-cy="voucherMemberIdFilter"
                    />
                  </Col>
                  <Col sm={6} md={3}>
                    <Form.Label htmlFor={`${baseId}-vf-code`}>Voucher Code</Form.Label>
                    <Form.Control
                      id={`${baseId}-vf-code`}
                      name="code"
                      type="search"
                      size="sm"
                      placeholder="Full or partial code"
                      autoCorrect="off"
                      autoCapitalize="none"
                      spellCheck={false}
                      value={voucherCodeInput}
                      onChange={e => setVoucherCodeInput(e.target.value)}
                      data-cy="voucherCodeFilter"
                    />
                  </Col>
                  <Col sm={6} md={3}>
                    <Form.Label htmlFor={`${baseId}-vf-status`}>Status</Form.Label>
                    <Form.Select
                      id={`${baseId}-vf-status`}
                      size="sm"
                      value={voucherStatusFilter}
                      onChange={e => setVoucherStatusFilter(e.target.value as VoucherStatus | '')}
                      data-cy="voucherStatusFilter"
                    >
                      <option value="">All statuses</option>
                      <option value={VoucherStatus.ACTIVE}>ACTIVE</option>
                      <option value={VoucherStatus.PENDING_USE}>PENDING_USE</option>
                      <option value={VoucherStatus.USED}>USED</option>
                      <option value={VoucherStatus.EXPIRED}>EXPIRED</option>
                      <option value={VoucherStatus.CANCELLED}>CANCELLED</option>
                    </Form.Select>
                  </Col>
                  <Col xs={12} md={2}>
                    <Button variant="outline-primary" size="sm" type="submit" className="w-100" data-cy="voucherFilterSubmitBtn">
                      <FontAwesomeIcon icon={faSearch} className="me-1" aria-hidden="true" />
                      Filter
                    </Button>
                  </Col>
                </Row>
              </Form>
            </search>

            {loadingVouchers ? (
              <div className="d-flex align-items-center justify-content-center py-5 gap-2">
                <Spinner animation="border" size="sm" role="status" />
                <span>Loading issued vouchers...</span>
              </div>
            ) : (
              <>
                <ResponsiveTable
                  caption="Issued Vouchers"
                  columns={voucherColumns}
                  rows={vouchers}
                  getRowKey={row => row.id}
                  emptyMessage="No issued vouchers match the selected filters."
                  dataCy="adminVouchersTable"
                />
                <ApiPagination
                  pagination={voucherPagination}
                  disabled={loadingVouchers}
                  onPageChange={nextPage => void loadVouchersList(appliedVoucherFilters, nextPage, voucherPagination.size)}
                  onSizeChange={nextSize => void loadVouchersList(appliedVoucherFilters, 1, nextSize)}
                />
              </>
            )}
          </Card.Body>
        </Card>
      </div>

      <RewardFormDialog
        open={rewardModalOpen}
        editingReward={editingReward}
        onClose={() => setRewardModalOpen(false)}
        onReloadAfterConflict={async () => {
          setRewardModalOpen(false);
          await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
        }}
        onSaved={async msg => {
          setRewardModalOpen(false);
          setSuccessNotice(msg);
          await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
        }}
      />

      <StockAdjustDialog
        reward={stockTarget}
        onClose={() => setStockTarget(null)}
        onReloadAfterConflict={async () => {
          setStockTarget(null);
          await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
        }}
        onAdjusted={async msg => {
          setStockTarget(null);
          setSuccessNotice(msg);
          await loadRewardsList(rewardStatusFilter, rewardPagination.page, rewardPagination.size);
        }}
      />

      <TwoStepConfirmModal
        open={deleteTarget !== null}
        title="Delete Reward"
        confirmLabel="Delete Reward"
        confirmVariant="danger"
        destructive
        loading={deleting}
        dataCy="deleteRewardConfirmDialog"
        message={
          <div className="d-flex flex-column gap-2">
            {deleteError && <Alert variant="danger">{deleteError}</Alert>}
            <p className="mb-0">
              Are you sure you want to permanently delete <strong>{deleteTarget?.name}</strong>?
            </p>
            <p className="text-muted small mb-0">Rewards with existing voucher redemptions cannot be deleted.</p>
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
        title="Cannot Delete Redeemed Reward"
        onClose={() => {
          if (!deactivatingInstead) {
            setHistoryBlockedTarget(null);
          }
        }}
        closedBy={deactivatingInstead ? 'none' : 'closerequest'}
        size="sm"
        dataCy="rewardHistoryBlockedDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={() => setHistoryBlockedTarget(null)} disabled={deactivatingInstead}>
              Cancel
            </Button>
            <Button
              variant="warning"
              type="button"
              onClick={() => void handleDeactivateRewardInstead()}
              disabled={deactivatingInstead || historyBlockedTarget?.status === RewardStatus.INACTIVE}
              data-cy="deactivateRewardInsteadBtn"
            >
              {deactivatingInstead ? 'Deactivating...' : 'Deactivate Reward Instead'}
            </Button>
          </>
        }
      >
        <p className="mb-2">
          <strong>{historyBlockedTarget?.name}</strong> already has issued vouchers and cannot be permanently deleted.
        </p>
        <p className="text-muted small mb-0">
          {historyBlockedTarget?.status === RewardStatus.INACTIVE
            ? 'This reward is already inactive.'
            : 'Deactivating hides it from customers while keeping previously issued vouchers valid.'}
        </p>
      </NativeModalDialog>

      <CancelVoucherDialog
        voucher={cancelTarget}
        onClose={() => setCancelTarget(null)}
        onCancelled={async msg => {
          setCancelTarget(null);
          setSuccessNotice(msg);
          await loadVouchersList(appliedVoucherFilters, voucherPagination.page, voucherPagination.size);
        }}
      />
    </div>
  );
};

export default RewardsVouchersManagement;
