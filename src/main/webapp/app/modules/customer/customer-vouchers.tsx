import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Nav, Row, Spinner } from 'react-bootstrap';

import { faQrcode, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import QrCodeCard from 'app/shared/components/qr-code-card';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';
import { CustomerVoucherResponseDTO, PaginationDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatDiscountLabel, formatVnd } from 'app/shared/util/format-utils';

import { getCustomerVouchers } from './customer-api';

const STATUS_TABS: { key: string; label: string }[] = [
  { key: '', label: 'All' },
  { key: VoucherStatus.ACTIVE, label: 'Active' },
  { key: VoucherStatus.PENDING_USE, label: 'In Use' },
  { key: VoucherStatus.USED, label: 'Used' },
  { key: VoucherStatus.EXPIRED, label: 'Expired' },
  { key: VoucherStatus.CANCELLED, label: 'Cancelled' },
];

const getStatusBadge = (status: VoucherStatus): { bg: string; label: string } => {
  switch (status) {
    case VoucherStatus.ACTIVE:
      return { bg: 'success', label: 'ACTIVE' };
    case VoucherStatus.PENDING_USE:
      return { bg: 'warning', label: 'In use at checkout' };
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

export const CustomerVouchers = () => {
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [vouchers, setVouchers] = useState<CustomerVoucherResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 12, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [activeVoucherModal, setActiveVoucherModal] = useState<CustomerVoucherResponseDTO | null>(null);

  const loadVouchers = useCallback(async (status: string, page: number, size: number) => {
    setLoading(true);
    setErrorMessage(null);
    try {
      const res = await getCustomerVouchers({ status: status || undefined, page, size });
      setVouchers(res.data);
      setPagination(res.pagination);
    } catch (err) {
      setErrorMessage(parseBackendError(err, 'Unable to load your vouchers.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadVouchers(statusFilter, 1, pagination.size);
  }, [statusFilter]);

  return (
    <div className="d-flex flex-column gap-3" data-cy="customerVouchersPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">My Vouchers</h1>
          <p className="text-muted mb-0">Tap an active voucher to present its code at the POS counter.</p>
        </div>
        <Button
          variant="outline-secondary"
          size="sm"
          onClick={() => void loadVouchers(statusFilter, pagination.page, pagination.size)}
          disabled={loading}
        >
          <FontAwesomeIcon icon={faSync} aria-hidden="true" /> Refresh
        </Button>
      </div>

      <Nav variant="pills" className="gap-1 flex-wrap" aria-label="Filter vouchers by status">
        {STATUS_TABS.map(tab => (
          <Nav.Item key={tab.key || 'ALL'}>
            <Nav.Link active={statusFilter === tab.key} onClick={() => setStatusFilter(tab.key)} as="button" type="button">
              {tab.label}
            </Nav.Link>
          </Nav.Item>
        ))}
      </Nav>

      {errorMessage && <Alert variant="danger">{errorMessage}</Alert>}

      {loading ? (
        <div className="d-flex align-items-center justify-content-center py-5 gap-2">
          <Spinner animation="border" size="sm" role="status" />
          <span>Loading vouchers...</span>
        </div>
      ) : vouchers.length === 0 ? (
        <Alert variant="info">No vouchers found for the selected filter.</Alert>
      ) : (
        <>
          <Row className="g-3">
            {vouchers.map(voucher => {
              const badge = getStatusBadge(voucher.status);
              const isActive = voucher.status === VoucherStatus.ACTIVE;
              const isPending = voucher.status === VoucherStatus.PENDING_USE;
              const isCancelled = voucher.status === VoucherStatus.CANCELLED;

              return (
                <Col key={voucher.id} md={6} xl={4}>
                  <Card className={`h-100 shadow-sm ${!isActive ? 'bg-light' : ''}`} data-cy={`voucher-card-${voucher.id}`}>
                    <Card.Body className="d-flex flex-column justify-content-between gap-3">
                      <div>
                        <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
                          <Badge bg={isActive ? 'success' : 'secondary'}>
                            {formatDiscountLabel(voucher.discountType, voucher.discountValue)}
                          </Badge>
                          <Badge bg={badge.bg} text={badge.bg === 'warning' ? 'dark' : undefined}>
                            {badge.label}
                          </Badge>
                        </div>

                        <h2 className="h5 mb-1">{voucher.rewardName}</h2>
                        <div className="small text-muted d-flex flex-column gap-1 mt-2">
                          <div>
                            Min invoice:{' '}
                            <strong>{voucher.minInvoiceAmount > 0 ? formatVnd(voucher.minInvoiceAmount) : 'No minimum'}</strong>
                          </div>
                          <div>
                            Expires: <strong>{formatBusinessDateTime(voucher.expiryDate)}</strong>
                          </div>
                          {voucher.status === VoucherStatus.USED && voucher.invoiceNo && (
                            <div>
                              Used on <strong>{voucher.invoiceNo}</strong> ({formatBusinessDateTime(voucher.usedAt)})
                            </div>
                          )}
                        </div>
                      </div>

                      <div className="border-top pt-2">
                        {isActive ? (
                          <Button
                            variant="outline-primary"
                            size="sm"
                            className="w-100"
                            onClick={() => setActiveVoucherModal(voucher)}
                            data-cy={`show-voucher-btn-${voucher.id}`}
                          >
                            <FontAwesomeIcon icon={faQrcode} className="me-1" aria-hidden="true" />
                            Show Voucher Code
                          </Button>
                        ) : isPending ? (
                          <div className="text-warning-emphasis small fw-semibold text-center py-1">
                            In use at checkout — code view disabled
                          </div>
                        ) : isCancelled ? (
                          <div className="text-danger small text-center py-1">Cancelled — detail view disabled</div>
                        ) : (
                          <div className="text-muted small text-center py-1">Code: {voucher.code}</div>
                        )}
                      </div>
                    </Card.Body>
                  </Card>
                </Col>
              );
            })}
          </Row>

          <ApiPagination
            pagination={pagination}
            disabled={loading}
            onPageChange={nextPage => void loadVouchers(statusFilter, nextPage, pagination.size)}
            onSizeChange={nextSize => void loadVouchers(statusFilter, 1, nextSize)}
          />
        </>
      )}

      <NativeModalDialog
        open={activeVoucherModal !== null}
        title={activeVoucherModal?.rewardName ?? 'Voucher Code'}
        onClose={() => setActiveVoucherModal(null)}
        closedBy="any"
        size="sm"
        dataCy="voucherCodeDialog"
        footer={
          <Button variant="primary" type="button" onClick={() => setActiveVoucherModal(null)} autoFocus>
            Close
          </Button>
        }
      >
        {activeVoucherModal && (
          <div className="d-flex flex-column gap-3">
            <div className="text-center">
              <Badge bg="success" className="fs-6 px-3 py-2">
                {formatDiscountLabel(activeVoucherModal.discountType, activeVoucherModal.discountValue)}
              </Badge>
            </div>
            <QrCodeCard
              value={activeVoucherModal.code}
              size={180}
              subtitle={`Min spend: ${
                activeVoucherModal.minInvoiceAmount > 0 ? formatVnd(activeVoucherModal.minInvoiceAmount) : 'None'
              } · Expires: ${formatBusinessDateTime(activeVoucherModal.expiryDate)}`}
            />
          </div>
        )}
      </NativeModalDialog>
    </div>
  );
};

export default CustomerVouchers;
