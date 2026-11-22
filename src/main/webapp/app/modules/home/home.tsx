import './home.scss';

import React from 'react';
import { Card, Col, Row } from 'react-bootstrap';
import { Link, Navigate } from 'react-router';

import {
  faAward,
  faCashRegister,
  faChartLine,
  faCheckCircle,
  faGift,
  faQrcode,
  faSignInAlt,
  faStar,
  faUserPlus,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppSelector } from 'app/config/store';
import { getRoleHomePath } from 'app/shared/auth/role-home';

interface FeatureHighlight {
  key: string;
  icon: typeof faGift;
  iconVariantClass: string;
  title: string;
  description: string;
}

const FEATURE_HIGHLIGHTS: FeatureHighlight[] = [
  {
    key: 'vouchers',
    icon: faGift,
    iconVariantClass: 'loyalty-feature-icon--indigo',
    title: 'Instant Voucher Redemption',
    description: 'Exchange points for fixed or percentage vouchers backed by idempotent checkout locks.',
  },
  {
    key: 'tiers',
    icon: faAward,
    iconVariantClass: 'loyalty-feature-icon--amber',
    title: 'Multi-Tier Progression',
    description: 'Advance through Silver, Gold, and Diamond tiers for higher earning multipliers.',
  },
  {
    key: 'pos',
    icon: faCashRegister,
    iconVariantClass: 'loyalty-feature-icon--emerald',
    title: 'Real-Time Store POS',
    description: 'Identify customers by QR pass and confirm itemized invoices with automated point grants.',
  },
  {
    key: 'reports',
    icon: faChartLine,
    iconVariantClass: 'loyalty-feature-icon--sky',
    title: 'Audit-Ready Reporting',
    description: 'Full FIFO point ledger transparency, store revenue charts, and immutable audit trails.',
  },
];

export const Home = () => {
  const isAuthenticated = useAppSelector(state => state.authentication.isAuthenticated);
  const account = useAppSelector(state => state.authentication.account);

  if (isAuthenticated) {
    const roleHome = getRoleHomePath(account.authorities);
    if (roleHome !== '/') {
      return <Navigate to={roleHome} replace />;
    }
  }

  return (
    <div className="loyalty-landing py-2" data-cy="landingPage">
      <section className="loyalty-hero">
        <Row className="align-items-center g-4 g-lg-5">
          <Col lg={7}>
            <div className="loyalty-hero__eyebrow mb-3">
              <FontAwesomeIcon icon={faStar} aria-hidden="true" />
              <span>Retail Loyalty &amp; Reward Points Platform</span>
            </div>

            <h1 className="loyalty-hero__title mb-3">Earn Points, Unlock Tiers, and Redeem Instant Vouchers</h1>

            <p className="loyalty-hero__subtitle mb-4">
              Manage your personal QR membership pass, track your FIFO point ledger, redeem rewards, and streamline in-store POS checkout
              across every branch.
            </p>

            <div className="loyalty-hero__actions d-flex flex-wrap gap-2 mb-4">
              <Link to="/login" className="btn btn-primary btn-lg px-4" data-cy="homeSignInBtn">
                <FontAwesomeIcon icon={faSignInAlt} className="me-2" aria-hidden="true" />
                Sign In
              </Link>
              <Link to="/account/register" className="btn btn-outline-primary btn-lg px-4" data-cy="homeRegisterBtn">
                <FontAwesomeIcon icon={faUserPlus} className="me-2" aria-hidden="true" />
                Create Customer Account
              </Link>
            </div>

            <div className="loyalty-hero__highlights">
              <span>
                <FontAwesomeIcon icon={faCheckCircle} className="text-success me-1" aria-hidden="true" />
                Digital QR Pass
              </span>
              <span>
                <FontAwesomeIcon icon={faCheckCircle} className="text-success me-1" aria-hidden="true" />
                FIFO Point Accounting
              </span>
              <span>
                <FontAwesomeIcon icon={faCheckCircle} className="text-success me-1" aria-hidden="true" />
                Atomic POS Vouchers
              </span>
            </div>
          </Col>

          <Col lg={5}>
            <div className="loyalty-demo-card" aria-label="Digital loyalty pass preview">
              <div className="loyalty-demo-card__header d-flex justify-content-between align-items-start gap-2 mb-3">
                <div>
                  <div className="small text-white-50 text-uppercase fw-semibold">Digital Membership Pass</div>
                  <div className="h5 mb-0 fw-bold text-white mt-1">Minh Anh Nguyen</div>
                </div>
                <span className="loyalty-demo-card__tier">
                  <FontAwesomeIcon icon={faAward} aria-hidden="true" />
                  Gold Tier &middot; 1.2x
                </span>
              </div>

              <div className="d-flex align-items-center justify-content-between gap-3 my-3">
                <div>
                  <div className="small text-white-50">Available Balance</div>
                  <div className="display-6 fw-bold tabular-nums text-white mb-0">
                    2,450 <span className="fs-6 fw-normal text-white-50">pts</span>
                  </div>
                </div>
                <div className="loyalty-demo-card__qr" aria-hidden="true">
                  <FontAwesomeIcon icon={faQrcode} size="2x" />
                </div>
              </div>

              <div className="loyalty-demo-card__perk">
                <span>
                  <FontAwesomeIcon icon={faGift} className="me-2 text-warning" aria-hidden="true" />
                  Active Reward: <strong>50.000 ₫ Off</strong>
                </span>
                <span className="text-white-50 tabular-nums">MEM-000001</span>
              </div>
            </div>
          </Col>
        </Row>
      </section>

      <Row className="g-3">
        {FEATURE_HIGHLIGHTS.map(feature => (
          <Col sm={6} lg={3} key={feature.key}>
            <Card className="loyalty-feature-card">
              <Card.Body className="p-4">
                <div className={`loyalty-feature-icon ${feature.iconVariantClass}`} aria-hidden="true">
                  <FontAwesomeIcon icon={feature.icon} />
                </div>
                <h2 className="h6 fw-bold mb-2">{feature.title}</h2>
                <p className="text-muted small mb-0">{feature.description}</p>
              </Card.Body>
            </Card>
          </Col>
        ))}
      </Row>
    </div>
  );
};

export default Home;
