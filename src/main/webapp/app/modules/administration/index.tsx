import React from 'react';
import { Route } from 'react-router';

import PhasePlaceholder from 'app/shared/components/phase-placeholder';
import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import PageNotFound from 'app/shared/error/page-not-found';

import Docs from './docs/docs';
import Health from './health/health';

const AdministrationRoutes = () => (
  <div>
    <ErrorBoundaryRoutes>
      <Route
        path="stores"
        element={<PhasePlaceholder title="Stores Management" phase="Phase 3" description="Branch setup and deactivation controls." />}
      />
      <Route
        path="store-managers"
        element={
          <PhasePlaceholder title="Store Manager Accounts" phase="Phase 3" description="Manager provisioning and store assignment." />
        }
      />
      <Route
        path="catalog"
        element={<PhasePlaceholder title="Products & Categories" phase="Phase 3" description="Catalog and category lifecycle." />}
      />
      <Route
        path="earning-rules"
        element={<PhasePlaceholder title="Earning Rules Engine" phase="Phase 3" description="Point calculation rules and schedules." />}
      />
      <Route
        path="rewards"
        element={<PhasePlaceholder title="Rewards & Vouchers" phase="Phase 3" description="Reward stock & issued voucher controls." />}
      />
      <Route
        path="membership-tiers"
        element={<PhasePlaceholder title="Membership Tiers" phase="Phase 4" description="Tier thresholds, multipliers, and benefits." />}
      />
      <Route
        path="system-config"
        element={<PhasePlaceholder title="System Configuration" phase="Phase 4" description="Runtime loyalty parameters." />}
      />
      <Route
        path="audit-logs"
        element={<PhasePlaceholder title="Audit Logs" phase="Phase 4" description="Immutable security and admin activity journal." />}
      />
      <Route path="health" element={<Health />} />
      <Route path="docs" element={<Docs />} />
      <Route path="*" element={<PageNotFound />} />
    </ErrorBoundaryRoutes>
  </div>
);

export default AdministrationRoutes;
