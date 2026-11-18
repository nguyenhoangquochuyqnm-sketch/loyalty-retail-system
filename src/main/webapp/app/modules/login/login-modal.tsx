import React from 'react';
import { Alert, Button, Col, Form, Modal, ModalBody, ModalFooter, ModalHeader, Row } from 'react-bootstrap';
import { Translate, ValidatedField, translate } from 'react-jhipster';
import { Link } from 'react-router';

import { type FieldError, type FieldValues, useForm } from 'react-hook-form';

export interface ILoginModalProps {
  showModal: boolean;
  loginError: boolean;
  errorMessage?: string | null;
  handleLogin: (email: string, password: string, rememberMe: boolean) => void;
  handleClose: () => void;
}

const LoginModal = (props: ILoginModalProps) => {
  const submitLogin = ({ email, password, rememberMe }: FieldValues) => {
    props.handleLogin(email, password, rememberMe);
  };

  const {
    handleSubmit,
    register,
    formState: { errors, touchedFields },
  } = useForm({ mode: 'onTouched' });

  const { loginError, errorMessage, handleClose } = props;

  const handleLoginSubmit = e => {
    handleSubmit(submitLogin)(e);
  };

  return (
    <Modal show={props.showModal} onHide={handleClose} backdrop="static" centered id="login-page" autoFocus={false}>
      <Form onSubmit={handleLoginSubmit}>
        <ModalHeader id="login-title" data-cy="loginTitle" closeButton>
          <span className="fw-bold">
            <Translate contentKey="login.title">Sign in</Translate>
          </span>
        </ModalHeader>
        <ModalBody className="p-4">
          <Row>
            <Col md="12">
              {loginError ? (
                <Alert variant="danger" data-cy="loginError">
                  {errorMessage ? (
                    <span>{errorMessage}</span>
                  ) : (
                    <Translate contentKey="login.messages.error.authentication">
                      <strong>Failed to sign in!</strong> Please check your credentials and try again.
                    </Translate>
                  )}
                </Alert>
              ) : null}
            </Col>
            <Col md="12">
              <ValidatedField
                name="email"
                type="email"
                label={translate('global.form.email.label')}
                placeholder={translate('global.form.email.placeholder')}
                required
                autoFocus
                data-cy="email"
                validate={{ required: 'Email cannot be empty!' }}
                register={register}
                error={errors.email as FieldError}
                isTouched={touchedFields.email}
              />
              <ValidatedField
                name="password"
                type="password"
                label={translate('login.form.password')}
                placeholder={translate('login.form.password.placeholder')}
                required
                data-cy="password"
                validate={{ required: 'Password cannot be empty!' }}
                register={register}
                error={errors.password as FieldError}
                isTouched={touchedFields.password}
              />
              <ValidatedField
                name="rememberMe"
                type="checkbox"
                check
                label={translate('login.form.rememberme')}
                value={true}
                register={register}
              />
            </Col>
          </Row>
          <Alert variant="light" className="border mt-3 mb-0 small">
            <span>
              <Translate contentKey="global.messages.info.register.noaccount">You don&apos;t have an account yet?</Translate>
            </span>{' '}
            <Link to="/account/register" className="fw-semibold">
              <Translate contentKey="global.messages.info.register.link">Register a new account</Translate>
            </Link>
          </Alert>
        </ModalBody>
        <ModalFooter className="bg-light">
          <Button variant="outline-secondary" onClick={handleClose} tabIndex={1}>
            <Translate contentKey="entity.action.cancel">Cancel</Translate>
          </Button>
          <Button variant="primary" type="submit" data-cy="submit">
            <Translate contentKey="login.form.button">Sign in</Translate>
          </Button>
        </ModalFooter>
      </Form>
    </Modal>
  );
};

export default LoginModal;
