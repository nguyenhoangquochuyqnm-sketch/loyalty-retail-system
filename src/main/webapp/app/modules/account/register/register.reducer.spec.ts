import { beforeAll, beforeEach, describe, expect, it, vi } from 'vitest';
import { Storage, TranslatorContext } from 'react-jhipster';

import { configureStore } from '@reduxjs/toolkit';
import axios from 'axios';

import { AUTHENTICATION_TOKEN_KEY } from 'app/shared/jhipster/constants';
import { Role } from 'app/shared/model/enumerations/role.model';
import authentication, { clearAuthToken } from 'app/shared/reducers/authentication';

import register, { handleRegister, resendOtp, reset, submitOtpVerification, verifyOtp } from './register.reducer';

describe('Creating account tests', () => {
  const initialState = {
    loading: false,
    registrationSuccess: false,
    registrationFailure: false,
    verificationSuccess: false,
    verificationFailure: false,
    pendingEmail: null,
    expiresInSeconds: null,
    errorMessage: null,
    successMessage: null,
  };

  beforeAll(() => {
    TranslatorContext.registerTranslations('en', {});
  });

  beforeEach(() => {
    clearAuthToken();
  });

  it('should return the initial state', () => {
    expect(register(undefined, { type: '' })).toEqual({
      ...initialState,
    });
  });

  it('should detect a request', () => {
    expect(register(undefined, { type: handleRegister.pending.type })).toEqual({
      ...initialState,
      loading: true,
    });
  });

  it('should handle RESET', () => {
    expect(
      register(
        {
          loading: true,
          registrationSuccess: true,
          registrationFailure: true,
          verificationSuccess: false,
          verificationFailure: false,
          pendingEmail: 'a@example.com',
          expiresInSeconds: 300,
          errorMessage: '',
          successMessage: '',
        },
        reset(),
      ),
    ).toEqual({
      ...initialState,
    });
  });

  it('should handle CREATE_ACCOUNT success', () => {
    expect(
      register(undefined, {
        type: handleRegister.fulfilled.type,
        payload: { data: { message: 'OTP sent successfully. Please check your email.', expiresInSeconds: 300 } },
        meta: { arg: { name: 'Nguyen Van A', email: 'a@example.com', password: 'password123' } },
      }),
    ).toEqual({
      ...initialState,
      registrationSuccess: true,
      pendingEmail: 'a@example.com',
      expiresInSeconds: 300,
      successMessage: 'OTP sent successfully. Please check your email.',
    });
  });

  it('should handle CREATE_ACCOUNT failure', () => {
    const error = { response: { data: { error: { code: 'EMAIL_EXISTS', message: 'Email already registered' } } }, message: '409' };
    expect(
      register(undefined, {
        type: handleRegister.rejected.type,
        error,
      }),
    ).toEqual({
      ...initialState,
      registrationFailure: true,
      errorMessage: 'Email already registered',
    });
  });

  describe('Actions', () => {
    let store: ReturnType<
      typeof configureStore<{ register: ReturnType<typeof register>; authentication: ReturnType<typeof authentication> }>
    >;

    beforeEach(() => {
      store = configureStore({
        reducer: { register, authentication },
        middleware: getDefaultMiddleware => getDefaultMiddleware({ serializableCheck: false }),
      });
    });

    it('calls /api/v1/auth/register on handleRegister', async () => {
      const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
        data: { message: 'OTP sent successfully. Please check your email.', expiresInSeconds: 300 },
      });

      await store.dispatch(handleRegister({ name: 'Nguyen Van A', email: 'a@example.com', password: 'password123' }));

      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/register', {
        name: 'Nguyen Van A',
        email: 'a@example.com',
        password: 'password123',
      });
      expect((store.getState() as any).register.registrationSuccess).toBe(true);
      expect((store.getState() as any).register.pendingEmail).toBe('a@example.com');
    });

    it('calls /api/v1/auth/verify-otp and authenticates customer on submitOtpVerification', async () => {
      const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
        data: {
          accessToken: 'jwt-new',
          refreshToken: 'ref-new',
          expiresIn: 1800,
          user: {
            id: 42,
            memberId: 1234,
            email: 'a@example.com',
            name: 'Nguyen Van A',
            role: Role.CUSTOMER,
            qrCode: 'qr-xyz',
          },
        },
      });

      const ok = await store.dispatch(submitOtpVerification({ email: 'a@example.com', otp: '123456' }));

      expect(ok).toBe(true);
      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/verify-otp', { email: 'a@example.com', otp: '123456' });
      expect((store.getState() as any).register.verificationSuccess).toBe(true);
      expect((store.getState() as any).authentication.isAuthenticated).toBe(true);
      expect(Storage.session.get(AUTHENTICATION_TOKEN_KEY)).toBe('jwt-new');
    });

    it('calls /api/v1/auth/resend-otp on resendOtp', async () => {
      const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
        data: { message: 'OTP sent successfully. Please check your email.', expiresInSeconds: 300 },
      });

      await store.dispatch(resendOtp('a@example.com'));

      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/resend-otp', { email: 'a@example.com' });
    });

    it('handles verifyOtp rejection', async () => {
      vi.spyOn(axios, 'post').mockRejectedValue({
        isAxiosError: true,
        response: { data: { error: { code: 'INVALID_OTP', message: 'Invalid OTP' } } },
        message: '400',
      });

      await store.dispatch(verifyOtp({ email: 'a@example.com', otp: '000000' }));
      expect((store.getState() as any).register.verificationFailure).toBe(true);
      expect((store.getState() as any).register.errorMessage).toBe('Invalid OTP');
    });
  });
});
