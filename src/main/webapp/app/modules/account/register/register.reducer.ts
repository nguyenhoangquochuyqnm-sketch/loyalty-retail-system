import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import axios from 'axios';

import { AppThunk } from 'app/config/store';
import { IVerifyOtpResponse, completeOtpLogin } from 'app/shared/reducers/authentication';
import { extractBackendErrorMessage, serializeAxiosError } from 'app/shared/reducers/reducer.utils';

const initialState = {
  loading: false,
  registrationSuccess: false,
  registrationFailure: false,
  verificationSuccess: false,
  verificationFailure: false,
  pendingEmail: null as string | null,
  expiresInSeconds: null as number | null,
  errorMessage: null as string | null,
  successMessage: null as string | null,
};

export type RegisterState = Readonly<typeof initialState>;

export interface IRegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface IVerifyOtpRequest {
  email: string;
  otp: string;
}

// Actions

export const handleRegister = createAsyncThunk(
  'register/create_account',
  async (data: IRegisterRequest) => axios.post<{ message: string; expiresInSeconds: number }>('/api/v1/auth/register', data),
  { serializeError: serializeAxiosError },
);

export const verifyOtp = createAsyncThunk(
  'register/verify_otp',
  async (data: IVerifyOtpRequest) => axios.post<IVerifyOtpResponse>('/api/v1/auth/verify-otp', data),
  { serializeError: serializeAxiosError },
);

export const resendOtp = createAsyncThunk(
  'register/resend_otp',
  async (email: string) => axios.post<{ message: string; expiresInSeconds: number }>('/api/v1/auth/resend-otp', { email }),
  { serializeError: serializeAxiosError },
);

export const submitOtpVerification =
  (data: IVerifyOtpRequest): AppThunk<Promise<boolean>> =>
  async dispatch => {
    const result = await dispatch(verifyOtp(data));
    if (verifyOtp.fulfilled.match(result)) {
      dispatch(completeOtpLogin(result.payload.data));
      return true;
    }
    return false;
  };

export const RegisterSlice = createSlice({
  name: 'register',
  initialState,
  reducers: {
    reset() {
      return initialState;
    },
  },
  extraReducers(builder) {
    builder
      .addCase(handleRegister.pending, state => {
        state.loading = true;
        state.registrationFailure = false;
        state.errorMessage = null;
      })
      .addCase(handleRegister.rejected, (_state, action) => ({
        ...initialState,
        registrationFailure: true,
        errorMessage: extractBackendErrorMessage(action.error),
      }))
      .addCase(handleRegister.fulfilled, (_state, action) => ({
        ...initialState,
        registrationSuccess: true,
        pendingEmail: action.meta.arg.email,
        expiresInSeconds: action.payload?.data?.expiresInSeconds ?? 300,
        successMessage: action.payload?.data?.message ?? 'OTP sent successfully. Please check your email.',
      }))
      .addCase(verifyOtp.pending, state => {
        state.loading = true;
        state.verificationFailure = false;
        state.errorMessage = null;
      })
      .addCase(verifyOtp.rejected, (state, action) => {
        state.loading = false;
        state.verificationFailure = true;
        state.errorMessage = extractBackendErrorMessage(action.error);
      })
      .addCase(verifyOtp.fulfilled, state => {
        state.loading = false;
        state.verificationSuccess = true;
        state.verificationFailure = false;
        state.errorMessage = null;
      })
      .addCase(resendOtp.pending, state => {
        state.loading = true;
        state.errorMessage = null;
      })
      .addCase(resendOtp.rejected, (state, action) => {
        state.loading = false;
        state.errorMessage = extractBackendErrorMessage(action.error);
      })
      .addCase(resendOtp.fulfilled, (state, action) => {
        state.loading = false;
        state.expiresInSeconds = action.payload?.data?.expiresInSeconds ?? 300;
        state.successMessage = action.payload?.data?.message ?? 'OTP sent successfully. Please check your email.';
      });
  },
});

export const { reset } = RegisterSlice.actions;

// Reducer
export default RegisterSlice.reducer;
