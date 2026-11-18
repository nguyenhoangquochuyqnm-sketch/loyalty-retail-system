import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Storage } from 'react-jhipster';

import { configureStore } from '@reduxjs/toolkit';
import axios from 'axios';

import { AUTHENTICATION_TOKEN_KEY, Authority, REFRESH_TOKEN_KEY } from 'app/shared/jhipster/constants';
import { Role } from 'app/shared/model/enumerations/role.model';
import authentication, {
  authError,
  authenticate,
  buildAccountFromClaims,
  clearAuth,
  clearAuthToken,
  clearAuthentication,
  completeOtpLogin,
  decodeJwtPayload,
  getAccount,
  getSession,
  initialState,
  isJwtExpired,
  login,
  logout,
  logoutSession,
} from 'app/shared/reducers/authentication';

const makeJwt = (payload: Record<string, unknown>): string => {
  const header = globalThis
    .btoa(JSON.stringify({ alg: 'HS512', typ: 'JWT' }))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '');
  const body = globalThis.btoa(JSON.stringify(payload)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `${header}.${body}.signature`;
};

describe('Authentication reducer tests', () => {
  function isAccountEmpty(state): boolean {
    return Object.keys(state.account).length === 0;
  }

  beforeEach(() => {
    clearAuthToken();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    clearAuthToken();
  });

  describe('JWT helpers', () => {
    it('decodes claims and checks expiration', () => {
      const futureExp = Math.floor(Date.now() / 1000) + 3600;
      const token = makeJwt({ sub: 'cashier@loyalty.local', userId: 3, role: 'CASHIER', storeId: 1, exp: futureExp });

      const claims = decodeJwtPayload(token);
      expect(claims).toMatchObject({ sub: 'cashier@loyalty.local', userId: 3, role: 'CASHIER', storeId: 1 });
      expect(isJwtExpired(claims)).toBe(false);

      const account = buildAccountFromClaims(claims);
      expect(account).toEqual({
        id: 3,
        memberId: null,
        storeId: 1,
        email: 'cashier@loyalty.local',
        login: 'cashier@loyalty.local',
        role: 'CASHIER',
        authorities: [Authority.CASHIER],
        activated: true,
      });
    });

    it('detects expired or invalid tokens', () => {
      const pastExp = Math.floor(Date.now() / 1000) - 60;
      const expiredClaims = decodeJwtPayload(makeJwt({ sub: 'a@b.com', role: 'ADMIN', exp: pastExp }));
      expect(isJwtExpired(expiredClaims)).toBe(true);
      expect(decodeJwtPayload('not-a-jwt')).toBeNull();
      expect(isJwtExpired(null)).toBe(true);
    });
  });

  describe('Common tests', () => {
    it('should return the initial state', () => {
      const toTest = authentication(undefined, { type: '' });
      expect(toTest).toMatchObject({
        loading: false,
        isAuthenticated: false,
        errorMessage: null,
        loginSuccess: false,
        loginError: false,
        showModalLogin: false,
        redirectMessage: null,
      });
      expect(isAccountEmpty(toTest)).toBe(true);
    });
  });

  describe('Requests', () => {
    it('should detect a request', () => {
      expect(authentication(undefined, { type: authenticate.pending.type })).toMatchObject({
        loading: true,
      });
      expect(authentication(undefined, { type: getAccount.pending.type })).toMatchObject({
        loading: true,
      });
    });
  });

  describe('Success', () => {
    it('should detect a success on login and map JWT role claim to Authority', () => {
      const jwt = makeJwt({ sub: 'admin@loyalty.local', userId: 1, role: 'ADMIN', exp: Math.floor(Date.now() / 1000) + 1800 });
      const toTest = authentication(undefined, {
        type: authenticate.fulfilled.type,
        payload: { data: { accessToken: jwt, refreshToken: 'r1', expiresIn: 1800, role: Role.ADMIN } },
        meta: { arg: { email: 'admin@loyalty.local', password: 'admin' } },
      });
      expect(toTest).toMatchObject({
        loading: false,
        isAuthenticated: true,
        loginError: false,
        loginSuccess: true,
        showModalLogin: false,
        sessionHasBeenFetched: true,
        account: {
          id: 1,
          email: 'admin@loyalty.local',
          role: 'ADMIN',
          authorities: [Authority.ADMIN],
        },
      });
    });

    it('should detect a success on get session and be authenticated', () => {
      const payload = { authenticated: true, account: { id: 2, email: 'mgr@loyalty.local', authorities: [Authority.STORE_MANAGER] } };
      const toTest = authentication(undefined, { type: getAccount.fulfilled.type, payload });
      expect(toTest).toMatchObject({
        isAuthenticated: true,
        loading: false,
        account: payload.account,
      });
    });

    it('should detect a success on get session and not be authenticated', () => {
      const payload = { authenticated: false, account: {} };
      const toTest = authentication(undefined, { type: getAccount.fulfilled.type, payload });
      expect(toTest).toMatchObject({
        isAuthenticated: false,
        loading: false,
        account: {},
      });
    });
  });

  describe('Failure', () => {
    it('should detect a failure on login and extract backend error message', () => {
      const error = { response: { data: { error: { code: 'ACCOUNT_LOCKED', message: 'Account is locked' } } }, message: '403' };
      const toTest = authentication(undefined, { type: authenticate.rejected.type, error });

      expect(toTest).toMatchObject({
        errorMessage: 'Account is locked',
        showModalLogin: true,
        loginError: true,
      });
      expect(isAccountEmpty(toTest)).toBe(true);
    });

    it('should detect a failure on getAccount', () => {
      const error = { message: 'Something happened.' };
      const toTest = authentication(undefined, { type: getAccount.rejected.type, error });

      expect(toTest).toMatchObject({
        loading: false,
        isAuthenticated: false,
        showModalLogin: true,
        errorMessage: error.message,
      });
      expect(isAccountEmpty(toTest)).toBe(true);
    });
  });

  describe('Other cases', () => {
    it('should properly reset the current state when a logout is requested', () => {
      const toTest = authentication(undefined, logoutSession());
      expect(toTest).toMatchObject({
        loading: false,
        isAuthenticated: false,
        loginSuccess: false,
        loginError: false,
        showModalLogin: true,
        errorMessage: null,
        redirectMessage: null,
      });
      expect(isAccountEmpty(toTest)).toBe(true);
    });

    it('should properly define an error message and change the current state to display the login modal', () => {
      const message = 'redirect me please';
      const toTest = authentication(undefined, authError(message));
      expect(toTest).toMatchObject({
        loading: false,
        isAuthenticated: false,
        loginSuccess: false,
        loginError: false,
        showModalLogin: true,
        errorMessage: null,
        redirectMessage: message,
      });
      expect(isAccountEmpty(toTest)).toBe(true);
    });

    it('should clear authentication', () => {
      const toTest = authentication({ ...initialState, isAuthenticated: true }, clearAuth());
      expect(toTest).toMatchObject({
        loading: false,
        showModalLogin: true,
        isAuthenticated: false,
      });
    });
  });

  describe('Actions', () => {
    let store: ReturnType<typeof configureStore<{ authentication: AuthenticationState }>>;

    beforeEach(() => {
      store = configureStore({
        reducer: { authentication },
        middleware: getDefaultMiddleware => getDefaultMiddleware({ serializableCheck: false }),
      });
    });

    it('getSession returns unauthenticated immediately when no tokens are stored', async () => {
      const getSpy = vi.spyOn(axios, 'get');
      await store.dispatch(getSession());

      expect(getSpy).not.toHaveBeenCalled();
      expect((store.getState() as any).authentication.isAuthenticated).toBe(false);
      expect((store.getState() as any).authentication.sessionHasBeenFetched).toBe(true);
    });

    it('getSession restores STORE_MANAGER from valid JWT without calling /api/account or /api/v1/me', async () => {
      const jwt = makeJwt({
        sub: 'manager@loyalty.local',
        userId: 2,
        role: 'STORE_MANAGER',
        storeId: 1,
        exp: Math.floor(Date.now() / 1000) + 1800,
      });
      Storage.local.set(AUTHENTICATION_TOKEN_KEY, jwt);
      const getSpy = vi.spyOn(axios, 'get');

      await store.dispatch(getSession());

      expect(getSpy).not.toHaveBeenCalled();
      expect((store.getState() as any).authentication.isAuthenticated).toBe(true);
      expect((store.getState() as any).authentication.account).toMatchObject({
        id: 2,
        storeId: 1,
        email: 'manager@loyalty.local',
        role: 'STORE_MANAGER',
        authorities: [Authority.STORE_MANAGER],
      });
    });

    it('getSession refreshes expired JWT via /api/v1/auth/refresh and enriches CUSTOMER via /api/v1/me', async () => {
      const expiredJwt = makeJwt({
        sub: 'customer@loyalty.local',
        userId: 4,
        memberId: 1,
        role: 'CUSTOMER',
        exp: Math.floor(Date.now() / 1000) - 10,
      });
      const freshJwt = makeJwt({
        sub: 'customer@loyalty.local',
        userId: 4,
        memberId: 1,
        role: 'CUSTOMER',
        exp: Math.floor(Date.now() / 1000) + 1800,
      });
      Storage.local.set(AUTHENTICATION_TOKEN_KEY, expiredJwt);
      Storage.local.set(REFRESH_TOKEN_KEY, 'old-refresh');

      const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
        data: { accessToken: freshJwt, refreshToken: 'new-refresh', expiresIn: 1800, role: 'CUSTOMER' },
      });
      const getSpy = vi.spyOn(axios, 'get').mockResolvedValue({
        data: {
          id: 4,
          memberId: 1,
          name: 'Loyal Customer',
          email: 'customer@loyalty.local',
          qrCode: 'MEM-000001-QR-CODE',
          tier: 'Silver',
          memberSince: '2026-01-15T08:00:00Z',
        },
      });

      await store.dispatch(getSession());

      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/refresh', { refreshToken: 'old-refresh' });
      expect(getSpy).toHaveBeenCalledWith('/api/v1/me');
      expect(Storage.local.get(AUTHENTICATION_TOKEN_KEY)).toBe(freshJwt);
      expect(Storage.local.get(REFRESH_TOKEN_KEY)).toBe('new-refresh');
      expect((store.getState() as any).authentication.isAuthenticated).toBe(true);
      expect((store.getState() as any).authentication.account).toMatchObject({
        name: 'Loyal Customer',
        tier: 'Silver',
        qrCode: 'MEM-000001-QR-CODE',
        authorities: [Authority.CUSTOMER],
      });
    });

    it('calls /api/v1/auth/logout with refreshToken and clears tokens', async () => {
      Storage.local.set(REFRESH_TOKEN_KEY, 'test-refresh-token');
      Storage.local.set(AUTHENTICATION_TOKEN_KEY, 'test-access-token');
      const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({ status: 204 });

      await store.dispatch(logout());

      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/logout', {
        refreshToken: 'test-refresh-token',
        allDevices: false,
      });
      expect(Storage.local.get(AUTHENTICATION_TOKEN_KEY)).toBeUndefined();
      expect(Storage.local.get(REFRESH_TOKEN_KEY)).toBeUndefined();
    });

    it('clears tokens even if /api/v1/auth/logout fails', async () => {
      Storage.local.set(REFRESH_TOKEN_KEY, 'test-refresh-token');
      Storage.local.set(AUTHENTICATION_TOKEN_KEY, 'test-access-token');
      vi.spyOn(axios, 'post').mockRejectedValue(new Error('Network error'));

      await store.dispatch(logout());

      expect(Storage.local.get(AUTHENTICATION_TOKEN_KEY)).toBeUndefined();
      expect(Storage.local.get(REFRESH_TOKEN_KEY)).toBeUndefined();
    });

    it('dispatches clearAuthentication actions', () => {
      Storage.session.set(AUTHENTICATION_TOKEN_KEY, 'token');
      store.dispatch(clearAuthentication('message') as any);
      expect(Storage.session.get(AUTHENTICATION_TOKEN_KEY)).toBeUndefined();
      expect((store.getState() as any).authentication).toMatchObject({
        isAuthenticated: false,
        showModalLogin: true,
        redirectMessage: 'message',
      });
    });

    it('login posts to /api/v1/auth/login with email/password and stores tokens', async () => {
      const jwt = makeJwt({ sub: 'admin@loyalty.local', userId: 1, role: 'ADMIN', exp: Math.floor(Date.now() / 1000) + 1800 });
      const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
        data: { accessToken: jwt, refreshToken: 'TestRefreshToken', expiresIn: 1800, role: 'ADMIN' },
      });

      await store.dispatch(login('admin@loyalty.local', 'admin', true));

      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/login', { email: 'admin@loyalty.local', password: 'admin' });
      expect(Storage.local.get(AUTHENTICATION_TOKEN_KEY)).toBe(jwt);
      expect(Storage.local.get(REFRESH_TOKEN_KEY)).toBe('TestRefreshToken');
      expect((store.getState() as any).authentication.isAuthenticated).toBe(true);
      expect((store.getState() as any).authentication.account.authorities).toEqual([Authority.ADMIN]);
    });

    it('completeOtpLogin stores tokens and authenticates customer', () => {
      store.dispatch(
        completeOtpLogin({
          accessToken: 'otp-access',
          refreshToken: 'otp-refresh',
          expiresIn: 1800,
          user: {
            id: 42,
            memberId: 1234,
            email: 'a@example.com',
            name: 'Nguyen Van A',
            role: Role.CUSTOMER,
            qrCode: 'opaque-token-xyz',
          },
        }),
      );

      expect(Storage.session.get(AUTHENTICATION_TOKEN_KEY)).toBe('otp-access');
      expect(Storage.session.get(REFRESH_TOKEN_KEY)).toBe('otp-refresh');
      expect((store.getState() as any).authentication.isAuthenticated).toBe(true);
      expect((store.getState() as any).authentication.account).toMatchObject({
        id: 42,
        memberId: 1234,
        name: 'Nguyen Van A',
        qrCode: 'opaque-token-xyz',
        authorities: [Authority.CUSTOMER],
      });
    });
  });

  describe('clearAuthToken', () => {
    it('clears session and local tokens', () => {
      Storage.session.set(AUTHENTICATION_TOKEN_KEY, 'TestToken');
      Storage.session.set(REFRESH_TOKEN_KEY, 'TestRefreshToken');
      Storage.local.set(AUTHENTICATION_TOKEN_KEY, 'LocalToken');
      Storage.local.set(REFRESH_TOKEN_KEY, 'LocalRefresh');

      clearAuthToken();

      expect(Storage.session.get(AUTHENTICATION_TOKEN_KEY)).toBeUndefined();
      expect(Storage.session.get(REFRESH_TOKEN_KEY)).toBeUndefined();
      expect(Storage.local.get(AUTHENTICATION_TOKEN_KEY)).toBeUndefined();
      expect(Storage.local.get(REFRESH_TOKEN_KEY)).toBeUndefined();
    });
  });
});

type AuthenticationState = ReturnType<typeof authentication>;
