import React, { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Card, Col, ProgressBar, Row, Spinner } from 'react-bootstrap';
import { Link } from 'react-router';

import {
  faAward,
  faClockRotateLeft,
  faCoins,
  faExclamationTriangle,
  faGift,
  faReceipt,
  faSync,
  faTicket,
  faWallet,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import QrCodeCard from 'app/shared/components/qr-code-card';
import { CustomerProfileResponseDTO, CustomerTierResponseDTO, WalletBalanceResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateFromInstant, formatPoints, formatVnd } from 'app/shared/util/format-utils';

import { getCustomerProfile, getCustomerTier, getCustomerWallet } from './customer-api';

const getTierVariant = (tierName?: string): string => {
  const normalized = (tierName ?? '').toLowerCase();
  if (normalized.includes('diamond')) {
    return 'info';
  }
  if (normalized.includes('gold')) {
    return 'warning';
  }
  return 'secondary';
};

export const CustomerDashboard = () => {
  const [profile, setProfile] = useState<CustomerProfileResponseDTO | null>(null);
  const [wallet, setWallet] = useState<WalletBalanceResponseDTO | null>(null);
  const [tierData, setTierData] = useState<CustomerTierResponseDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setErrorMessage(null);
    try {
      const [profileRes, walletRes, tierRes] = await Promise.all([getCustomerProfile(), getCustomerWallet(), getCustomerTier()]);
      setProfile(profileRes);
      setWallet(walletRes);
      setTierData(tierRes);
    } catch (err) {
      setErrorMessage(parseBackendError(err, 'Unable to load your loyalty dashboard.').message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadDashboard();
  }, [loadDashboard]);

  if (loading) {
    return (
      <div className="d-flex align-items-center justify-content-center py-5 gap-2" data-cy="customerDashboardLoading">
        <Spinner animation="border" size="sm" role="status" />
        <span>Loading your loyalty profile...</span>
      </div>
    );
  }

  if (errorMessage) {
    return (
      <Alert variant="danger" className="d-flex justify-content-between align-items-center">
        <span>{errorMessage}</span>
        <Button variant="outline-danger" size="sm" onClick={() => void loadDashboard()}>
          <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
          Retry
        </Button>
      </Alert>
    );
  }

  const nextThreshold = tierData?.progress.nextTierThreshold ?? null;
  const currentSpending = tierData?.progress.currentSpending ?? 0;
  const progressPct = nextThreshold && nextThreshold > 0 ? Math.min(100, Math.round((currentSpending / nextThreshold) * 100)) : 100;
  const remainingSpending = nextThreshold && nextThreshold > currentSpending ? nextThreshold - currentSpending : 0;

  return (
    <div className="d-flex flex-column gap-4" data-cy="customerDashboard">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Welcome back, {profile?.name}</h1>
          <p className="text-muted mb-0">
            {profile?.email} &middot; Member since {formatBusinessDateFromInstant(profile?.memberSince)}
          </p>
        </div>
        <Button variant="outline-secondary" size="sm" onClick={() => void loadDashboard()}>
          <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
          Refresh
        </Button>
      </div>

      {tierData?.downgradeWarning && (
        <Alert variant="warning" className="d-flex align-items-start gap-2 mb-0" data-cy="tierDowngradeWarning">
          <FontAwesomeIcon icon={faExclamationTriangle} className="mt-1 flex-shrink-0" aria-hidden="true" />
          <div>
            <strong>Tier Maintenance Warning:</strong> Your accumulated spending during the last {tierData.progress.evaluationPeriodMonths}{' '}
            months ({formatVnd(currentSpending)}) is currently below the <strong>{tierData.tier.name}</strong> tier threshold. Complete a
            purchase before the end-of-day evaluation to keep your current benefits.
          </div>
        </Alert>
      )}

      <Row className="g-3">
        <Col lg={4}>
          <Card className="h-100 shadow-sm border-0 bg-light">
            <Card.Body className="d-flex flex-column justify-content-between gap-3">
              <div className="d-flex justify-content-between align-items-center">
                <span className="fw-semibold text-uppercase small text-muted">Member Identification</span>
                <Badge bg={getTierVariant(profile?.tier)} className="px-2 py-1" data-cy="memberTierBadge">
                  <FontAwesomeIcon icon={faAward} className="me-1" aria-hidden="true" />
                  {profile?.tier ?? tierData?.tier.name}
                </Badge>
              </div>
              {profile?.qrCode && (
                <QrCodeCard
                  value={profile.qrCode}
                  title={`Member #${profile.memberId}`}
                  subtitle="Present this QR pass to the cashier at checkout."
                  dataCy="customerQrPass"
                />
              )}
            </Card.Body>
          </Card>
        </Col>

        <Col lg={8}>
          <Row className="g-3 h-100">
            <Col sm={6}>
              <Card className="h-100 border-primary border-opacity-25 shadow-sm">
                <Card.Body>
                  <div className="d-flex align-items-center gap-2 text-primary small fw-semibold text-uppercase mb-2">
                    <FontAwesomeIcon icon={faWallet} aria-hidden="true" />
                    <span>Available Balance</span>
                  </div>
                  <div className="display-6 fw-bold text-dark" data-cy="walletAvailableBalance">
                    {formatPoints(wallet?.availableBalance)} <span className="fs-6 fw-normal text-muted">pts</span>
                  </div>
                  <div className="mt-3">
                    <Link to="/customer/rewards" className="btn btn-primary btn-sm">
                      <FontAwesomeIcon icon={faGift} className="me-1" aria-hidden="true" />
                      Redeem Points
                    </Link>
                  </div>
                </Card.Body>
              </Card>
            </Col>

            <Col sm={6}>
              <Card className="h-100 shadow-sm">
                <Card.Body className="d-flex flex-column justify-content-between">
                  <div className="d-flex align-items-center gap-2 text-muted small fw-semibold text-uppercase mb-2">
                    <FontAwesomeIcon icon={faCoins} aria-hidden="true" />
                    <span>Lifetime Point Summary</span>
                  </div>
                  <div className="d-flex flex-column gap-2">
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">Total Earned</span>
                      <strong className="text-success" data-cy="walletTotalEarned">
                        +{formatPoints(wallet?.totalEarned)}
                      </strong>
                    </div>
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">Total Redeemed</span>
                      <strong className="text-primary" data-cy="walletTotalRedeemed">
                        -{formatPoints(wallet?.totalRedeemed)}
                      </strong>
                    </div>
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">Total Expired</span>
                      <strong className="text-secondary" data-cy="walletTotalExpired">
                        -{formatPoints(wallet?.totalExpired)}
                      </strong>
                    </div>
                  </div>
                </Card.Body>
              </Card>
            </Col>

            <Col xs={12}>
              <Card className="shadow-sm">
                <Card.Body>
                  <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                    <div>
                      <h2 className="h5 mb-0">
                        Current Tier: <span className="text-primary">{tierData?.tier.name}</span> ({tierData?.tier.pointMultiplier}x points)
                      </h2>
                      <div className="text-muted small mt-1">{tierData?.tier.benefits || 'Standard loyalty benefits'}</div>
                    </div>
                    <Badge bg="light" text="dark" className="border">
                      {tierData?.progress.evaluationPeriodMonths}-month window
                    </Badge>
                  </div>

                  {tierData?.progress.nextTierName && nextThreshold ? (
                    <div className="mt-3">
                      <div className="d-flex flex-wrap justify-content-between small mb-1 gap-2">
                        <span>
                          Spending: <strong>{formatVnd(currentSpending)}</strong> ({progressPct}%)
                        </span>
                        <span>
                          Next tier: <strong>{tierData.progress.nextTierName}</strong> ({formatVnd(nextThreshold)})
                        </span>
                      </div>
                      <ProgressBar
                        now={progressPct}
                        variant={tierData.downgradeWarning ? 'warning' : 'success'}
                        aria-label={`Progress toward ${tierData.progress.nextTierName} tier`}
                        style={{ height: '0.65rem' }}
                      />
                      <div className="text-muted small mt-1">
                        {remainingSpending > 0
                          ? `Spend ${formatVnd(remainingSpending)} more to unlock ${tierData.progress.nextTierName}.`
                          : `Threshold reached for ${tierData.progress.nextTierName}!`}
                      </div>
                    </div>
                  ) : (
                    <Alert variant="info" className="mt-3 mb-0 py-2">
                      You have reached the highest tier ({tierData?.tier.name}) with accumulated spending of{' '}
                      <strong>{formatVnd(currentSpending)}</strong>.
                    </Alert>
                  )}
                </Card.Body>
              </Card>
            </Col>
          </Row>
        </Col>
      </Row>

      <Row className="g-3">
        <Col sm={6} lg={3}>
          <Card as={Link} to="/customer/rewards" className="h-100 text-decoration-none text-dark shadow-sm border-hover">
            <Card.Body className="d-flex align-items-center gap-3">
              <div className="p-3 rounded-circle bg-primary bg-opacity-10 text-primary">
                <FontAwesomeIcon icon={faGift} size="lg" aria-hidden="true" />
              </div>
              <div>
                <div className="fw-semibold">Rewards Catalog</div>
                <div className="text-muted small">Exchange points for discount vouchers</div>
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col sm={6} lg={3}>
          <Card as={Link} to="/customer/vouchers" className="h-100 text-decoration-none text-dark shadow-sm border-hover">
            <Card.Body className="d-flex align-items-center gap-3">
              <div className="p-3 rounded-circle bg-success bg-opacity-10 text-success">
                <FontAwesomeIcon icon={faTicket} size="lg" aria-hidden="true" />
              </div>
              <div>
                <div className="fw-semibold">My Vouchers</div>
                <div className="text-muted small">View active codes &amp; checkout status</div>
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col sm={6} lg={3}>
          <Card as={Link} to="/customer/ledger" className="h-100 text-decoration-none text-dark shadow-sm border-hover">
            <Card.Body className="d-flex align-items-center gap-3">
              <div className="p-3 rounded-circle bg-info bg-opacity-10 text-info">
                <FontAwesomeIcon icon={faClockRotateLeft} size="lg" aria-hidden="true" />
              </div>
              <div>
                <div className="fw-semibold">Point Ledger</div>
                <div className="text-muted small">Track earned, redeemed &amp; expired lots</div>
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col sm={6} lg={3}>
          <Card as={Link} to="/customer/invoices" className="h-100 text-decoration-none text-dark shadow-sm border-hover">
            <Card.Body className="d-flex align-items-center gap-3">
              <div className="p-3 rounded-circle bg-warning bg-opacity-10 text-warning">
                <FontAwesomeIcon icon={faReceipt} size="lg" aria-hidden="true" />
              </div>
              <div>
                <div className="fw-semibold">Purchase History</div>
                <div className="text-muted small">Inspect paid store receipts</div>
              </div>
            </Card.Body>
          </Card>
        </Col>
      </Row>
    </div>
  );
};

export default CustomerDashboard;
