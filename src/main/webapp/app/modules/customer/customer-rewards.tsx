import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Spinner } from 'react-bootstrap';
import { Link } from 'react-router';

import { faBan, faCheckCircle, faCoins, faFire, faGift, faLock, faSync, faTicket } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import QrCodeCard from 'app/shared/components/qr-code-card';
import { PaginationDTO, RedeemRewardResponseDTO, RewardResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatDiscountLabel, formatPoints, formatVnd, generateIdempotencyKey } from 'app/shared/util/format-utils';

import { getActiveRewards, getCustomerWallet, redeemReward } from './customer-api';
import './customer-cards.scss';
import { formatDiscountHero, getRewardVisualTheme } from './reward-visuals';

export const CustomerRewards = () => {
  const [rewards, setRewards] = useState<RewardResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 12, totalElements: 0, totalPages: 1 });
  const [availableBalance, setAvailableBalance] = useState<number>(0);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const [selectedReward, setSelectedReward] = useState<RewardResponseDTO | null>(null);
  const [idempotencyKey, setIdempotencyKey] = useState<string | null>(null);
  const [redeeming, setRedeeming] = useState(false);
  const [redeemError, setRedeemError] = useState<string | null>(null);
  const [redeemResult, setRedeemResult] = useState<RedeemRewardResponseDTO | null>(null);

  const loadCatalog = useCallback(async (page: number, size: number) => {
    setLoading(true);
    setErrorMessage(null);
    try {
      const [catalogRes, walletRes] = await Promise.all([getActiveRewards(page, size), getCustomerWallet()]);
      setRewards(catalogRes.data);
      setPagination(catalogRes.pagination);
      setAvailableBalance(walletRes.availableBalance);
    } catch (err) {
      setErrorMessage(parseBackendError(err, 'Unable to load rewards catalog.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadCatalog(pagination.page, pagination.size);
  }, []);

  const openConfirmModal = (reward: RewardResponseDTO) => {
    setSelectedReward(reward);
    setIdempotencyKey(generateIdempotencyKey());
    setRedeemError(null);
  };

  const closeConfirmModal = () => {
    if (redeeming) {
      return;
    }
    setSelectedReward(null);
    setIdempotencyKey(null);
    setRedeemError(null);
  };

  const handleConfirmRedeem = async () => {
    if (!selectedReward || !idempotencyKey) {
      return;
    }
    setRedeeming(true);
    setRedeemError(null);
    try {
      const result = await redeemReward(selectedReward.id, idempotencyKey);
      setSelectedReward(null);
      setIdempotencyKey(null);
      setRedeemResult(result);
      await loadCatalog(pagination.page, pagination.size);
    } catch (err) {
      const parsed = parseBackendError(err, 'Redemption failed.');
      setRedeemError(parsed.message);
      if (!parsed.isNetworkOrServerError) {
        // Failed business checks were rolled back without saving an idempotency key; prepare a fresh key for a new attempt.
        setIdempotencyKey(generateIdempotencyKey());
        void loadCatalog(pagination.page, pagination.size);
      }
    } finally {
      setRedeeming(false);
    }
  };

  return (
    <div className="d-flex flex-column gap-3" data-cy="customerRewardsPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Rewards Catalog</h1>
          <p className="text-muted mb-0">Redeem your points for instant discount vouchers.</p>
        </div>
        <div className="loyalty-page-toolbar d-flex align-items-center gap-2">
          <Badge bg="primary" className="fs-6 px-3 py-2" data-cy="rewardsWalletBalance">
            <FontAwesomeIcon icon={faCoins} className="me-2" aria-hidden="true" />
            Balance: {formatPoints(availableBalance)} pts
          </Badge>
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => void loadCatalog(pagination.page, pagination.size)}
            disabled={loading}
          >
            <FontAwesomeIcon icon={faSync} aria-hidden="true" /> Refresh
          </Button>
        </div>
      </div>

      {errorMessage && (
        <Alert variant="danger" className="d-flex justify-content-between align-items-center">
          <span>{errorMessage}</span>
          <Button variant="outline-danger" size="sm" onClick={() => void loadCatalog(pagination.page, pagination.size)}>
            Retry
          </Button>
        </Alert>
      )}

      {loading ? (
        <div className="d-flex align-items-center justify-content-center py-5 gap-2">
          <Spinner animation="border" size="sm" role="status" />
          <span>Loading rewards...</span>
        </div>
      ) : rewards.length === 0 ? (
        <Alert variant="info">No active rewards are currently available.</Alert>
      ) : (
        <>
          <div className="loyalty-card-grid">
            {rewards.map(reward => {
              const outOfStock = reward.stockQuantity <= 0;
              const lowStock = !outOfStock && reward.stockQuantity <= 5;
              const notEnoughPoints = availableBalance < reward.pointsRequired;
              const disabled = outOfStock || notEnoughPoints;
              const theme = getRewardVisualTheme({
                name: reward.name,
                description: reward.description,
                discountType: reward.discountType,
                discountValue: reward.discountValue,
                pointsRequired: reward.pointsRequired,
              });
              const hero = formatDiscountHero(reward.discountType, reward.discountValue);
              const stateClass = outOfStock ? 'reward-card--unavailable' : notEnoughPoints ? 'reward-card--locked' : 'reward-card--ready';

              return (
                <article key={reward.id} className={`reward-card ${theme.themeClass} ${stateClass}`} data-cy={`reward-card-${reward.id}`}>
                  <div className={`reward-card__banner ${theme.patternClass}`}>
                    <div className="reward-card__banner-inner">
                      <div className="reward-card__top-row">
                        <span className="reward-card__category-chip">
                          <FontAwesomeIcon icon={theme.icon} aria-hidden="true" />
                          <span>{theme.categoryLabel}</span>
                        </span>
                        {outOfStock ? (
                          <Badge bg="danger" className="d-inline-flex align-items-center gap-1">
                            <FontAwesomeIcon icon={faBan} aria-hidden="true" />
                            <span>Out of stock</span>
                          </Badge>
                        ) : lowStock ? (
                          <Badge bg="warning" text="dark" className="d-inline-flex align-items-center gap-1">
                            <FontAwesomeIcon icon={faFire} aria-hidden="true" />
                            <span>Only {reward.stockQuantity} left</span>
                          </Badge>
                        ) : (
                          <Badge bg="light" text="dark" className="border">
                            {reward.stockQuantity} left
                          </Badge>
                        )}
                      </div>

                      <div className="reward-card__hero-row">
                        <span className="reward-card__medallion" aria-hidden="true">
                          <FontAwesomeIcon icon={theme.icon} />
                        </span>
                        <div className="reward-card__discount">
                          <span className="reward-card__discount-value">{hero.value}</span>
                          <span className="reward-card__discount-unit">{hero.unit}</span>
                        </div>
                        <span className="reward-card__type-pill">{theme.discountTypeLabel}</span>
                      </div>
                    </div>
                  </div>

                  <div className="reward-card__body">
                    <header>
                      <h2 className="h5 mb-1">{reward.name}</h2>
                      {reward.description && <p className="text-muted small mb-0">{reward.description}</p>}
                    </header>

                    <dl className="reward-card__meta">
                      <div>
                        <dt>Minimum invoice</dt>
                        <dd>{reward.minInvoiceAmount > 0 ? formatVnd(reward.minInvoiceAmount) : 'No minimum'}</dd>
                      </div>
                      <div>
                        <dt>Validity</dt>
                        <dd>{reward.validityDays} days</dd>
                      </div>
                    </dl>
                  </div>

                  <footer className="reward-card__footer">
                    <div>
                      <div className="text-muted small">Cost</div>
                      <div className="reward-card__cost-value">{formatPoints(reward.pointsRequired)} pts</div>
                    </div>
                    <Button
                      variant={disabled ? 'outline-secondary' : 'primary'}
                      disabled={disabled}
                      onClick={() => openConfirmModal(reward)}
                      aria-label={!disabled ? `Redeem ${reward.name}` : undefined}
                      data-cy={`redeem-btn-${reward.id}`}
                    >
                      <FontAwesomeIcon icon={outOfStock ? faBan : notEnoughPoints ? faLock : faGift} className="me-1" aria-hidden="true" />
                      {outOfStock
                        ? 'Out of stock'
                        : notEnoughPoints
                          ? `Need ${formatPoints(reward.pointsRequired - availableBalance)} more`
                          : 'Redeem'}
                    </Button>
                  </footer>
                </article>
              );
            })}
          </div>

          <ApiPagination
            pagination={pagination}
            disabled={loading}
            onPageChange={nextPage => void loadCatalog(nextPage, pagination.size)}
            onSizeChange={nextSize => void loadCatalog(1, nextSize)}
          />
        </>
      )}

      <NativeModalDialog
        open={selectedReward !== null}
        title="Confirm Reward Redemption"
        onClose={closeConfirmModal}
        closedBy={redeeming ? 'none' : 'closerequest'}
        size="sm"
        dataCy="redeemConfirmDialog"
        footer={
          <>
            <Button variant="outline-secondary" type="button" onClick={closeConfirmModal} disabled={redeeming}>
              Cancel
            </Button>
            <Button
              variant="primary"
              type="button"
              onClick={() => void handleConfirmRedeem()}
              disabled={redeeming}
              autoFocus
              data-cy="confirmRedeemBtn"
            >
              {redeeming ? 'Redeeming...' : 'Confirm Redemption'}
            </Button>
          </>
        }
      >
        {selectedReward && (
          <div className="d-flex flex-column gap-2">
            {redeemError && (
              <Alert variant="danger" className="mb-2" data-cy="redeemErrorAlert">
                {redeemError}
              </Alert>
            )}
            <p className="mb-1">
              You are about to redeem <strong>{selectedReward.name}</strong> (
              {formatDiscountLabel(selectedReward.discountType, selectedReward.discountValue)}).
            </p>
            <div className="p-3 bg-light rounded border small d-flex flex-column gap-1">
              <div className="d-flex justify-content-between">
                <span>Current Balance</span>
                <strong>{formatPoints(availableBalance)} pts</strong>
              </div>
              <div className="d-flex justify-content-between text-danger">
                <span>Points Cost</span>
                <strong>-{formatPoints(selectedReward.pointsRequired)} pts</strong>
              </div>
              <div className="d-flex justify-content-between border-top pt-1 mt-1">
                <span>Remaining Balance</span>
                <strong>{formatPoints(Math.max(0, availableBalance - selectedReward.pointsRequired))} pts</strong>
              </div>
            </div>
          </div>
        )}
      </NativeModalDialog>

      <NativeModalDialog
        open={redeemResult !== null}
        title="Voucher Issued!"
        onClose={() => setRedeemResult(null)}
        closedBy="any"
        size="sm"
        dataCy="redeemSuccessDialog"
        footer={
          <>
            <Link to="/customer/vouchers" className="btn btn-outline-primary" onClick={() => setRedeemResult(null)}>
              <FontAwesomeIcon icon={faTicket} className="me-1" aria-hidden="true" />
              View My Vouchers
            </Link>
            <Button variant="primary" type="button" onClick={() => setRedeemResult(null)} autoFocus>
              Done
            </Button>
          </>
        }
      >
        {redeemResult && (
          <div className="d-flex flex-column gap-3 text-center">
            <Alert variant="success" className="mb-0 py-2 d-flex align-items-center justify-content-center gap-2">
              <FontAwesomeIcon icon={faCheckCircle} aria-hidden="true" />
              <span>Spent {formatPoints(redeemResult.pointsSpent)} points</span>
            </Alert>
            <QrCodeCard
              value={redeemResult.voucherCode}
              title="Your Voucher Code"
              subtitle={`Valid until ${formatBusinessDateTime(redeemResult.expiryDate)}`}
              dataCy="issuedVoucherQr"
            />
          </div>
        )}
      </NativeModalDialog>
    </div>
  );
};

export default CustomerRewards;
