import React, { Suspense } from 'react';
import { Route } from 'react-router';

import Register from 'app/modules/account/register/register';
import Home from 'app/modules/home/home';
import Login from 'app/modules/login/login';
import Logout from 'app/modules/login/logout';
import PrivateRoute from 'app/shared/auth/private-route';
import PhasePlaceholder from 'app/shared/components/phase-placeholder';
import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import PageNotFound from 'app/shared/error/page-not-found';
import { Authority } from 'app/shared/jhipster/constants';

const loading = <div>loading ...</div>;

const Customer = React.lazy(() => import('app/modules/customer'));
const Admin = React.lazy(() => import('app/modules/administration'));

const AppRoutes = () => {
  return (
    <div className="view-routes">
      <Suspense fallback={loading}>
        <ErrorBoundaryRoutes>
          <Route index element={<Home />} />
          <Route path="login" element={<Login />} />
          <Route path="logout" element={<Logout />} />
          <Route path="account/register" element={<Register />} />
          <Route
            path="customer/*"
            element={
              <PrivateRoute hasAnyAuthorities={[Authority.CUSTOMER]}>
                <Customer />
              </PrivateRoute>
            }
          />
          <Route
            path="pos/*"
            element={
              <PrivateRoute hasAnyAuthorities={[Authority.CASHIER]}>
                <PhasePlaceholder
                  title="Cashier POS Terminal"
                  phase="Phase 2"
                  description="QR member identification, draft invoicing, voucher application, and checkout confirmation."
                />
              </PrivateRoute>
            }
          />
          <Route
            path="manager/cashiers/*"
            element={
              <PrivateRoute hasAnyAuthorities={[Authority.STORE_MANAGER]}>
                <PhasePlaceholder title="Cashier Accounts Management" phase="Phase 3" description="Manage store-scoped cashier accounts." />
              </PrivateRoute>
            }
          />
          <Route
            path="reports/*"
            element={
              <PrivateRoute hasAnyAuthorities={[Authority.STORE_MANAGER, Authority.ADMIN]}>
                <PhasePlaceholder
                  title="Business Analytics & Reports"
                  phase="Phase 4"
                  description="Revenue, points, and membership tier distribution reports."
                />
              </PrivateRoute>
            }
          />
          <Route
            path="admin/*"
            element={
              <PrivateRoute hasAnyAuthorities={[Authority.ADMIN]}>
                <Admin />
              </PrivateRoute>
            }
          />
          <Route path="*" element={<PageNotFound />} />
        </ErrorBoundaryRoutes>
      </Suspense>
    </div>
  );
};

export default AppRoutes;
