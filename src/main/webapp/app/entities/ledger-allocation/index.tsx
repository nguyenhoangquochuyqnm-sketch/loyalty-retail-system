import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import LedgerAllocation from './ledger-allocation';
import LedgerAllocationDeleteDialog from './ledger-allocation-delete-dialog';
import LedgerAllocationDetail from './ledger-allocation-detail';
import LedgerAllocationUpdate from './ledger-allocation-update';

const LedgerAllocationRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<LedgerAllocation />} />
    <Route path="new" element={<LedgerAllocationUpdate />} />
    <Route path=":id">
      <Route index element={<LedgerAllocationDetail />} />
      <Route path="edit" element={<LedgerAllocationUpdate />} />
      <Route path="delete" element={<LedgerAllocationDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default LedgerAllocationRoutes;
