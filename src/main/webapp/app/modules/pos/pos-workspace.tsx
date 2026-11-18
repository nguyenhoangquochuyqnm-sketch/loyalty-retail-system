import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, InputGroup, Row, Spinner } from 'react-bootstrap';

import {
  faBan,
  faCartPlus,
  faCheckCircle,
  faMinus,
  faPlus,
  faQrcode,
  faReceipt,
  faSearch,
  faSync,
  faTicket,
  faTrash,
  faTrophy,
  faUserCheck,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { InvoiceStatus } from 'app/shared/model/enumerations/invoice-status.model';
import {
  IdentifyMemberResponseDTO,
  InvoiceConfirmResponseDTO,
  InvoiceItemResponseDTO,
  InvoiceResponseDTO,
  PaginationDTO,
  ProductResponseDTO,
} from 'app/shared/model/loyalty-api.model';
import { ParsedBackendError, parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatPoints, formatVnd } from 'app/shared/util/format-utils';

import {
  addInvoiceItem,
  applyVoucherToInvoice,
  cancelDraftInvoice,
  confirmInvoicePayment,
  createDraftInvoice,
  deleteInvoiceItem,
  getInvoice,
  identifyMember,
  removeVoucherFromInvoice,
  searchPosProducts,
  updateInvoiceItem,
} from './pos-api';
import QrScannerModal from './qr-scanner-modal';

const POS_SESSION_KEY = 'pos_active_session';
const DEMO_MEMBER_QR = 'MEM-000001-QR-CODE';
const PRODUCT_PAGE_SIZE = 10;

interface StoredPosSession {
  invoiceId: number;
  member: IdentifyMemberResponseDTO;
}

interface PendingVoucherReplace {
  newCode: string;
  currentCode: string;
}

const readStoredSession = (): StoredPosSession | null => {
  try {
    const raw = sessionStorage.getItem(POS_SESSION_KEY);
    if (!raw) {
      return null;
    }
    const parsed = JSON.parse(raw) as Partial<StoredPosSession>;
    if (typeof parsed.invoiceId === 'number' && parsed.member && typeof parsed.member.memberId === 'number') {
      return { invoiceId: parsed.invoiceId, member: parsed.member };
    }
    return null;
  } catch {
    return null;
  }
};

const writeStoredSession = (invoiceId: number, member: IdentifyMemberResponseDTO): void => {
  try {
    sessionStorage.setItem(POS_SESSION_KEY, JSON.stringify({ invoiceId, member }));
  } catch {
    // Ignore storage quota errors in restricted browsers.
  }
};

const clearStoredSession = (): void => {
  try {
    sessionStorage.removeItem(POS_SESSION_KEY);
  } catch {
    // Ignore storage errors.
  }
};

const formatVoucherErrorMessage = (parsed: ParsedBackendError): string => {
  const detail = parsed.details[0];
  switch (parsed.code) {
    case 'BELOW_MIN_AMOUNT': {
      const shortfall = Number(detail?.shortfall ?? 0);
      return shortfall > 0 ? `Minimum invoice amount not met (shortfall: ${formatVnd(shortfall)}).` : parsed.message;
    }
    case 'VOUCHER_UNAVAILABLE': {
      const reason = typeof detail?.reason === 'string' ? detail.reason : '';
      const expiredOn = typeof detail?.expiredOn === 'string' ? detail.expiredOn : null;
      if (reason === 'USED') {
        return 'This voucher has already been used.';
      }
      if (reason === 'EXPIRED') {
        return expiredOn ? `This voucher expired on ${expiredOn}.` : 'This voucher has expired.';
      }
      if (reason === 'CANCELLED') {
        return 'This voucher has been cancelled.';
      }
      if (reason === 'IN_USE_ON_ANOTHER_INVOICE') {
        return 'This voucher is currently locked on another open invoice.';
      }
      return parsed.message;
    }
    case 'VOUCHER_OWNER_MISMATCH':
      return 'This voucher belongs to another member and cannot be applied to this invoice.';
    case 'VOUCHER_NOT_FOUND':
      return 'Voucher code not found. Please check the UUID code and try again.';
    default:
      return parsed.message;
  }
};

interface PosReceiptModalProps {
  receipt: InvoiceConfirmResponseDTO | null;
  onClose: () => void;
}

const PosReceiptModal = ({ receipt, onClose }: PosReceiptModalProps) => (
  <NativeModalDialog
    open={receipt !== null}
    title={
      <span>
        <FontAwesomeIcon icon={faReceipt} className="me-2 text-success" aria-hidden="true" />
        Payment Confirmed
      </span>
    }
    onClose={onClose}
    size="md"
    dataCy="posReceiptDialog"
    footer={
      <Button variant="primary" type="button" onClick={onClose} data-cy="receiptDoneBtn">
        Done &amp; Next Customer
      </Button>
    }
  >
    {receipt ? (
      <div className="d-flex flex-column gap-3">
        <Alert variant="success" className="mb-0 d-flex align-items-center gap-2">
          <FontAwesomeIcon icon={faCheckCircle} aria-hidden="true" />
          <div>
            Invoice <strong data-cy="receiptInvoiceNo">{receipt.invoiceNo}</strong> paid successfully.
          </div>
        </Alert>

        {receipt.newTier ? (
          <Alert variant="info" className="mb-0 d-flex align-items-center gap-2" data-cy="receiptNewTier">
            <FontAwesomeIcon icon={faTrophy} aria-hidden="true" />
            <div>Tier Upgraded to {receipt.newTier}!</div>
          </Alert>
        ) : null}

        <dl className="row mb-0 gy-2">
          <dt className="col-6 text-muted">Gross Total</dt>
          <dd className="col-6 text-end fw-semibold mb-0">{formatVnd(receipt.grossTotal)}</dd>

          <dt className="col-6 text-muted">Voucher Discount</dt>
          <dd className="col-6 text-end text-success mb-0">-{formatVnd(receipt.discountAmount)}</dd>

          <dt className="col-6 fs-5 border-top pt-2">Total Paid</dt>
          <dd className="col-6 text-end fs-5 fw-bold border-top pt-2 mb-0" data-cy="receiptTotalPaid">
            {formatVnd(receipt.totalPaid)}
          </dd>

          <dt className="col-6 text-muted">Points Earned</dt>
          <dd className="col-6 text-end fw-semibold text-primary mb-0" data-cy="receiptPointsEarned">
            +{formatPoints(receipt.pointsEarned)} pts
          </dd>
        </dl>
      </div>
    ) : null}
  </NativeModalDialog>
);

interface PosCustomerCardProps {
  qrInput: string;
  identifying: boolean;
  creatingDraft: boolean;
  identifyError: string | null;
  member: IdentifyMemberResponseDTO | null;
  hasDraftInvoice: boolean;
  onQrInputChange: (nextValue: string) => void;
  onIdentifySubmit: (event: React.FormEvent<HTMLFormElement>) => void;
  onOpenScanner: () => void;
  onFillDemoQr: () => void;
  onChangeCustomer: () => void;
  onCreateDraft: () => void;
}

const PosCustomerCard = ({
  qrInput,
  identifying,
  creatingDraft,
  identifyError,
  member,
  hasDraftInvoice,
  onQrInputChange,
  onIdentifySubmit,
  onOpenScanner,
  onFillDemoQr,
  onChangeCustomer,
  onCreateDraft,
}: PosCustomerCardProps) => (
  <Card className="shadow-sm border-0">
    <Card.Header className="bg-white fw-semibold">
      <FontAwesomeIcon icon={faUserCheck} className="me-2 text-primary" aria-hidden="true" />
      1. Customer Identification
    </Card.Header>
    <Card.Body className="d-flex flex-column gap-3">
      <Form onSubmit={onIdentifySubmit}>
        <Form.Label htmlFor="pos-qr-input" className="visually-hidden">
          Customer QR Code
        </Form.Label>
        <InputGroup>
          <Form.Control
            id="pos-qr-input"
            type="text"
            placeholder="Scan or enter member QR code (e.g. MEM-000001-QR-CODE)"
            value={qrInput}
            disabled={identifying || hasDraftInvoice}
            onChange={e => onQrInputChange((e.target as HTMLInputElement).value)}
            data-cy="posQrInput"
          />
          <Button
            type="button"
            variant="outline-secondary"
            disabled={identifying || hasDraftInvoice}
            onClick={onOpenScanner}
            data-cy="posOpenScannerBtn"
          >
            <FontAwesomeIcon icon={faQrcode} className="me-1" aria-hidden="true" />
            Scan QR Camera
          </Button>
          <Button type="submit" variant="primary" disabled={identifying || hasDraftInvoice} data-cy="posIdentifyBtn">
            {identifying ? 'Identifying...' : 'Identify'}
          </Button>
        </InputGroup>
      </Form>

      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2">
        <Button
          type="button"
          size="sm"
          variant="outline-secondary"
          disabled={identifying || hasDraftInvoice}
          onClick={onFillDemoQr}
          data-cy="posDemoQrBtn"
        >
          Fill Demo QR ({DEMO_MEMBER_QR})
        </Button>
        {member && !hasDraftInvoice ? (
          <Button type="button" size="sm" variant="link" onClick={onChangeCustomer} data-cy="posChangeCustomerBtn">
            Change Customer
          </Button>
        ) : null}
      </div>

      {identifyError ? (
        <Alert variant="danger" className="mb-0" data-cy="posIdentifyError">
          {identifyError}
        </Alert>
      ) : null}

      {member ? (
        <div className="p-3 border rounded bg-light d-flex flex-column gap-2" data-cy="posIdentifiedMemberCard">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
            <div>
              <div className="fw-bold fs-5">{member.name}</div>
              <div className="text-muted small">Member ID #{member.memberId}</div>
            </div>
            <div className="text-end">
              <Badge bg="info" text="dark" className="me-2">
                {member.tier}
              </Badge>
              <Badge bg="primary">{formatPoints(member.availablePoints)} pts</Badge>
            </div>
          </div>
          {!hasDraftInvoice ? (
            <div className="pt-1">
              <Button type="button" variant="success" disabled={creatingDraft} onClick={onCreateDraft} data-cy="posCreateDraftBtn">
                {creatingDraft ? 'Starting Draft...' : 'Start Draft Invoice'}
              </Button>
            </div>
          ) : null}
        </div>
      ) : null}
    </Card.Body>
  </Card>
);

interface PosVoucherSectionProps {
  invoice: InvoiceResponseDTO | null;
  voucherInput: string;
  voucherLoading: boolean;
  busyCheckout: boolean;
  voucherNotice: string | null;
  voucherError: string | null;
  onVoucherInputChange: (nextValue: string) => void;
  onApplySubmit: (event: React.FormEvent<HTMLFormElement>) => void;
  onRemoveVoucher: () => void;
  onDismissNotice: () => void;
  onDismissError: () => void;
}

const PosVoucherSection = ({
  invoice,
  voucherInput,
  voucherLoading,
  busyCheckout,
  voucherNotice,
  voucherError,
  onVoucherInputChange,
  onApplySubmit,
  onRemoveVoucher,
  onDismissNotice,
  onDismissError,
}: PosVoucherSectionProps) => (
  <div className="d-flex flex-column gap-2">
    <div className="fw-semibold">
      <FontAwesomeIcon icon={faTicket} className="me-2 text-primary" aria-hidden="true" />
      Voucher Discount
    </div>

    {invoice?.voucher?.code ? (
      <Alert
        variant="success"
        className="mb-0 d-flex flex-wrap justify-content-between align-items-center gap-2"
        data-cy="posAppliedVoucherCard"
      >
        <div>
          <div className="fw-bold">
            Applied Voucher: <code>{invoice.voucher.code}</code>
          </div>
          <div className="small text-muted">
            Discount: -{formatVnd(invoice.discountAmount)} · Lock expires: {formatBusinessDateTime(invoice.voucher.lockExpiresAt)}
          </div>
        </div>
        <Button
          type="button"
          size="sm"
          variant="outline-danger"
          disabled={voucherLoading || busyCheckout}
          onClick={onRemoveVoucher}
          data-cy="posRemoveVoucherBtn"
        >
          Remove Voucher
        </Button>
      </Alert>
    ) : null}

    {voucherNotice ? (
      <Alert variant="info" dismissible onClose={onDismissNotice} className="mb-0" data-cy="posVoucherNotice">
        {voucherNotice}
      </Alert>
    ) : null}

    {voucherError ? (
      <Alert variant="danger" dismissible onClose={onDismissError} className="mb-0" data-cy="posVoucherError">
        {voucherError}
      </Alert>
    ) : null}

    <Form onSubmit={onApplySubmit}>
      <Form.Label htmlFor="pos-voucher-input" className="visually-hidden">
        Voucher Code
      </Form.Label>
      <InputGroup>
        <Form.Control
          id="pos-voucher-input"
          type="text"
          placeholder="Enter voucher UUID code..."
          value={voucherInput}
          disabled={!invoice || voucherLoading || busyCheckout}
          onChange={e => onVoucherInputChange((e.target as HTMLInputElement).value)}
          data-cy="posVoucherInput"
        />
        <Button
          type="submit"
          variant="outline-primary"
          disabled={!invoice || !voucherInput.trim() || voucherLoading || busyCheckout}
          data-cy="posApplyVoucherBtn"
        >
          {voucherLoading ? 'Applying...' : 'Apply Voucher'}
        </Button>
      </InputGroup>
    </Form>
  </div>
);

export const PosWorkspace = () => {
  // Member & Draft Session state
  const [qrInput, setQrInput] = useState('');
  const [scannerOpen, setScannerOpen] = useState(false);
  const [identifying, setIdentifying] = useState(false);
  const [identifyError, setIdentifyError] = useState<string | null>(null);
  const [member, setMember] = useState<IdentifyMemberResponseDTO | null>(null);
  const [creatingDraft, setCreatingDraft] = useState(false);
  const [invoice, setInvoice] = useState<InvoiceResponseDTO | null>(null);
  const [sessionNotice, setSessionNotice] = useState<string | null>(null);

  // Catalog state
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [products, setProducts] = useState<ProductResponseDTO[]>([]);
  const [productPagination, setProductPagination] = useState<PaginationDTO>({
    page: 1,
    size: PRODUCT_PAGE_SIZE,
    totalElements: 0,
    totalPages: 1,
  });
  const [productsLoading, setProductsLoading] = useState(true);
  const [productsError, setProductsError] = useState<string | null>(null);
  const [productQtyDrafts, setProductQtyDrafts] = useState<Record<number, number>>({});

  // Invoice item, voucher & checkout actions
  const [itemActionLoading, setItemActionLoading] = useState(false);
  const [itemError, setItemError] = useState<string | null>(null);
  const [voucherAutoRemovedNotice, setVoucherAutoRemovedNotice] = useState<string | null>(null);

  const [voucherInput, setVoucherInput] = useState('');
  const [voucherLoading, setVoucherLoading] = useState(false);
  const [voucherError, setVoucherError] = useState<string | null>(null);
  const [voucherNotice, setVoucherNotice] = useState<string | null>(null);
  const [pendingReplaceVoucher, setPendingReplaceVoucher] = useState<PendingVoucherReplace | null>(null);

  const [confirmLoading, setConfirmLoading] = useState(false);
  const [cancelModalOpen, setCancelModalOpen] = useState(false);
  const [cancelLoading, setCancelLoading] = useState(false);
  const [checkoutError, setCheckoutError] = useState<string | null>(null);
  const [receiptData, setReceiptData] = useState<InvoiceConfirmResponseDTO | null>(null);

  const loadProducts = useCallback(async (search: string, page: number) => {
    setProductsLoading(true);
    setProductsError(null);
    try {
      const res = await searchPosProducts({ search, page, size: PRODUCT_PAGE_SIZE });
      setProducts(res.data);
      setProductPagination(res.pagination);
    } catch (err) {
      setProductsError(parseBackendError(err, 'Unable to load active products.').message);
    } finally {
      setProductsLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadProducts('', 1);
  }, [loadProducts]);

  useEffect(() => {
    const saved = readStoredSession();
    if (!saved) {
      return;
    }
    let active = true;
    void getInvoice(saved.invoiceId)
      .then(fetched => {
        if (!active) {
          return;
        }
        if (fetched.status === InvoiceStatus.DRAFT) {
          setMember(saved.member);
          setInvoice(fetched);
          setSessionNotice(`Restored open draft invoice #${fetched.id}.`);
        } else {
          clearStoredSession();
        }
      })
      .catch(() => {
        if (active) {
          clearStoredSession();
        }
      });

    return () => {
      active = false;
    };
  }, []);

  const resetDraftState = useCallback(() => {
    clearStoredSession();
    setInvoice(null);
    setMember(null);
    setQrInput('');
    setIdentifyError(null);
    setItemError(null);
    setVoucherAutoRemovedNotice(null);
    setVoucherInput('');
    setVoucherError(null);
    setVoucherNotice(null);
    setPendingReplaceVoucher(null);
    setCheckoutError(null);
  }, []);

  const runIdentifyMember = async (code: string) => {
    const trimmed = code.trim();
    if (!trimmed) {
      setIdentifyError('Please enter or scan a customer QR code.');
      return;
    }
    setIdentifying(true);
    setIdentifyError(null);
    setSessionNotice(null);
    try {
      const identified = await identifyMember(trimmed);
      setMember(identified);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to identify member.');
      setIdentifyError(parsed.message);
      setMember(null);
    } finally {
      setIdentifying(false);
    }
  };

  const handleIdentifySubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void runIdentifyMember(qrInput);
  };

  const handleQrDetected = useCallback((scannedCode: string) => {
    setScannerOpen(false);
    setQrInput(scannedCode);
    void runIdentifyMember(scannedCode);
  }, []);

  const handleCreateDraft = async () => {
    if (!member) {
      return;
    }
    setCreatingDraft(true);
    setIdentifyError(null);
    setCheckoutError(null);
    setSessionNotice(null);
    try {
      const draft = await createDraftInvoice(member.memberId);
      const normalized: InvoiceResponseDTO = {
        id: draft.id,
        invoiceNo: null,
        status: draft.status,
        memberId: draft.memberId,
        items: draft.items,
        grossTotal: draft.grossTotal,
        discountAmount: draft.discountAmount,
        total: draft.total,
        voucher: draft.voucher,
      };
      setInvoice(normalized);
      writeStoredSession(normalized.id, member);
    } catch (err) {
      setIdentifyError(parseBackendError(err, 'Unable to create draft invoice.').message);
    } finally {
      setCreatingDraft(false);
    }
  };

  const handleProductSearchSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const nextSearch = searchInput.trim();
    setAppliedSearch(nextSearch);
    void loadProducts(nextSearch, 1);
  };

  const handleProductSearchReset = () => {
    setSearchInput('');
    setAppliedSearch('');
    void loadProducts('', 1);
  };

  const getProductQty = (productId: number): number => {
    const val = productQtyDrafts[productId];
    return typeof val === 'number' && val >= 1 ? val : 1;
  };

  const handleAddProduct = async (productId: number) => {
    if (!invoice) {
      return;
    }
    const qty = getProductQty(productId);
    setItemActionLoading(true);
    setItemError(null);
    setCheckoutError(null);
    try {
      const updated = await addInvoiceItem(invoice.id, productId, qty);
      setInvoice(updated);
      setProductQtyDrafts(prev => ({ ...prev, [productId]: 1 }));
    } catch (err) {
      setItemError(parseBackendError(err, 'Unable to add item to invoice.').message);
    } finally {
      setItemActionLoading(false);
    }
  };

  const handleUpdateItemQty = async (item: InvoiceItemResponseDTO, nextQty: number) => {
    if (!invoice || nextQty < 1) {
      return;
    }
    setItemActionLoading(true);
    setItemError(null);
    setCheckoutError(null);
    try {
      const updated = await updateInvoiceItem(invoice.id, item.id, nextQty);
      setInvoice(updated);
      if (updated.voucherRemoved) {
        setVoucherAutoRemovedNotice(updated.notice ?? 'Voucher removed: invoice no longer meets the minimum amount.');
        setVoucherNotice(null);
      }
    } catch (err) {
      setItemError(parseBackendError(err, 'Unable to update item quantity.').message);
    } finally {
      setItemActionLoading(false);
    }
  };

  const handleRemoveItem = async (itemId: number) => {
    if (!invoice) {
      return;
    }
    setItemActionLoading(true);
    setItemError(null);
    setCheckoutError(null);
    try {
      const updated = await deleteInvoiceItem(invoice.id, itemId);
      setInvoice(updated);
      if (updated.voucherRemoved) {
        setVoucherAutoRemovedNotice(updated.notice ?? 'Voucher removed: invoice no longer meets the minimum amount.');
        setVoucherNotice(null);
      }
    } catch (err) {
      setItemError(parseBackendError(err, 'Unable to remove item from invoice.').message);
    } finally {
      setItemActionLoading(false);
    }
  };

  const executeApplyVoucher = async (code: string, replace: boolean) => {
    if (!invoice) {
      return;
    }
    const trimmedCode = code.trim();
    if (!trimmedCode) {
      setVoucherError('Please enter a voucher code.');
      return;
    }
    setVoucherLoading(true);
    setVoucherError(null);
    setVoucherNotice(null);
    setCheckoutError(null);
    try {
      const applyRes = await applyVoucherToInvoice(invoice.id, trimmedCode, replace);
      const refreshed = await getInvoice(invoice.id);
      setInvoice(refreshed);
      setVoucherInput('');
      setVoucherAutoRemovedNotice(null);
      setPendingReplaceVoucher(null);
      if (applyRes.replacedVoucherCode) {
        setVoucherNotice(`Replaced previous voucher ${applyRes.replacedVoucherCode} with ${trimmedCode}.`);
      } else {
        setVoucherNotice(`Voucher applied (${formatVnd(applyRes.discountAmount)} off).`);
      }
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to apply voucher.');
      if (!replace && parsed.code === 'VOUCHER_ALREADY_APPLIED') {
        const currentCode =
          typeof parsed.details[0]?.currentVoucherCode === 'string'
            ? parsed.details[0].currentVoucherCode
            : (invoice.voucher?.code ?? 'current voucher');
        setPendingReplaceVoucher({ newCode: trimmedCode, currentCode });
      } else {
        setPendingReplaceVoucher(null);
        setVoucherError(formatVoucherErrorMessage(parsed));
      }
    } finally {
      setVoucherLoading(false);
    }
  };

  const handleApplyVoucherSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void executeApplyVoucher(voucherInput, false);
  };

  const handleRemoveVoucher = async () => {
    if (!invoice) {
      return;
    }
    setVoucherLoading(true);
    setVoucherError(null);
    setVoucherNotice(null);
    setCheckoutError(null);
    try {
      const res = await removeVoucherFromInvoice(invoice.id);
      const refreshed = await getInvoice(invoice.id);
      setInvoice(refreshed);
      setVoucherAutoRemovedNotice(null);
      setVoucherNotice(res.message || 'Voucher released.');
    } catch (err) {
      setVoucherError(parseBackendError(err, 'Unable to remove voucher.').message);
    } finally {
      setVoucherLoading(false);
    }
  };

  const handleConfirmPayment = async () => {
    if (!invoice || invoice.items.length === 0) {
      return;
    }
    setConfirmLoading(true);
    setCheckoutError(null);
    try {
      const receipt = await confirmInvoicePayment(invoice.id);
      resetDraftState();
      setSessionNotice(null);
      setReceiptData(receipt);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to confirm invoice payment.');
      if (parsed.code === 'VOUCHER_NO_LONGER_VALID') {
        setCheckoutError(
          'Applied voucher lock expired or is no longer valid. Please remove or re-apply a voucher before confirming payment.',
        );
        void getInvoice(invoice.id)
          .then(setInvoice)
          .catch(() => undefined);
      } else {
        setCheckoutError(parsed.message);
      }
    } finally {
      setConfirmLoading(false);
    }
  };

  const handleConfirmCancelDraft = async () => {
    if (!invoice) {
      return;
    }
    const cancelledId = invoice.id;
    setCancelLoading(true);
    setCheckoutError(null);
    try {
      await cancelDraftInvoice(cancelledId);
      setCancelModalOpen(false);
      resetDraftState();
      setSessionNotice(`Draft invoice #${cancelledId} has been cancelled.`);
    } catch (err) {
      setCancelModalOpen(false);
      setCheckoutError(parseBackendError(err, 'Unable to cancel draft invoice.').message);
    } finally {
      setCancelLoading(false);
    }
  };

  const productColumns: ResponsiveColumn<ProductResponseDTO>[] = [
    {
      key: 'product',
      header: 'Product',
      render(product) {
        return (
          <div>
            <div className="fw-semibold">{product.name}</div>
            <div className="text-muted small">
              <code>{product.code}</code>
              {product.categoryName ? ` · ${product.categoryName}` : ''}
            </div>
          </div>
        );
      },
    },
    {
      key: 'price',
      header: 'Price',
      align: 'end',
      render: product => formatVnd(product.price),
    },
    {
      key: 'qty',
      header: 'Qty',
      align: 'center',
      render(product) {
        return (
          <Form.Control
            type="number"
            size="sm"
            min={1}
            aria-label={`Quantity to add for ${product.name}`}
            value={getProductQty(product.id)}
            disabled={!invoice || itemActionLoading}
            onChange={e => {
              const parsedQty = Number.parseInt((e.target as HTMLInputElement).value, 10);
              setProductQtyDrafts(prev => ({ ...prev, [product.id]: Number.isNaN(parsedQty) || parsedQty < 1 ? 1 : parsedQty }));
            }}
            style={{ width: '4.5rem' }}
            className="mx-auto text-center"
            data-cy={`posProductQtyInput-${product.id}`}
          />
        );
      },
    },
    {
      key: 'action',
      header: 'Action',
      align: 'end',
      render(product) {
        return (
          <Button
            type="button"
            size="sm"
            variant="outline-primary"
            disabled={!invoice || itemActionLoading}
            onClick={() => void handleAddProduct(product.id)}
            data-cy={`posAddProductBtn-${product.id}`}
          >
            <FontAwesomeIcon icon={faCartPlus} className="me-1" aria-hidden="true" />
            Add
          </Button>
        );
      },
    },
  ];

  const invoiceItemColumns: ResponsiveColumn<InvoiceItemResponseDTO>[] = [
    {
      key: 'name',
      header: 'Item',
      render(item) {
        return (
          <div>
            <div className="fw-semibold">{item.productName}</div>
            {item.categoryName ? <div className="text-muted small">{item.categoryName}</div> : null}
          </div>
        );
      },
    },
    {
      key: 'unitPrice',
      header: 'Unit Price',
      align: 'end',
      render: item => formatVnd(item.unitPrice),
    },
    {
      key: 'quantity',
      header: 'Qty',
      align: 'center',
      render(item) {
        return (
          <div className="d-inline-flex align-items-center gap-1">
            <Button
              type="button"
              size="sm"
              variant="outline-secondary"
              aria-label={`Decrease quantity for ${item.productName}`}
              disabled={itemActionLoading || item.quantity <= 1}
              onClick={() => void handleUpdateItemQty(item, item.quantity - 1)}
              data-cy={`posDecQty-${item.id}`}
            >
              <FontAwesomeIcon icon={faMinus} aria-hidden="true" />
            </Button>
            <span className="px-2 fw-semibold" data-cy={`posItemQty-${item.id}`}>
              {item.quantity}
            </span>
            <Button
              type="button"
              size="sm"
              variant="outline-secondary"
              aria-label={`Increase quantity for ${item.productName}`}
              disabled={itemActionLoading}
              onClick={() => void handleUpdateItemQty(item, item.quantity + 1)}
              data-cy={`posIncQty-${item.id}`}
            >
              <FontAwesomeIcon icon={faPlus} aria-hidden="true" />
            </Button>
          </div>
        );
      },
    },
    {
      key: 'lineTotal',
      header: 'Total',
      align: 'end',
      render: item => <span className="fw-semibold">{formatVnd(item.lineTotal)}</span>,
    },
    {
      key: 'remove',
      header: 'Remove',
      align: 'end',
      render(item) {
        return (
          <Button
            type="button"
            size="sm"
            variant="outline-danger"
            aria-label={`Remove ${item.productName}`}
            disabled={itemActionLoading}
            onClick={() => void handleRemoveItem(item.id)}
            data-cy={`posRemoveItem-${item.id}`}
          >
            <FontAwesomeIcon icon={faTrash} aria-hidden="true" />
          </Button>
        );
      },
    },
  ];

  const busyCheckout = confirmLoading || cancelLoading;

  return (
    <div className="d-flex flex-column gap-3" data-cy="posWorkspacePage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Cashier POS Terminal</h1>
          <p className="text-muted mb-0">Identify members, build draft invoices, apply vouchers, and confirm checkout.</p>
        </div>
        {invoice ? (
          <Badge bg="warning" text="dark" className="fs-6 px-3 py-2" data-cy="posDraftBadge">
            Draft Invoice #{invoice.id}
          </Badge>
        ) : null}
      </div>

      {sessionNotice ? (
        <Alert variant="info" dismissible onClose={() => setSessionNotice(null)} className="mb-0" data-cy="posStatusBanner">
          {sessionNotice}
        </Alert>
      ) : null}

      <Row className="g-3">
        <Col lg={6} className="d-flex flex-column gap-3">
          <PosCustomerCard
            qrInput={qrInput}
            identifying={identifying}
            creatingDraft={creatingDraft}
            identifyError={identifyError}
            member={member}
            hasDraftInvoice={invoice !== null}
            onQrInputChange={setQrInput}
            onIdentifySubmit={handleIdentifySubmit}
            onOpenScanner={() => setScannerOpen(true)}
            onFillDemoQr={() => setQrInput(DEMO_MEMBER_QR)}
            onChangeCustomer={() => {
              setMember(null);
              setIdentifyError(null);
            }}
            onCreateDraft={() => void handleCreateDraft()}
          />

          <Card className="shadow-sm border-0">
            <Card.Header className="bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
              <span className="fw-semibold">2. Active Products Catalog</span>
              <Button
                type="button"
                size="sm"
                variant="outline-secondary"
                disabled={productsLoading}
                onClick={() => void loadProducts(appliedSearch, productPagination.page)}
              >
                <FontAwesomeIcon icon={faSync} aria-hidden="true" /> Refresh
              </Button>
            </Card.Header>
            <Card.Body className="d-flex flex-column gap-3">
              {!invoice ? (
                <Alert variant="info" className="mb-0 py-2" data-cy="posNoDraftHint">
                  Identify a customer and click <strong>Start Draft Invoice</strong> before adding products.
                </Alert>
              ) : null}

              <Form onSubmit={handleProductSearchSubmit}>
                <InputGroup>
                  <Form.Control
                    type="text"
                    placeholder="Search products by name or code..."
                    aria-label="Search active products"
                    value={searchInput}
                    onChange={e => setSearchInput((e.target as HTMLInputElement).value)}
                    data-cy="posProductSearchInput"
                  />
                  <Button type="submit" variant="outline-primary" disabled={productsLoading} data-cy="posProductSearchBtn">
                    <FontAwesomeIcon icon={faSearch} aria-hidden="true" /> Search
                  </Button>
                  <Button
                    type="button"
                    variant="outline-secondary"
                    disabled={productsLoading && appliedSearch === ''}
                    onClick={handleProductSearchReset}
                    data-cy="posProductSearchResetBtn"
                  >
                    Reset
                  </Button>
                </InputGroup>
              </Form>

              {productsError ? (
                <Alert variant="danger" className="mb-0">
                  {productsError}
                </Alert>
              ) : null}

              {productsLoading ? (
                <div className="d-flex justify-content-center py-4">
                  <Spinner animation="border" role="status" size="sm" />
                  <span className="ms-2 text-muted">Loading active products...</span>
                </div>
              ) : (
                <>
                  <ResponsiveTable
                    caption="Active products catalog"
                    columns={productColumns}
                    rows={products}
                    getRowKey={product => product.id}
                    emptyMessage="No active products match your search."
                    dataCy="posProductsTable"
                  />
                  <ApiPagination
                    pagination={productPagination}
                    onPageChange={nextPage => void loadProducts(appliedSearch, nextPage)}
                    disabled={productsLoading}
                  />
                </>
              )}
            </Card.Body>
          </Card>
        </Col>

        <Col lg={6} className="d-flex flex-column gap-3">
          <Card className="shadow-sm border-0">
            <Card.Header className="bg-white fw-semibold d-flex justify-content-between align-items-center">
              <span>{invoice ? `3. Draft Invoice Cart (#${invoice.id})` : '3. Draft Invoice Cart'}</span>
              {invoice ? <Badge bg="secondary">{invoice.items.reduce((sum, item) => sum + item.quantity, 0)} items</Badge> : null}
            </Card.Header>
            <Card.Body className="d-flex flex-column gap-3">
              {voucherAutoRemovedNotice ? (
                <Alert
                  variant="warning"
                  dismissible
                  onClose={() => setVoucherAutoRemovedNotice(null)}
                  className="mb-0"
                  data-cy="voucherAutoRemovedNotice"
                >
                  {voucherAutoRemovedNotice}
                </Alert>
              ) : null}

              {itemError ? (
                <Alert variant="danger" dismissible onClose={() => setItemError(null)} className="mb-0" data-cy="posItemError">
                  {itemError}
                </Alert>
              ) : null}

              <ResponsiveTable
                caption="Draft invoice line items"
                columns={invoiceItemColumns}
                rows={invoice?.items ?? []}
                getRowKey={item => item.id}
                emptyMessage={invoice ? 'Cart is empty. Add products from the catalog.' : 'No active draft invoice.'}
                dataCy="posInvoiceItemsTable"
              />

              <hr className="my-1" />

              <PosVoucherSection
                invoice={invoice}
                voucherInput={voucherInput}
                voucherLoading={voucherLoading}
                busyCheckout={busyCheckout}
                voucherNotice={voucherNotice}
                voucherError={voucherError}
                onVoucherInputChange={setVoucherInput}
                onApplySubmit={handleApplyVoucherSubmit}
                onRemoveVoucher={() => void handleRemoveVoucher()}
                onDismissNotice={() => setVoucherNotice(null)}
                onDismissError={() => setVoucherError(null)}
              />

              <hr className="my-1" />

              <dl className="row mb-0 gy-2">
                <dt className="col-6 text-muted">Gross Total</dt>
                <dd className="col-6 text-end fw-semibold mb-0" data-cy="posGrossTotal">
                  {formatVnd(invoice?.grossTotal ?? 0)}
                </dd>

                <dt className="col-6 text-muted">Voucher Discount</dt>
                <dd className="col-6 text-end text-success mb-0" data-cy="posDiscountAmount">
                  -{formatVnd(invoice?.discountAmount ?? 0)}
                </dd>

                <dt className="col-6 fs-5 border-top pt-2">Net Total to Pay</dt>
                <dd className="col-6 text-end fs-5 fw-bold border-top pt-2 mb-0" data-cy="posNetTotal">
                  {formatVnd(invoice?.total ?? 0)}
                </dd>
              </dl>

              {checkoutError ? (
                <Alert variant="danger" dismissible onClose={() => setCheckoutError(null)} className="mb-0" data-cy="posCheckoutError">
                  {checkoutError}
                </Alert>
              ) : null}

              <div className="d-flex flex-wrap justify-content-between gap-2 pt-2">
                <Button
                  type="button"
                  variant="outline-danger"
                  disabled={!invoice || busyCheckout}
                  onClick={() => setCancelModalOpen(true)}
                  data-cy="posCancelDraftBtn"
                >
                  <FontAwesomeIcon icon={faBan} className="me-1" aria-hidden="true" />
                  Cancel Draft
                </Button>
                <Button
                  type="button"
                  variant="success"
                  size="lg"
                  disabled={!invoice || invoice.items.length === 0 || busyCheckout}
                  onClick={() => void handleConfirmPayment()}
                  data-cy="posConfirmPaymentBtn"
                >
                  <FontAwesomeIcon icon={faCheckCircle} className="me-2" aria-hidden="true" />
                  {confirmLoading ? 'Confirming Payment...' : 'Confirm Payment'}
                </Button>
              </div>
            </Card.Body>
          </Card>
        </Col>
      </Row>

      <QrScannerModal open={scannerOpen} onClose={() => setScannerOpen(false)} onDetected={handleQrDetected} />

      <TwoStepConfirmModal
        open={pendingReplaceVoucher !== null}
        title="Replace Applied Voucher"
        message={
          pendingReplaceVoucher
            ? `Invoice already has voucher ${pendingReplaceVoucher.currentCode}. Replace it with ${pendingReplaceVoucher.newCode}?`
            : ''
        }
        confirmLabel="Replace Voucher"
        confirmVariant="warning"
        loading={voucherLoading}
        onConfirm={() => {
          if (pendingReplaceVoucher) {
            void executeApplyVoucher(pendingReplaceVoucher.newCode, true);
          }
        }}
        onCancel={() => {
          if (!voucherLoading) {
            setPendingReplaceVoucher(null);
          }
        }}
        dataCy="posReplaceVoucherDialog"
      />

      <TwoStepConfirmModal
        open={cancelModalOpen}
        title="Cancel Draft Invoice"
        message={
          invoice ? `Are you sure you want to cancel draft invoice #${invoice.id}? Any locked voucher will be released immediately.` : ''
        }
        confirmLabel="Cancel Draft"
        cancelLabel="Keep Draft"
        confirmVariant="danger"
        destructive
        loading={cancelLoading}
        onConfirm={() => void handleConfirmCancelDraft()}
        onCancel={() => {
          if (!cancelLoading) {
            setCancelModalOpen(false);
          }
        }}
        dataCy="posCancelDraftDialog"
      />

      <PosReceiptModal receipt={receiptData} onClose={() => setReceiptData(null)} />
    </div>
  );
};

export default PosWorkspace;
