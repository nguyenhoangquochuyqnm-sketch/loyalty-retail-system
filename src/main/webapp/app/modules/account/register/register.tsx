import React, { useEffect, useState } from 'react';
import { Alert, Button, Card } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isEmail, translate } from 'react-jhipster';
import { Link, Navigate } from 'react-router';

import { toast } from 'react-toastify';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import PasswordStrengthBar from 'app/shared/layout/password/password-strength-bar';

import { handleRegister, resendOtp, reset, submitOtpVerification } from './register.reducer';

export const RegisterPage = () => {
  const [password, setPassword] = useState('');
  const dispatch = useAppDispatch();

  const isAuthenticated = useAppSelector(state => state.authentication.isAuthenticated);
  const { loading, registrationSuccess, verificationSuccess, pendingEmail, errorMessage, successMessage } = useAppSelector(
    state => state.register,
  );

  useEffect(
    () => () => {
      dispatch(reset());
    },
    [],
  );

  useEffect(() => {
    if (successMessage) {
      toast.success(successMessage);
    }
  }, [successMessage]);

  if (isAuthenticated || verificationSuccess) {
    return <Navigate to="/" replace />;
  }

  const handleValidSubmit = ({ name, email, firstPassword }: Record<string, any>) => {
    dispatch(handleRegister({ name, email, password: firstPassword }));
  };

  const handleOtpSubmit = ({ otp }: Record<string, any>) => {
    if (pendingEmail) {
      dispatch(submitOtpVerification({ email: pendingEmail, otp }));
    }
  };

  const handleResendOtp = () => {
    if (pendingEmail) {
      dispatch(resendOtp(pendingEmail));
    }
  };

  const updatePassword = event => setPassword(event.target.value);

  return (
    <Card className="mx-auto my-2 border-0 shadow-sm" style={{ maxWidth: '34rem' }}>
      <Card.Body className="p-4 p-md-5 d-flex flex-column gap-3">
        <div>
          <h1 id="register-title" className="h3 mb-1" data-cy="registerTitle">
            <Translate contentKey="register.title">Registration</Translate>
          </h1>
          <p className="text-muted small mb-0">Create a customer loyalty account and verify your email to unlock your QR pass.</p>
        </div>

        {errorMessage ? (
          <Alert variant="danger" className="mb-0" data-cy="registerError">
            {errorMessage}
          </Alert>
        ) : null}

        {!registrationSuccess ? (
          <ValidatedForm mode="all" id="register-form" onSubmit={handleValidSubmit}>
            <ValidatedField
              name="name"
              label="Full Name"
              placeholder="Your full name"
              validate={{
                required: { value: true, message: 'Your name is required.' },
                minLength: { value: 2, message: 'Your name must be at least 2 characters.' },
                maxLength: { value: 100, message: 'Your name cannot be longer than 100 characters.' },
              }}
              data-cy="name"
            />
            <ValidatedField
              name="email"
              label={translate('global.form.email.label')}
              placeholder={translate('global.form.email.placeholder')}
              type="email"
              validate={{
                required: { value: true, message: translate('global.messages.validate.email.required') },
                minLength: { value: 5, message: translate('global.messages.validate.email.minlength') },
                maxLength: { value: 254, message: translate('global.messages.validate.email.maxlength') },
                validate: v => isEmail(v) || translate('global.messages.validate.email.invalid'),
              }}
              data-cy="email"
            />
            <ValidatedField
              name="firstPassword"
              label={translate('global.form.newpassword.label')}
              placeholder={translate('global.form.newpassword.placeholder')}
              type="password"
              onChange={updatePassword}
              validate={{
                required: { value: true, message: translate('global.messages.validate.newpassword.required') },
                minLength: { value: 8, message: 'Your password must be at least 8 characters.' },
                maxLength: { value: 100, message: 'Your password cannot be longer than 100 characters.' },
              }}
              data-cy="firstPassword"
            />
            <PasswordStrengthBar password={password} />
            <ValidatedField
              name="secondPassword"
              label={translate('global.form.confirmpassword.label')}
              placeholder={translate('global.form.confirmpassword.placeholder')}
              type="password"
              validate={{
                required: { value: true, message: translate('global.messages.validate.confirmpassword.required') },
                minLength: { value: 8, message: 'Your confirmation password must be at least 8 characters.' },
                maxLength: { value: 100, message: 'Your confirmation password cannot be longer than 100 characters.' },
                validate: v => v === password || translate('global.messages.error.dontmatch'),
              }}
              data-cy="secondPassword"
            />
            <Button id="register-submit" variant="primary" className="w-100 mt-2" type="submit" disabled={loading} data-cy="submit">
              <Translate contentKey="register.form.button">Register</Translate>
            </Button>
          </ValidatedForm>
        ) : (
          <div>
            <Alert variant="info">
              Enter the 6-digit verification code sent to <strong>{pendingEmail}</strong>.
            </Alert>
            <ValidatedForm mode="all" id="verify-otp-form" onSubmit={handleOtpSubmit}>
              <ValidatedField
                name="otp"
                label="Verification Code (OTP)"
                placeholder="Enter 6-digit OTP"
                validate={{
                  required: { value: true, message: 'OTP is required.' },
                  pattern: { value: /^\d{6}$/, message: 'OTP must be 6 digits.' },
                }}
                data-cy="otp"
              />
              <div className="d-flex flex-wrap gap-2">
                <Button id="verify-otp-submit" variant="primary" type="submit" disabled={loading} data-cy="verifyOtp">
                  Verify OTP
                </Button>
                <Button variant="outline-secondary" type="button" disabled={loading} onClick={handleResendOtp} data-cy="resendOtp">
                  Resend OTP
                </Button>
                <Button variant="link" type="button" disabled={loading} onClick={() => dispatch(reset())}>
                  Back
                </Button>
              </div>
            </ValidatedForm>
          </div>
        )}

        <Alert variant="light" className="border mb-0 small">
          <span>Already have an account?</span>{' '}
          <Link to="/login" className="fw-semibold">
            <Translate contentKey="global.messages.info.authenticated.link">sign in</Translate>
          </Link>
        </Alert>
      </Card.Body>
    </Card>
  );
};

export default RegisterPage;
