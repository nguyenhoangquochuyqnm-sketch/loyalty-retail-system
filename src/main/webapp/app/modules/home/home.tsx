import './home.scss';

import React from 'react';
import { Card, Col, Row } from 'react-bootstrap';
import { Link, Navigate } from 'react-router';

import { faAward, faCashRegister, faChartLine, faGift, faSignInAlt, faUserPlus } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppSelector } from 'app/config/store';
import { getRoleHomePath } from 'app/shared/auth/role-home';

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
    <div className="py-3" data-cy="landingPage">
      <Card className="border-0 bg-light shadow-sm mb-4">
        <Card.Body className="p-4 p-md-5">
          <Row className="align-items-center g-4">
            <Col lg={7}>
              <span className="badge bg-primary mb-2">Retail Loyalty &amp; Reward Points Platform</span>
              <h1 className="display-5 fw-bold mb-3">Earn Points, Unlock Tiers, and Redeem Instant Vouchers</h1>
              <p className="lead text-muted mb-4">
                Manage your personal QR membership pass, track your FIFO point ledger, redeem rewards, and streamline in-store POS checkout
                across every branch.
              </p>
              <div className="d-flex flex-wrap gap-2">
                <Link to="/login" className="btn btn-primary btn-lg" data-cy="homeSignInBtn">
                  <FontAwesomeIcon icon={faSignInAlt} className="me-2" aria-hidden="true" />
                  Sign In
                </Link>
                <Link to="/account/register" className="btn btn-outline-primary btn-lg" data-cy="homeRegisterBtn">
                  <FontAwesomeIcon icon={faUserPlus} className="me-2" aria-hidden="true" />
                  Create Customer Account
                </Link>
              </div>
            </Col>
            <Col lg={5}>
              <Card className="border shadow-sm bg-white">
                <Card.Body className="p-3">
                  <h2 className="h6 text-uppercase text-muted fw-bold mb-3">Portal Roles</h2>
                  <ul className="list-unstyled mb-0 d-flex flex-column gap-2 small">
                    <li>
                      <strong>Customer:</strong> Self-service QR pass, wallet balance, tier progress, vouchers &amp; receipts
                    </li>
                    <li>
                      <strong>Cashier:</strong> Fast POS invoicing, QR scanning, voucher locks &amp; point accrual
                    </li>
                    <li>
                      <strong>Store Manager:</strong> Branch cashier management &amp; store revenue analytics
                    </li>
                    <li>
                      <strong>Admin:</strong> Stores, managers, product catalog, earning rules, tiers, reports &amp; audit logs
                    </li>
                  </ul>
                </Card.Body>
              </Card>
            </Col>
          </Row>
        </Card.Body>
      </Card>

      <Row className="g-3">
        <Col sm={6} lg={3}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <FontAwesomeIcon icon={faGift} size="lg" className="text-primary mb-2" aria-hidden="true" />
              <h3 className="h6 fw-bold">Instant Voucher Redemption</h3>
              <p className="text-muted small mb-0">Exchange points for fixed or percentage vouchers backed by idempotent checkout locks.</p>
            </Card.Body>
          </Card>
        </Col>
        <Col sm={6} lg={3}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <FontAwesomeIcon icon={faAward} size="lg" className="text-warning mb-2" aria-hidden="true" />
              <h3 className="h6 fw-bold">Multi-Tier Progression</h3>
              <p className="text-muted small mb-0">Advance through Silver, Gold, and Diamond tiers for higher earning multipliers.</p>
            </Card.Body>
          </Card>
        </Col>
        <Col sm={6} lg={3}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <FontAwesomeIcon icon={faCashRegister} size="lg" className="text-success mb-2" aria-hidden="true" />
              <h3 className="h6 fw-bold">Real-Time Store POS</h3>
              <p className="text-muted small mb-0">
                Identify customers by QR pass and confirm itemized invoices with automated point grants.
              </p>
            </Card.Body>
          </Card>
        </Col>
        <Col sm={6} lg={3}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <FontAwesomeIcon icon={faChartLine} size="lg" className="text-info mb-2" aria-hidden="true" />
              <h3 className="h6 fw-bold">Audit-Ready Reporting</h3>
              <p className="text-muted small mb-0">
                Full FIFO point ledger transparency, store revenue charts, and immutable audit trails.
              </p>
            </Card.Body>
          </Card>
        </Col>
      </Row>
    </div>
  );
};

export default Home;
