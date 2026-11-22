import 'app/shared/components/auth-forms.scss';

import React, { useEffect } from 'react';
import { Alert, Button, Form } from 'react-bootstrap';
import { Translate, isEmail, translate } from 'react-jhipster';
import { Link, Navigate } from 'react-router';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faEnvelopeOpenText, faUserPlus } from '@fortawesome/free-solid-svg-icons';

import { type FieldError, type FieldValues, useForm } from 'react-hook-form';
import { toast } from 'react-toastify';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { AuthPasswordField, AuthTextField } from 'app/shared/components/auth-fields';

import { handleRegister, resendOtp, reset, submitOtpVerification } from './register.reducer';

export const RegisterPage = () => {
  const dispatch = useAppDispatch();

  const isAuthenticated = useAppSelector(state => state.authentication.isAuthenticated);
  const { loading, registrationSuccess, verificationSuccess, pendingEmail, errorMessage, successMessage } = useAppSelector(
    state => state.register,
  );

  const {
    handleSubmit: handleRegisterSubmit,
    register: registerField,
    getValues,
    formState: { errors: registerErrors, touchedFields: registerTouched },
  } = useForm({ mode: 'onTouched' });

  const {
    handleSubmit: handleOtpSubmitForm,
    register: registerOtpField,
    formState: { errors: otpErrors, touchedFields: otpTouched },
  } = useForm({ mode: 'onTouched' });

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

  const handleValidSubmit = ({ name, email, firstPassword }: FieldValues) => {
    dispatch(handleRegister({ name: String(name), email: String(email), password: String(firstPassword) }));
  };

  const handleOtpSubmit = ({ otp }: FieldValues) => {
    if (pendingEmail) {
      dispatch(submitOtpVerification({ email: pendingEmail, otp: String(otp) }));
    }
  };

  const handleResendOtp = () => {
    if (pendingEmail) {
      dispatch(resendOtp(pendingEmail));
    }
  };

  return (
    <div className="loyalty-auth-shell">
      <div className="loyalty-auth-card">
        <div className="loyalty-auth-accent-bar" aria-hidden="true" />
        <div className="loyalty-auth-card__header">
          <div className="d-flex align-items-start gap-3">
            <div className="loyalty-auth-badge" aria-hidden="true">
              <FontAwesomeIcon icon={registrationSuccess ? faEnvelopeOpenText : faUserPlus} />
            </div>
            <div>
              <h1 id="register-title" className="loyalty-auth-title" data-cy="registerTitle">
                {registrationSuccess ? 'Verify your email' : <Translate contentKey="register.title">Registration</Translate>}
              </h1>
              <p className="loyalty-auth-subtitle">
                {registrationSuccess
                  ? 'Enter the one-time code to activate your loyalty pass.'
                  : 'Create a customer loyalty account and verify your email to unlock your QR pass.'}
              </p>
            </div>
          </div>
        </div>

        <div className="loyalty-auth-card__body">
          {errorMessage ? (
            <Alert variant="danger" className="mb-3" data-cy="registerError">
              {errorMessage}
            </Alert>
          ) : null}

          {!registrationSuccess ? (
            <Form
              id="register-form"
              noValidate
              className="loyalty-auth-form"
              onSubmit={e => {
                void handleRegisterSubmit(handleValidSubmit)(e);
              }}
            >
              <AuthTextField
                id="name"
                name="name"
                label="Full Name"
                placeholder="Your full name"
                autoComplete="name"
                enterKeyHint="next"
                required
                dataCy="name"
                register={registerField}
                rules={{
                  required: 'Your name is required.',
                  minLength: { value: 2, message: 'Your name must be at least 2 characters.' },
                  maxLength: { value: 100, message: 'Your name cannot be longer than 100 characters.' },
                }}
                error={registerErrors.name as FieldError | undefined}
                isTouched={Boolean(registerTouched.name)}
              />

              <AuthTextField
                id="email"
                name="email"
                type="email"
                label={translate('global.form.email.label')}
                placeholder={translate('global.form.email.placeholder')}
                autoComplete="username"
                enterKeyHint="next"
                spellCheck={false}
                required
                dataCy="email"
                register={registerField}
                rules={{
                  required: translate('global.messages.validate.email.required'),
                  minLength: { value: 5, message: translate('global.messages.validate.email.minlength') },
                  maxLength: { value: 254, message: translate('global.messages.validate.email.maxlength') },
                  validate: value => isEmail(String(value)) || translate('global.messages.validate.email.invalid'),
                }}
                error={registerErrors.email as FieldError | undefined}
                isTouched={Boolean(registerTouched.email)}
              />

              <AuthPasswordField
                id="firstPassword"
                name="firstPassword"
                label={translate('global.form.newpassword.label')}
                placeholder={translate('global.form.newpassword.placeholder')}
                hint="At least 8 characters."
                autoComplete="new-password"
                enterKeyHint="next"
                required
                dataCy="firstPassword"
                toggleDataCy="toggleFirstPasswordVisibility"
                register={registerField}
                rules={{
                  required: translate('global.messages.validate.newpassword.required'),
                  minLength: { value: 8, message: 'Your password must be at least 8 characters.' },
                  maxLength: { value: 100, message: 'Your password cannot be longer than 100 characters.' },
                }}
                error={registerErrors.firstPassword as FieldError | undefined}
                isTouched={Boolean(registerTouched.firstPassword)}
              />

              <AuthPasswordField
                id="secondPassword"
                name="secondPassword"
                label={translate('global.form.confirmpassword.label')}
                placeholder={translate('global.form.confirmpassword.placeholder')}
                autoComplete="new-password"
                enterKeyHint="done"
                required
                dataCy="secondPassword"
                toggleDataCy="toggleSecondPasswordVisibility"
                register={registerField}
                rules={{
                  deps: ['firstPassword'],
                  required: translate('global.messages.validate.confirmpassword.required'),
                  minLength: { value: 8, message: 'Your confirmation password must be at least 8 characters.' },
                  maxLength: { value: 100, message: 'Your confirmation password cannot be longer than 100 characters.' },
                  validate: value => value === getValues('firstPassword') || translate('global.messages.error.dontmatch'),
                }}
                error={registerErrors.secondPassword as FieldError | undefined}
                isTouched={Boolean(registerTouched.secondPassword)}
              />

              <Button
                id="register-submit"
                variant="primary"
                className="w-100 loyalty-auth-submit mt-1"
                type="submit"
                disabled={loading}
                data-cy="submit"
              >
                <Translate contentKey="register.form.button">Register</Translate>
              </Button>
            </Form>
          ) : (
            <div>
              <div className="loyalty-otp-banner">
                Enter the 6-digit verification code sent to <strong>{pendingEmail}</strong>.
              </div>
              <Form
                id="verify-otp-form"
                noValidate
                className="loyalty-auth-form"
                onSubmit={e => {
                  void handleOtpSubmitForm(handleOtpSubmit)(e);
                }}
              >
                <AuthTextField
                  id="otp"
                  name="otp"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  enterKeyHint="done"
                  pattern="\d{6}"
                  maxLength={6}
                  label="Verification Code (OTP)"
                  placeholder="000000"
                  hint="Enter the 6-digit code from your email."
                  inputClassName="loyalty-otp-input"
                  required
                  dataCy="otp"
                  register={registerOtpField}
                  rules={{
                    required: 'OTP is required.',
                    pattern: { value: /^\d{6}$/, message: 'OTP must be 6 digits.' },
                  }}
                  error={otpErrors.otp as FieldError | undefined}
                  isTouched={Boolean(otpTouched.otp)}
                />
                <div className="d-grid gap-2">
                  <Button
                    id="verify-otp-submit"
                    variant="primary"
                    type="submit"
                    className="loyalty-auth-submit"
                    disabled={loading}
                    data-cy="verifyOtp"
                  >
                    Verify OTP
                  </Button>
                  <div className="d-flex gap-2">
                    <Button
                      variant="outline-secondary"
                      type="button"
                      className="flex-fill loyalty-auth-secondary"
                      disabled={loading}
                      onClick={handleResendOtp}
                      data-cy="resendOtp"
                    >
                      Resend OTP
                    </Button>
                    <Button
                      variant="outline-secondary"
                      type="button"
                      className="loyalty-auth-secondary"
                      disabled={loading}
                      onClick={() => dispatch(reset())}
                    >
                      Back
                    </Button>
                  </div>
                </div>
              </Form>
            </div>
          )}

          <div className="loyalty-auth-switch">
            <span>Already have an account?</span>{' '}
            <Link to="/login">
              <Translate contentKey="global.messages.info.authenticated.link">sign in</Translate>
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
};

export default RegisterPage;
