import React from 'react';
import { Route } from 'react-router';

import CatalogManagement from 'app/modules/admin/catalog-management';
import EarningRulesManagement from 'app/modules/admin/earning-rules-management';
import RewardsVouchersManagement from 'app/modules/admin/rewards-vouchers-management';
import StoreManagersManagement from 'app/modules/admin/store-managers-management';
import StoresManagement from 'app/modules/admin/stores-management';
import PhasePlaceholder from 'app/shared/components/phase-placeholder';
import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import PageNotFound from 'app/shared/error/page-not-found';

import Docs from './docs/docs';
import Health from './health/health';

const AdministrationRoutes = () => (
  <div>
    <ErrorBoundaryRoutes>
      <Route path="stores" element={<StoresManagement />} />
      <Route path="store-managers" element={<StoreManagersManagement />} />
      <Route path="catalog" element={<CatalogManagement />} />
      <Route path="earning-rules" element={<EarningRulesManagement />} />
      <Route path="rewards" element={<RewardsVouchersManagement />} />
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
