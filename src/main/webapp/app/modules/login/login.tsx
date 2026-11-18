import React, { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getRoleHomePath } from 'app/shared/auth/role-home';
import { login } from 'app/shared/reducers/authentication';

import LoginModal from './login-modal';

export const Login = () => {
  const dispatch = useAppDispatch();
  const isAuthenticated = useAppSelector(state => state.authentication.isAuthenticated);
  const account = useAppSelector(state => state.authentication.account);
  const loginError = useAppSelector(state => state.authentication.loginError);
  const errorMessage = useAppSelector(state => state.authentication.errorMessage);
  const [showModal, setShowModal] = useState(true);
  const navigate = useNavigate();
  const pageLocation = useLocation();

  const handleLogin = (email: string, password: string, rememberMe = false) => dispatch(login(email, password, rememberMe));

  const handleClose = () => {
    setShowModal(false);
    navigate('/');
  };

  const fromState = (pageLocation.state as { from?: { pathname?: string; search?: string } } | null)?.from;
  const target = fromState?.pathname && fromState.pathname !== '/' ? fromState : getRoleHomePath(account.authorities);

  if (isAuthenticated) {
    return <Navigate to={target} replace />;
  }
  return (
    <LoginModal
      showModal={showModal}
      handleLogin={handleLogin}
      handleClose={handleClose}
      loginError={loginError}
      errorMessage={errorMessage}
    />
  );
};

export default Login;
