import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Spinner } from 'react-bootstrap';

import { IconDefinition } from '@fortawesome/fontawesome-svg-core';
import {
  faBan,
  faCheckCircle,
  faClock,
  faHourglassHalf,
  faLayerGroup,
  faQrcode,
  faReceipt,
  faSync,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import QrCodeCard from 'app/shared/components/qr-code-card';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';
import { CustomerVoucherResponseDTO, PaginationDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatDiscountLabel, formatVnd } from 'app/shared/util/format-utils';

import { getCustomerVouchers } from './customer-api';
import './customer-cards.scss';
import { formatDiscountHero, getRewardVisualTheme } from './reward-visuals';

const STATUS_TABS: { key: string; label: string; icon: IconDefinition }[] = [
  { key: '', label: 'All', icon: faLayerGroup },
  { key: VoucherStatus.ACTIVE, label: 'Active', icon: faCheckCircle },
  { key: VoucherStatus.PENDING_USE, label: 'In Use', icon: faHourglassHalf },
  { key: VoucherStatus.USED, label: 'Used', icon: faReceipt },
  { key: VoucherStatus.EXPIRED, label: 'Expired', icon: faClock },
  { key: VoucherStatus.CANCELLED, label: 'Cancelled', icon: faBan },
];

const getStatusBadge = (
  status: VoucherStatus,
): { bg: string; label: string; icon: IconDefinition; stateClass: 'active' | 'pending' | 'used' | 'expired' | 'cancelled' } => {
  switch (status) {
    case VoucherStatus.ACTIVE:
      return { bg: 'success', label: 'ACTIVE', icon: faCheckCircle, stateClass: 'active' };
    case VoucherStatus.PENDING_USE:
      return { bg: 'warning', label: 'In use at checkout', icon: faHourglassHalf, stateClass: 'pending' };
    case VoucherStatus.USED:
      return { bg: 'primary', label: 'USED', icon: faReceipt, stateClass: 'used' };
    case VoucherStatus.EXPIRED:
      return { bg: 'secondary', label: 'EXPIRED', icon: faClock, stateClass: 'expired' };
    case VoucherStatus.CANCELLED:
      return { bg: 'danger', label: 'CANCELLED', icon: faBan, stateClass: 'cancelled' };
    default:
      return { bg: 'secondary', label: status, icon: faClock, stateClass: 'expired' };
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

      <div className="loyalty-filter-bar" role="group" aria-label="Filter vouchers by status">
        {STATUS_TABS.map(tab => {
          const isSelected = statusFilter === tab.key;
          return (
            <button
              key={tab.key || 'ALL'}
              type="button"
              className="loyalty-filter-tab"
              aria-pressed={isSelected}
              onClick={e => {
                setStatusFilter(tab.key);
                if (typeof e.currentTarget.scrollIntoView === 'function') {
                  e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'nearest' });
                }
              }}
            >
              <FontAwesomeIcon icon={tab.icon} aria-hidden="true" />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </div>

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
          <div className="loyalty-card-grid">
            {vouchers.map(voucher => {
              const badge = getStatusBadge(voucher.status);
              const isActive = voucher.status === VoucherStatus.ACTIVE;
              const isPending = voucher.status === VoucherStatus.PENDING_USE;
              const isCancelled = voucher.status === VoucherStatus.CANCELLED;
              const theme = getRewardVisualTheme({
                name: voucher.rewardName,
                discountType: voucher.discountType,
                discountValue: voucher.discountValue,
              });
              const hero = formatDiscountHero(voucher.discountType, voucher.discountValue);

              return (
                <div key={voucher.id} className={`voucher-ticket-shell ${isActive ? 'voucher-ticket-shell--active' : ''}`}>
                  <article
                    className={`voucher-ticket ${theme.themeClass} voucher-ticket--${badge.stateClass}`}
                    data-cy={`voucher-card-${voucher.id}`}
                  >
                    <div className="voucher-ticket__face">
                      <div className="voucher-ticket__top">
                        <div className="voucher-ticket__hero">
                          <span className="voucher-ticket__medallion" aria-hidden="true">
                            <FontAwesomeIcon icon={theme.icon} />
                          </span>
                          <div>
                            <div className="voucher-ticket__discount-value">
                              {hero.value} {hero.unit}
                            </div>
                            <div className="voucher-ticket__category">
                              {theme.categoryLabel} &middot; {theme.discountTypeLabel}
                            </div>
                          </div>
                        </div>
                        <Badge
                          bg={badge.bg}
                          text={badge.bg === 'warning' ? 'dark' : undefined}
                          className="d-inline-flex align-items-center gap-1"
                        >
                          <FontAwesomeIcon icon={badge.icon} aria-hidden="true" />
                          <span>{badge.label}</span>
                        </Badge>
                      </div>

                      <h2 className="h5 mb-0">{voucher.rewardName}</h2>

                      <dl className="voucher-ticket__meta">
                        <div>
                          <dt>Min invoice</dt>
                          <dd>{voucher.minInvoiceAmount > 0 ? formatVnd(voucher.minInvoiceAmount) : 'No minimum'}</dd>
                        </div>
                        <div>
                          <dt>Expires</dt>
                          <dd>{formatBusinessDateTime(voucher.expiryDate)}</dd>
                        </div>
                        {voucher.status === VoucherStatus.USED && voucher.invoiceNo && (
                          <div>
                            <dt>Used on</dt>
                            <dd>
                              {voucher.invoiceNo} ({formatBusinessDateTime(voucher.usedAt)})
                            </dd>
                          </div>
                        )}
                      </dl>
                    </div>

                    <div className="voucher-ticket__perforation" aria-hidden="true" />

                    <footer className="voucher-ticket__stub">
                      {isActive ? (
                        <Button
                          variant="outline-primary"
                          size="sm"
                          className="w-100"
                          onClick={() => setActiveVoucherModal(voucher)}
                          aria-label={`Show Voucher Code for ${voucher.rewardName}`}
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
                        <div className="text-center py-1">
                          <span className="voucher-ticket__code-pill">Code: {voucher.code}</span>
                        </div>
                      )}
                    </footer>
                  </article>
                </div>
              );
            })}
          </div>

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
