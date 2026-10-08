import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import PageNotFound from 'app/shared/error/page-not-found';

import AuditLog from './audit-log';
import EarningRule from './earning-rule';
import IdempotencyKey from './idempotency-key';
import Invoice from './invoice';
import InvoiceItem from './invoice-item';
import InvoiceRuleHit from './invoice-rule-hit';
import Member from './member';
import MembershipTier from './membership-tier';
import OtpVerification from './otp-verification';
import Product from './product';
import ProductCategory from './product-category';
import Store from './store';
import TierHistory from './tier-history';
import UserAccount from './user-account';
import RefreshToken from './refresh-token';
import Voucher from './voucher';
import Wallet from './wallet';
import Reward from './reward';
import Ledger from './ledger';
import LedgerAllocation from './ledger-allocation';
import SystemConfig from './system-config';
/* jhipster-needle-add-route-import - JHipster will add routes here */

export default () => {
  return (
    <div>
      <ErrorBoundaryRoutes>
        {/* prettier-ignore */}
        <Route path="/product-category/*" element={<ProductCategory />} />
        <Route path="/product/*" element={<Product />} />
        <Route path="/store/*" element={<Store />} />
        <Route path="/user-account/*" element={<UserAccount />} />
        <Route path="/refresh-token/*" element={<RefreshToken />} />
        <Route path="/otp-verification/*" element={<OtpVerification />} />
        <Route path="/membership-tier/*" element={<MembershipTier />} />
        <Route path="/member/*" element={<Member />} />
        <Route path="/tier-history/*" element={<TierHistory />} />
        <Route path="/wallet/*" element={<Wallet />} />
        <Route path="/reward/*" element={<Reward />} />
        <Route path="/voucher/*" element={<Voucher />} />
        <Route path="/invoice/*" element={<Invoice />} />
        <Route path="/invoice-item/*" element={<InvoiceItem />} />
        <Route path="/earning-rule/*" element={<EarningRule />} />
        <Route path="/invoice-rule-hit/*" element={<InvoiceRuleHit />} />
        <Route path="/ledger/*" element={<Ledger />} />
        <Route path="/ledger-allocation/*" element={<LedgerAllocation />} />
        <Route path="/audit-log/*" element={<AuditLog />} />
        <Route path="/system-config/*" element={<SystemConfig />} />
        <Route path="/idempotency-key/*" element={<IdempotencyKey />} />
        {/* jhipster-needle-add-route-path - JHipster will add routes here */}
        <Route path="*" element={<PageNotFound />} />
      </ErrorBoundaryRoutes>
    </div>
  );
};
