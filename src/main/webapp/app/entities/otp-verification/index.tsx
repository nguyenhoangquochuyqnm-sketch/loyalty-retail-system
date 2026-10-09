import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import OtpVerification from './otp-verification';
import OtpVerificationDeleteDialog from './otp-verification-delete-dialog';
import OtpVerificationDetail from './otp-verification-detail';
import OtpVerificationUpdate from './otp-verification-update';

const OtpVerificationRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<OtpVerification />} />
    <Route path="new" element={<OtpVerificationUpdate />} />
    <Route path=":id">
      <Route index element={<OtpVerificationDetail />} />
      <Route path="edit" element={<OtpVerificationUpdate />} />
      <Route path="delete" element={<OtpVerificationDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default OtpVerificationRoutes;
