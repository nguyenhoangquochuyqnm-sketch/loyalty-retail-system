import 'app/shared/components/auth-forms.scss';

import React, { useState } from 'react';
import { Alert, Button, Form, Modal, ModalBody, ModalHeader } from 'react-bootstrap';
import { Translate, translate } from 'react-jhipster';
import { Link } from 'react-router';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faRightToBracket } from '@fortawesome/free-solid-svg-icons';

import { type FieldError, type FieldValues, useForm } from 'react-hook-form';

import { AuthPasswordField, AuthTextField } from 'app/shared/components/auth-fields';

export interface ILoginModalProps {
  showModal: boolean;
  loginError: boolean;
  errorMessage?: string | null;
  handleLogin: (email: string, password: string, rememberMe: boolean) => void;
  handleClose: () => void;
}

const LoginModal = (props: ILoginModalProps) => {
  const [formResetKey, setFormResetKey] = useState(0);

  const submitLogin = ({ email, password, rememberMe }: FieldValues) => {
    props.handleLogin(email, password, Boolean(rememberMe));
  };

  const {
    handleSubmit,
    register,
    reset,
    formState: { errors, touchedFields },
  } = useForm({ mode: 'onTouched' });

  const { loginError, errorMessage, handleClose } = props;

  const handleLoginSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    void handleSubmit(submitLogin)(e);
  };

  const handleModalExited = () => {
    setFormResetKey(prev => prev + 1);
    reset();
  };

  return (
    <Modal
      show={props.showModal}
      onHide={handleClose}
      onExited={handleModalExited}
      backdrop="static"
      centered
      id="login-page"
      className="loyalty-auth-modal"
      backdropClassName="loyalty-auth-modal-backdrop"
      autoFocus={false}
    >
      <div className="loyalty-auth-accent-bar" aria-hidden="true" />
      <ModalHeader id="login-title" data-cy="loginTitle" closeButton>
        <div className="d-flex align-items-start gap-3">
          <div className="loyalty-auth-badge" aria-hidden="true">
            <FontAwesomeIcon icon={faRightToBracket} />
          </div>
          <div>
            <h2 className="loyalty-auth-title">
              <Translate contentKey="login.title">Sign in</Translate>
            </h2>
            <p className="loyalty-auth-subtitle">Access your loyalty pass, points balance, and store tools.</p>
          </div>
        </div>
      </ModalHeader>
      <ModalBody className="p-4">
        {loginError ? (
          <Alert variant="danger" className="mb-3" data-cy="loginError">
            {errorMessage ? (
              <span>{errorMessage}</span>
            ) : (
              <Translate contentKey="login.messages.error.authentication">
                <strong>Failed to sign in!</strong> Please check your credentials and try again.
              </Translate>
            )}
          </Alert>
        ) : null}

        <Form key={formResetKey} noValidate className="loyalty-auth-form" onSubmit={handleLoginSubmit}>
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
            autoFocus
            dataCy="email"
            register={register}
            rules={{ required: 'Email cannot be empty!' }}
            error={errors.email as FieldError | undefined}
            isTouched={Boolean(touchedFields.email)}
          />

          <AuthPasswordField
            id="password"
            name="password"
            label={translate('login.form.password')}
            placeholder={translate('login.form.password.placeholder')}
            autoComplete="current-password"
            enterKeyHint="done"
            required
            dataCy="password"
            toggleDataCy="togglePasswordVisibility"
            register={register}
            rules={{ required: 'Password cannot be empty!' }}
            error={errors.password as FieldError | undefined}
            isTouched={Boolean(touchedFields.password)}
          />

          <div className="loyalty-auth-remember">
            <input id="rememberMe" type="checkbox" className="form-check-input" {...register('rememberMe')} />
            <label htmlFor="rememberMe" className="form-check-label">
              <Translate contentKey="login.form.rememberme">Remember me</Translate>
            </label>
          </div>

          <div className="d-grid gap-2">
            <Button variant="primary" type="submit" className="loyalty-auth-submit" data-cy="submit">
              <Translate contentKey="login.form.button">Sign in</Translate>
            </Button>
            <Button variant="outline-secondary" type="button" className="loyalty-auth-secondary" onClick={handleClose}>
              <Translate contentKey="entity.action.cancel">Cancel</Translate>
            </Button>
          </div>
        </Form>

        <div className="loyalty-auth-switch">
          <span>
            <Translate contentKey="global.messages.info.register.noaccount">You don&apos;t have an account yet?</Translate>
          </span>{' '}
          <Link to="/account/register">
            <Translate contentKey="global.messages.info.register.link">Register a new account</Translate>
          </Link>
        </div>
      </ModalBody>
    </Modal>
  );
};

export default LoginModal;
