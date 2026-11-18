import { Storage } from 'react-jhipster';

import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios';

import { AUTHENTICATION_TOKEN_KEY, REFRESH_TOKEN_KEY } from 'app/shared/jhipster/constants';

const TIMEOUT = 1 * 60 * 1000;
axios.defaults.timeout = TIMEOUT;
axios.defaults.baseURL = SERVER_API_URL;

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

const PUBLIC_AUTH_PATH_PATTERN = /\/api\/(?:v1\/)?auth\/(?:login|register|verify-otp|resend-otp|refresh)(?:\?|$)/;
const LOGOUT_PATH_PATTERN = /\/api\/(?:v1\/)?auth\/logout(?:\?|$)/;
const LEGACY_AUTH_PATH_PATTERN = /\/api\/authenticate(?:\?|$)/;
const SESSION_INVALID_ERROR_CODES = new Set(['ACCOUNT_LOCKED', 'STORE_INACTIVE']);

let refreshPromise: Promise<string> | null = null;
let requestInterceptorId: number | null = null;
let responseInterceptorId: number | null = null;

const isAuthEndpoint = (url?: string): boolean => {
  if (!url) {
    return false;
  }
  const normalizedUrl = url.startsWith('/') ? url : `/${url}`;
  return (
    PUBLIC_AUTH_PATH_PATTERN.test(normalizedUrl) || LOGOUT_PATH_PATTERN.test(normalizedUrl) || LEGACY_AUTH_PATH_PATTERN.test(normalizedUrl)
  );
};

const isPublicNoAuthHeaderEndpoint = (url?: string): boolean => {
  if (!url) {
    return false;
  }
  const normalizedUrl = url.startsWith('/') ? url : `/${url}`;
  return PUBLIC_AUTH_PATH_PATTERN.test(normalizedUrl) || LEGACY_AUTH_PATH_PATTERN.test(normalizedUrl);
};

const getRefreshTokenWithStorage = (): { refreshToken: string; useLocal: boolean } | null => {
  const localRefresh = Storage.local.get(REFRESH_TOKEN_KEY);
  if (localRefresh) {
    return { refreshToken: localRefresh, useLocal: true };
  }
  const sessionRefresh = Storage.session.get(REFRESH_TOKEN_KEY);
  if (sessionRefresh) {
    return { refreshToken: sessionRefresh, useLocal: false };
  }
  return null;
};

const persistTokens = (accessToken: string, refreshToken: string | undefined, useLocal: boolean) => {
  const storage = useLocal ? Storage.local : Storage.session;
  storage.set(AUTHENTICATION_TOKEN_KEY, accessToken);
  if (refreshToken) {
    storage.set(REFRESH_TOKEN_KEY, refreshToken);
  }
};

const performTokenRefresh = async (): Promise<string> => {
  const stored = getRefreshTokenWithStorage();
  if (!stored) {
    throw new Error('No refresh token available');
  }

  const response = await axios.post<{ accessToken?: string; refreshToken?: string }>('/api/v1/auth/refresh', {
    refreshToken: stored.refreshToken,
  });

  const newAccessToken = response?.data?.accessToken;
  const newRefreshToken = response?.data?.refreshToken;
  if (!newAccessToken) {
    throw new Error('Refresh response did not include an accessToken');
  }

  const useLocal = Boolean(Storage.local.get(REFRESH_TOKEN_KEY) || Storage.local.get(AUTHENTICATION_TOKEN_KEY) || stored.useLocal);
  persistTokens(newAccessToken, newRefreshToken, useLocal);
  return newAccessToken;
};

const setupAxiosInterceptors = (onUnauthenticated: () => void) => {
  refreshPromise = null;
  if (requestInterceptorId !== null) {
    axios.interceptors.request.eject(requestInterceptorId);
  }
  if (responseInterceptorId !== null) {
    axios.interceptors.response.eject(responseInterceptorId);
  }

  const onRequestSuccess = (config: InternalAxiosRequestConfig) => {
    const token = Storage.local.get(AUTHENTICATION_TOKEN_KEY) || Storage.session.get(AUTHENTICATION_TOKEN_KEY);
    if (token && !isPublicNoAuthHeaderEndpoint(config.url)) {
      config.headers = config.headers ?? ({} as InternalAxiosRequestConfig['headers']);
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  };

  const onResponseSuccess = response => response;

  const onResponseError = async (err: AxiosError) => {
    const status = err.status ?? err.response?.status ?? 0;
    const originalRequest = err.config as RetryableRequestConfig | undefined;
    const url = originalRequest?.url;
    const errorCode = (err.response?.data as { error?: { code?: string } } | undefined)?.error?.code;

    if (isAuthEndpoint(url)) {
      return Promise.reject(err);
    }

    if (status === 403 && errorCode && SESSION_INVALID_ERROR_CODES.has(errorCode)) {
      onUnauthenticated();
      return Promise.reject(err);
    }

    if (status === 401) {
      const stored = getRefreshTokenWithStorage();
      if (stored && originalRequest && !originalRequest._retry) {
        originalRequest._retry = true;
        try {
          if (!refreshPromise) {
            refreshPromise = performTokenRefresh().finally(() => {
              refreshPromise = null;
            });
          }
          const newAccessToken = await refreshPromise;
          originalRequest.headers = originalRequest.headers ?? ({} as InternalAxiosRequestConfig['headers']);
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
          return await axios.request(originalRequest);
        } catch (refreshError) {
          onUnauthenticated();
          return Promise.reject(refreshError instanceof Error ? refreshError : err);
        }
      }
      onUnauthenticated();
    }

    return Promise.reject(err);
  };

  requestInterceptorId = axios.interceptors.request.use(onRequestSuccess);
  responseInterceptorId = axios.interceptors.response.use(onResponseSuccess, onResponseError);
};

export default setupAxiosInterceptors;
