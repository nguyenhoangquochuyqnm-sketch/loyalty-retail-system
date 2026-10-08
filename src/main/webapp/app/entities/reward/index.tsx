import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Reward from './reward';
import RewardDeleteDialog from './reward-delete-dialog';
import RewardDetail from './reward-detail';
import RewardUpdate from './reward-update';

const RewardRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<Reward />} />
    <Route path="new" element={<RewardUpdate />} />
    <Route path=":id">
      <Route index element={<RewardDetail />} />
      <Route path="edit" element={<RewardUpdate />} />
      <Route path="delete" element={<RewardDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default RewardRoutes;
