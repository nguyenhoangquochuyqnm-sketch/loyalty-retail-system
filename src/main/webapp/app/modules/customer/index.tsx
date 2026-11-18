import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import PageNotFound from 'app/shared/error/page-not-found';

import CustomerDashboard from './customer-dashboard';
import CustomerInvoices from './customer-invoices';
import CustomerLedger from './customer-ledger';
import CustomerRewards from './customer-rewards';
import CustomerVouchers from './customer-vouchers';

const CustomerRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<CustomerDashboard />} />
    <Route path="rewards" element={<CustomerRewards />} />
    <Route path="vouchers" element={<CustomerVouchers />} />
    <Route path="ledger" element={<CustomerLedger />} />
    <Route path="invoices" element={<CustomerInvoices />} />
    <Route path="*" element={<PageNotFound />} />
  </ErrorBoundaryRoutes>
);

export default CustomerRoutes;
