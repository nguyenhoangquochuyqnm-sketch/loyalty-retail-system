import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import InvoiceRuleHit from './invoice-rule-hit';
import InvoiceRuleHitDeleteDialog from './invoice-rule-hit-delete-dialog';
import InvoiceRuleHitDetail from './invoice-rule-hit-detail';
import InvoiceRuleHitUpdate from './invoice-rule-hit-update';

const InvoiceRuleHitRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<InvoiceRuleHit />} />
    <Route path="new" element={<InvoiceRuleHitUpdate />} />
    <Route path=":id">
      <Route index element={<InvoiceRuleHitDetail />} />
      <Route path="edit" element={<InvoiceRuleHitUpdate />} />
      <Route path="delete" element={<InvoiceRuleHitDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default InvoiceRuleHitRoutes;
