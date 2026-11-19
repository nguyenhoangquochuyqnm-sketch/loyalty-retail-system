import React from 'react';
import { Route } from 'react-router';

import AuditLogsViewer from 'app/modules/admin/audit-logs-viewer';
import CatalogManagement from 'app/modules/admin/catalog-management';
import EarningRulesManagement from 'app/modules/admin/earning-rules-management';
import MembershipTiersManagement from 'app/modules/admin/membership-tiers-management';
import RewardsVouchersManagement from 'app/modules/admin/rewards-vouchers-management';
import StoreManagersManagement from 'app/modules/admin/store-managers-management';
import StoresManagement from 'app/modules/admin/stores-management';
import SystemConfigManagement from 'app/modules/admin/system-config-management';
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
      <Route path="membership-tiers" element={<MembershipTiersManagement />} />
      <Route path="system-config" element={<SystemConfigManagement />} />
      <Route path="audit-logs" element={<AuditLogsViewer />} />
      <Route path="health" element={<Health />} />
      <Route path="docs" element={<Docs />} />
      <Route path="*" element={<PageNotFound />} />
    </ErrorBoundaryRoutes>
  </div>
);

export default AdministrationRoutes;
