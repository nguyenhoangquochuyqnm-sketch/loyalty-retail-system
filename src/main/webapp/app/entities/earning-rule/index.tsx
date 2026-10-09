import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import EarningRule from './earning-rule';
import EarningRuleDeleteDialog from './earning-rule-delete-dialog';
import EarningRuleDetail from './earning-rule-detail';
import EarningRuleUpdate from './earning-rule-update';

const EarningRuleRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<EarningRule />} />
    <Route path="new" element={<EarningRuleUpdate />} />
    <Route path=":id">
      <Route index element={<EarningRuleDetail />} />
      <Route path="edit" element={<EarningRuleUpdate />} />
      <Route path="delete" element={<EarningRuleDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default EarningRuleRoutes;
