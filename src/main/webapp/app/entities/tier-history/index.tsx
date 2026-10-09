import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import TierHistory from './tier-history';
import TierHistoryDeleteDialog from './tier-history-delete-dialog';
import TierHistoryDetail from './tier-history-detail';
import TierHistoryUpdate from './tier-history-update';

const TierHistoryRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<TierHistory />} />
    <Route path="new" element={<TierHistoryUpdate />} />
    <Route path=":id">
      <Route index element={<TierHistoryDetail />} />
      <Route path="edit" element={<TierHistoryUpdate />} />
      <Route path="delete" element={<TierHistoryDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default TierHistoryRoutes;
