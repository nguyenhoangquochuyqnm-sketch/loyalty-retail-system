import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Ledger from './ledger';
import LedgerDeleteDialog from './ledger-delete-dialog';
import LedgerDetail from './ledger-detail';
import LedgerUpdate from './ledger-update';

const LedgerRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<Ledger />} />
    <Route path="new" element={<LedgerUpdate />} />
    <Route path=":id">
      <Route index element={<LedgerDetail />} />
      <Route path="edit" element={<LedgerUpdate />} />
      <Route path="delete" element={<LedgerDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default LedgerRoutes;
