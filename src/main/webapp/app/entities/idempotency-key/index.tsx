import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import IdempotencyKey from './idempotency-key';
import IdempotencyKeyDeleteDialog from './idempotency-key-delete-dialog';
import IdempotencyKeyDetail from './idempotency-key-detail';
import IdempotencyKeyUpdate from './idempotency-key-update';

const IdempotencyKeyRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<IdempotencyKey />} />
    <Route path="new" element={<IdempotencyKeyUpdate />} />
    <Route path=":id">
      <Route index element={<IdempotencyKeyDetail />} />
      <Route path="edit" element={<IdempotencyKeyUpdate />} />
      <Route path="delete" element={<IdempotencyKeyDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default IdempotencyKeyRoutes;
