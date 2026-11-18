import { Storage } from 'react-jhipster';

import { PayloadAction, createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import axios, { AxiosResponse } from 'axios';

import { AppThunk } from 'app/config/store';
import { AUTHENTICATION_TOKEN_KEY, Authority, REFRESH_TOKEN_KEY, toAuthority } from 'app/shared/jhipster/constants';
import { Role } from 'app/shared/model/enumerations/role.model';
import { setLocale } from 'app/shared/reducers/locale';

import { extractBackendErrorMessage, serializeAxiosError } from './reducer.utils';

export interface AccountInfo {
  id?: number;
  memberId?: number | null;
  storeId?: number | null;
  email?: string;
  login?: string;
  name?: string;
  role?: Role | string;
  qrCode?: string;
  tier?: string;
  memberSince?: string;
  authorities: string[];
  activated?: boolean;
  langKey?: string;
}

export interface JwtClaims {
  sub?: string;
  userId?: number;
  role?: string;
  memberId?: number;
  storeId?: number;
  exp?: number;
}

export interface ILoginResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  role: Role | string;
}

export interface IVerifyOtpUser {
  id: number;
  memberId: number;
  email: string;
  name: string;
  role: Role | string;
  qrCode: string;
}

export interface IVerifyOtpResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: IVerifyOtpUser;
}

export interface ICustomerProfileResponse {
  id: number;
  memberId: number;
  name: string;
  email: string;
  qrCode: string;
  tier: string;
  memberSince: string;
}

export interface ISessionResult {
  authenticated: boolean;
  account: AccountInfo;
}

export const initialState = {
  loading: false,
  isAuthenticated: false,
  loginSuccess: false,
  loginError: false, // Errors returned from server side
  showModalLogin: false,
  account: {} as AccountInfo,
  errorMessage: null as unknown as string, // Errors returned from server side
  redirectMessage: null as unknown as string,
  sessionHasBeenFetched: false,
  logoutUrl: null as unknown as string,
};

export type AuthenticationState = Readonly<typeof initialState>;

export const decodeJwtPayload = (token?: string | null): JwtClaims | null => {
  if (!token || typeof token !== 'string') {
    return null;
  }
  const parts = token.split('.');
  if (parts.length !== 3 || !parts[1]) {
    return null;
  }
  try {
    const base64 = parts[1]
      .replace(/-/g, '+')
      .replace(/_/g, '/')
      .padEnd(Math.ceil(parts[1].length / 4) * 4, '=');
    const binary = globalThis.atob(base64);
    const bytes = Uint8Array.from(binary, char => char.charCodeAt(0));
    const json = new TextDecoder().decode(bytes);
    const parsed = JSON.parse(json);
    return parsed && typeof parsed === 'object' ? (parsed as JwtClaims) : null;
  } catch {
    return null;
  }
};

export const isJwtExpired = (claims: JwtClaims | null): boolean => {
  if (!claims) {
    return true;
  }
  if (typeof claims.exp !== 'number') {
    return false;
  }
  return claims.exp * 1000 <= Date.now();
};

export const buildAccountFromClaims = (claims: JwtClaims | null, fallback?: { email?: string; role?: string }): AccountInfo => {
  const role = claims?.role ?? fallback?.role;
  const email = claims?.sub ?? fallback?.email;
  const authority = toAuthority(role);
  return {
    id: claims?.userId,
    memberId: claims?.memberId ?? null,
    storeId: claims?.storeId ?? null,
    email,
    login: email,
    role,
    authorities: authority ? [authority] : [],
    activated: Boolean(authority),
  };
};

const getStoredTokens = (): { accessToken?: string; refreshToken?: string; useLocal: boolean } => {
  const localAccess = Storage.local.get(AUTHENTICATION_TOKEN_KEY);
  const localRefresh = Storage.local.get(REFRESH_TOKEN_KEY);
  if (localAccess || localRefresh) {
    return { accessToken: localAccess, refreshToken: localRefresh, useLocal: true };
  }
  const sessionAccess = Storage.session.get(AUTHENTICATION_TOKEN_KEY);
  const sessionRefresh = Storage.session.get(REFRESH_TOKEN_KEY);
  return { accessToken: sessionAccess, refreshToken: sessionRefresh, useLocal: false };
};

export const storeAuthTokens = (accessToken?: string, refreshToken?: string, rememberMe = false) => {
  clearAuthToken();
  const storage = rememberMe ? Storage.local : Storage.session;
  if (accessToken) {
    storage.set(AUTHENTICATION_TOKEN_KEY, accessToken);
  }
  if (refreshToken) {
    storage.set(REFRESH_TOKEN_KEY, refreshToken);
  }
};

export const clearAuthToken = () => {
  if (Storage.local.get(AUTHENTICATION_TOKEN_KEY)) {
    Storage.local.remove(AUTHENTICATION_TOKEN_KEY);
  }
  if (Storage.session.get(AUTHENTICATION_TOKEN_KEY)) {
    Storage.session.remove(AUTHENTICATION_TOKEN_KEY);
  }
  if (Storage.local.get(REFRESH_TOKEN_KEY)) {
    Storage.local.remove(REFRESH_TOKEN_KEY);
  }
  if (Storage.session.get(REFRESH_TOKEN_KEY)) {
    Storage.session.remove(REFRESH_TOKEN_KEY);
  }
};

const enrichCustomerAccount = async (baseAccount: AccountInfo): Promise<AccountInfo> => {
  if (baseAccount.role !== (Role.CUSTOMER as string)) {
    return baseAccount;
  }
  const profileResponse = await axios.get<ICustomerProfileResponse>('/api/v1/me');
  const profile = profileResponse?.data;
  if (!profile) {
    return baseAccount;
  }
  return {
    ...baseAccount,
    id: profile.id ?? baseAccount.id,
    memberId: profile.memberId ?? baseAccount.memberId,
    name: profile.name ?? baseAccount.name,
    email: profile.email ?? baseAccount.email,
    login: profile.email ?? baseAccount.login,
    qrCode: profile.qrCode,
    tier: profile.tier,
    memberSince: profile.memberSince,
    role: Role.CUSTOMER,
    authorities: [Authority.CUSTOMER],
    activated: true,
  };
};

// Actions

export const getAccount = createAsyncThunk<ISessionResult>(
  'authentication/get_account',
  async () => {
    const { accessToken, refreshToken, useLocal } = getStoredTokens();
    if (!accessToken && !refreshToken) {
      return { authenticated: false, account: {} as AccountInfo };
    }

    let claims = decodeJwtPayload(accessToken);
    let fallbackRole: string | undefined;

    if ((!claims || isJwtExpired(claims)) && refreshToken) {
      try {
        const refreshResponse = await axios.post<ILoginResponse>('/api/v1/auth/refresh', { refreshToken });
        const newAccessToken = refreshResponse?.data?.accessToken;
        const newRefreshToken = refreshResponse?.data?.refreshToken;
        fallbackRole = refreshResponse?.data?.role;
        if (!newAccessToken) {
          clearAuthToken();
          return { authenticated: false, account: {} as AccountInfo };
        }
        storeAuthTokens(newAccessToken, newRefreshToken ?? refreshToken, useLocal);
        claims = decodeJwtPayload(newAccessToken);
      } catch {
        clearAuthToken();
        return { authenticated: false, account: {} as AccountInfo };
      }
    } else if (!claims || isJwtExpired(claims)) {
      clearAuthToken();
      return { authenticated: false, account: {} as AccountInfo };
    }

    const baseAccount = buildAccountFromClaims(claims, { role: fallbackRole });
    if (!baseAccount.authorities.length) {
      clearAuthToken();
      return { authenticated: false, account: {} as AccountInfo };
    }

    const account = await enrichCustomerAccount(baseAccount);
    return { authenticated: true, account };
  },
  {
    serializeError: serializeAxiosError,
  },
);

export const getSession = (): AppThunk<Promise<void>> => async (dispatch, getState) => {
  await dispatch(getAccount());

  const { account } = getState().authentication;
  if (account?.langKey) {
    const langKey = Storage.session.get('locale', account.langKey);
    await dispatch(setLocale(langKey));
  }
};

interface IAuthParams {
  email: string;
  password: string;
  rememberMe?: boolean;
}

export const authenticate = createAsyncThunk(
  'authentication/login',
  async (auth: IAuthParams) => axios.post<ILoginResponse>('/api/v1/auth/login', { email: auth.email, password: auth.password }),
  {
    serializeError: serializeAxiosError,
  },
);

export const login: (email: string, password: string, rememberMe?: boolean) => AppThunk<Promise<void>> =
  (email, password, rememberMe = false) =>
  async dispatch => {
    const result = await dispatch(authenticate({ email, password, rememberMe }));
    if (!authenticate.fulfilled.match(result)) {
      return;
    }

    const response = result.payload as AxiosResponse<ILoginResponse>;
    const bearerToken = response?.headers?.authorization;
    const jwt = bearerToken?.startsWith('Bearer ') ? bearerToken.slice(7, bearerToken.length) : response?.data?.accessToken;
    const refreshToken = response?.data?.refreshToken;
    const role = response?.data?.role;

    storeAuthTokens(jwt, refreshToken, rememberMe);

    if (role === (Role.CUSTOMER as string)) {
      await dispatch(getSession());
    }
  };

export const completeOtpLogin =
  (payload: IVerifyOtpResponse, rememberMe = false): AppThunk =>
  dispatch => {
    storeAuthTokens(payload.accessToken, payload.refreshToken, rememberMe);
    const authority = toAuthority(payload.user?.role) ?? Authority.CUSTOMER;
    dispatch(
      setAuthenticatedAccount({
        id: payload.user.id,
        memberId: payload.user.memberId,
        email: payload.user.email,
        login: payload.user.email,
        name: payload.user.name,
        role: payload.user.role,
        qrCode: payload.user.qrCode,
        authorities: [authority],
        activated: true,
      }),
    );
  };

export const logout: (allDevices?: boolean) => AppThunk<Promise<void>> =
  (allDevices = false) =>
  async dispatch => {
    const refreshToken = Storage.local.get(REFRESH_TOKEN_KEY) || Storage.session.get(REFRESH_TOKEN_KEY);
    if (refreshToken) {
      try {
        await axios.post('/api/v1/auth/logout', { refreshToken, allDevices });
      } catch {
        // Client must delete both tokens whatever the response
      }
    }
    clearAuthToken();
    dispatch(logoutSession());
  };

export const clearAuthentication = (messageKey: string) => dispatch => {
  clearAuthToken();
  dispatch(authError(messageKey));
  dispatch(clearAuth());
};

export const AuthenticationSlice = createSlice({
  name: 'authentication',
  initialState,
  reducers: {
    logoutSession() {
      return {
        ...initialState,
        sessionHasBeenFetched: true,
        showModalLogin: true,
      };
    },
    authError(state, action) {
      return {
        ...state,
        showModalLogin: true,
        redirectMessage: action.payload,
      };
    },
    clearAuth(state) {
      return {
        ...state,
        loading: false,
        showModalLogin: true,
        isAuthenticated: false,
        account: {} as AccountInfo,
      };
    },
    setAuthenticatedAccount(state, action: PayloadAction<AccountInfo>) {
      return {
        ...state,
        loading: false,
        isAuthenticated: true,
        loginSuccess: true,
        loginError: false,
        showModalLogin: false,
        sessionHasBeenFetched: true,
        errorMessage: null as unknown as string,
        account: action.payload,
      };
    },
  },
  extraReducers(builder) {
    builder
      .addCase(authenticate.rejected, (_state, action) => ({
        ...initialState,
        sessionHasBeenFetched: true,
        errorMessage: extractBackendErrorMessage(action.error),
        showModalLogin: true,
        loginError: true,
      }))
      .addCase(authenticate.fulfilled, (state, action) => {
        const data = action.payload?.data;
        const claims = decodeJwtPayload(data?.accessToken);
        const account = buildAccountFromClaims(claims, {
          email: action.meta?.arg?.email,
          role: data?.role,
        });
        const isAuthenticated = account.authorities.length > 0;
        return {
          ...state,
          loading: false,
          isAuthenticated,
          account,
          loginError: false,
          showModalLogin: false,
          loginSuccess: true,
          sessionHasBeenFetched: true,
          errorMessage: null as unknown as string,
        };
      })
      .addCase(getAccount.rejected, (_state, action) => ({
        ...initialState,
        loading: false,
        isAuthenticated: false,
        sessionHasBeenFetched: true,
        showModalLogin: true,
        errorMessage: extractBackendErrorMessage(action.error),
      }))
      .addCase(getAccount.fulfilled, (state, action) => {
        const isAuthenticated = Boolean(action.payload?.authenticated);
        return {
          ...state,
          isAuthenticated,
          loading: false,
          sessionHasBeenFetched: true,
          account: action.payload?.account ?? ({} as AccountInfo),
        };
      })
      .addCase(authenticate.pending, state => {
        state.loading = true;
        state.loginError = false;
      })
      .addCase(getAccount.pending, state => {
        state.loading = true;
      });
  },
});

export const { logoutSession, authError, clearAuth, setAuthenticatedAccount } = AuthenticationSlice.actions;

// Reducer
export default AuthenticationSlice.reducer;
