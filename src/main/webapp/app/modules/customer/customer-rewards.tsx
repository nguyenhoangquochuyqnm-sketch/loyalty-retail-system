import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Row, Spinner } from 'react-bootstrap';
import { Link } from 'react-router';

import { faCheckCircle, faCoins, faGift, faSync, faTicket } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import QrCodeCard from 'app/shared/components/qr-code-card';
import { PaginationDTO, RedeemRewardResponseDTO, RewardResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatDiscountLabel, formatPoints, formatVnd, generateIdempotencyKey } from 'app/shared/util/format-utils';

import { getActiveRewards, getCustomerWallet, redeemReward } from './customer-api';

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
        <div className="d-flex align-items-center gap-2">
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
          <Row className="g-3">
            {rewards.map(reward => {
              const outOfStock = reward.stockQuantity <= 0;
              const notEnoughPoints = availableBalance < reward.pointsRequired;
              const disabled = outOfStock || notEnoughPoints;

              return (
                <Col key={reward.id} md={6} xl={4}>
                  <Card className="h-100 shadow-sm" data-cy={`reward-card-${reward.id}`}>
                    <Card.Body className="d-flex flex-column justify-content-between gap-3">
                      <div>
                        <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
                          <Badge bg="success">{formatDiscountLabel(reward.discountType, reward.discountValue)}</Badge>
                          <Badge bg={outOfStock ? 'danger' : 'light'} text={outOfStock ? undefined : 'dark'} className="border">
                            {outOfStock ? 'Out of stock' : `${reward.stockQuantity} left`}
                          </Badge>
                        </div>
                        <h2 className="h5 card-title mb-1">{reward.name}</h2>
                        {reward.description && <p className="text-muted small mb-2">{reward.description}</p>}
                        <ul className="list-unstyled small text-muted mb-0 d-flex flex-column gap-1">
                          <li>
                            Minimum invoice:{' '}
                            <strong>{reward.minInvoiceAmount > 0 ? formatVnd(reward.minInvoiceAmount) : 'No minimum'}</strong>
                          </li>
                          <li>
                            Validity after redemption: <strong>{reward.validityDays} days</strong>
                          </li>
                        </ul>
                      </div>

                      <div className="border-top pt-3 d-flex justify-content-between align-items-center gap-2">
                        <div>
                          <div className="text-muted small">Cost</div>
                          <div className="fw-bold text-primary fs-5">{formatPoints(reward.pointsRequired)} pts</div>
                        </div>
                        <Button
                          variant={disabled ? 'outline-secondary' : 'primary'}
                          disabled={disabled}
                          onClick={() => openConfirmModal(reward)}
                          data-cy={`redeem-btn-${reward.id}`}
                        >
                          <FontAwesomeIcon icon={faGift} className="me-1" aria-hidden="true" />
                          {outOfStock
                            ? 'Out of stock'
                            : notEnoughPoints
                              ? `Need ${formatPoints(reward.pointsRequired - availableBalance)} more`
                              : 'Redeem'}
                        </Button>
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
