import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import MembershipTier from './membership-tier';
import MembershipTierDeleteDialog from './membership-tier-delete-dialog';
import MembershipTierDetail from './membership-tier-detail';
import MembershipTierUpdate from './membership-tier-update';

const MembershipTierRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<MembershipTier />} />
    <Route path="new" element={<MembershipTierUpdate />} />
    <Route path=":id">
      <Route index element={<MembershipTierDetail />} />
      <Route path="edit" element={<MembershipTierUpdate />} />
      <Route path="delete" element={<MembershipTierDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default MembershipTierRoutes;
