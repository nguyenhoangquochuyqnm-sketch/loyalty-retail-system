import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import PageNotFound from 'app/shared/error/page-not-found';

import PosWorkspace from './pos-workspace';

const PosRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<PosWorkspace />} />
    <Route path="*" element={<PageNotFound />} />
  </ErrorBoundaryRoutes>
);

export default PosRoutes;
