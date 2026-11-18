import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Storage } from 'react-jhipster';

import axios from 'axios';

import { AUTHENTICATION_TOKEN_KEY, REFRESH_TOKEN_KEY } from 'app/shared/jhipster/constants';

import setupAxiosInterceptors from './axios-interceptor';

describe('Axios Interceptor', () => {
  let onUnauthenticated: ReturnType<typeof vi.fn<() => void>>;

  beforeEach(() => {
    Storage.local.remove(AUTHENTICATION_TOKEN_KEY);
    Storage.local.remove(REFRESH_TOKEN_KEY);
    Storage.session.remove(AUTHENTICATION_TOKEN_KEY);
    Storage.session.remove(REFRESH_TOKEN_KEY);
    axios.interceptors.request.clear();
    axios.interceptors.response.clear();
    onUnauthenticated = vi.fn();
    setupAxiosInterceptors(onUnauthenticated);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  const getRequestFulfilled = () => (axios.interceptors.request as any).handlers.find(Boolean).fulfilled;
  const getResponseFulfilled = () => (axios.interceptors.response as any).handlers.find(Boolean).fulfilled;
  const getResponseRejected = () => (axios.interceptors.response as any).handlers.find(Boolean).rejected;

  it('onRequestSuccess attaches bearer token for secured endpoints and skips public auth endpoints', () => {
    Storage.session.set(AUTHENTICATION_TOKEN_KEY, 'jwt-123');

    const secured = getRequestFulfilled()({ data: 'foo', url: '/api/v1/me', headers: {} });
    expect(secured.headers.Authorization).toBe('Bearer jwt-123');

    const loginReq = getRequestFulfilled()({ url: '/api/v1/auth/login', headers: {} });
    expect(loginReq.headers.Authorization).toBeUndefined();

    const refreshReq = getRequestFulfilled()({ url: '/api/v1/auth/refresh', headers: {} });
    expect(refreshReq.headers.Authorization).toBeUndefined();

    const logoutReq = getRequestFulfilled()({ url: '/api/v1/auth/logout', headers: {} });
    expect(logoutReq.headers.Authorization).toBe('Bearer jwt-123');
  });

  it('onResponseSuccess is called on fulfilled response', () => {
    expect(getResponseFulfilled()({ data: 'foo' })).toEqual({ data: 'foo' });
  });

  it('onResponseError calls onUnauthenticated on 401 when no refresh token is present', async () => {
    const rejectError = {
      config: { url: '/api/v1/me', headers: {} },
      response: {
        statusText: 'Unauthorized',
        status: 401,
        data: '',
      },
    };
    await expect(getResponseRejected()(rejectError)).rejects.toEqual(rejectError);
    expect(onUnauthenticated).toHaveBeenCalledTimes(1);
  });

  it('onResponseError ignores 401 from auth endpoints without refreshing or triggering onUnauthenticated', async () => {
    Storage.local.set(REFRESH_TOKEN_KEY, 'refresh-1');
    const postSpy = vi.spyOn(axios, 'post');
    const rejectError = {
      config: { url: '/api/v1/auth/login', headers: {} },
      response: {
        status: 401,
        data: { error: { code: 'INVALID_CREDENTIALS', message: 'Invalid email or password' } },
      },
    };

    await expect(getResponseRejected()(rejectError)).rejects.toEqual(rejectError);
    expect(postSpy).not.toHaveBeenCalled();
    expect(onUnauthenticated).not.toHaveBeenCalled();
  });

  it('onResponseError refreshes token on 401 with empty body and retries original request', async () => {
    Storage.local.set(AUTHENTICATION_TOKEN_KEY, 'expired-jwt');
    Storage.local.set(REFRESH_TOKEN_KEY, 'old-refresh');

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: { accessToken: 'new-jwt', refreshToken: 'new-refresh', expiresIn: 1800, role: 'CUSTOMER' },
    });
    const requestSpy = vi.spyOn(axios, 'request').mockResolvedValue({ status: 200, data: { ok: true } });

    const originalError = {
      config: { url: '/api/v1/me', headers: {} },
      response: { status: 401, data: '' },
    };

    const result = await getResponseRejected()(originalError);
    expect(result).toEqual({ status: 200, data: { ok: true } });
    expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/refresh', { refreshToken: 'old-refresh' });
    expect(requestSpy).toHaveBeenCalledWith(
      expect.objectContaining({
        url: '/api/v1/me',
        _retry: true,
        headers: expect.objectContaining({ Authorization: 'Bearer new-jwt' }),
      }),
    );
    expect(Storage.local.get(AUTHENTICATION_TOKEN_KEY)).toBe('new-jwt');
    expect(Storage.local.get(REFRESH_TOKEN_KEY)).toBe('new-refresh');
    expect(onUnauthenticated).not.toHaveBeenCalled();
  });

  it('deduplicates concurrent 401 responses into a single refresh request', async () => {
    Storage.session.set(AUTHENTICATION_TOKEN_KEY, 'expired-jwt');
    Storage.session.set(REFRESH_TOKEN_KEY, 'session-refresh');

    let resolveRefresh!: (value: any) => void;
    const postSpy = vi.spyOn(axios, 'post').mockImplementation(
      () =>
        new Promise(resolve => {
          resolveRefresh = resolve;
        }),
    );
    const requestSpy = vi.spyOn(axios, 'request').mockResolvedValue({ status: 200, data: 'ok' });

    const rejected = getResponseRejected();
    const p1 = rejected({ config: { url: '/api/v1/me', headers: {} }, response: { status: 401, data: '' } });
    const p2 = rejected({ config: { url: '/api/v1/me/wallet', headers: {} }, response: { status: 401, data: '' } });

    resolveRefresh({ data: { accessToken: 'rotated-jwt', refreshToken: 'rotated-refresh' } });

    await Promise.all([p1, p2]);
    expect(postSpy).toHaveBeenCalledTimes(1);
    expect(requestSpy).toHaveBeenCalledTimes(2);
    expect(Storage.session.get(AUTHENTICATION_TOKEN_KEY)).toBe('rotated-jwt');
    expect(Storage.session.get(REFRESH_TOKEN_KEY)).toBe('rotated-refresh');
    expect(onUnauthenticated).not.toHaveBeenCalled();
  });

  it('calls onUnauthenticated when refresh fails', async () => {
    Storage.local.set(REFRESH_TOKEN_KEY, 'revoked-refresh');
    const refreshError = new Error('Refresh failed');
    vi.spyOn(axios, 'post').mockRejectedValue(refreshError);

    const originalError = {
      config: { url: '/api/v1/stores', headers: {} },
      response: { status: 401, data: '' },
    };

    await expect(getResponseRejected()(originalError)).rejects.toBe(refreshError);
    expect(onUnauthenticated).toHaveBeenCalledTimes(1);
  });

  it('calls onUnauthenticated on 403 ACCOUNT_LOCKED or STORE_INACTIVE from non-auth endpoints', async () => {
    const lockedError = {
      config: { url: '/api/v1/products', headers: {} },
      response: {
        status: 403,
        data: { error: { code: 'ACCOUNT_LOCKED', message: 'Account is locked' } },
      },
    };
    await expect(getResponseRejected()(lockedError)).rejects.toEqual(lockedError);
    expect(onUnauthenticated).toHaveBeenCalledTimes(1);

    const forbiddenError = {
      config: { url: '/api/v1/reports/POINTS', headers: {} },
      response: {
        status: 403,
        data: { error: { code: 'REPORT_NOT_ALLOWED', message: 'Not allowed' } },
      },
    };
    await expect(getResponseRejected()(forbiddenError)).rejects.toEqual(forbiddenError);
    expect(onUnauthenticated).toHaveBeenCalledTimes(1);
  });
});
