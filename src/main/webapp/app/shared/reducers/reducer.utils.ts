import {
  ActionReducerMapBuilder,
  AsyncThunk,
  SerializedError,
  SliceCaseReducers,
  UnknownAction,
  ValidateSliceCaseReducers,
  createSlice,
} from '@reduxjs/toolkit';
import { AxiosError, isAxiosError } from 'axios';

import { ErrorDetailItem, StandardErrorResponse } from 'app/shared/model/loyalty-api.model';

/**
 * Model for redux actions with pagination
 */
export type IQueryParams = { query?: string; page?: number; size?: number; sort?: string };

/**
 * Useful types for working with actions
 */
type GenericAsyncThunk = AsyncThunk<unknown, unknown, any>;
export type PendingAction = ReturnType<GenericAsyncThunk['pending']>;
export type RejectedAction = ReturnType<GenericAsyncThunk['rejected']>;
export type FulfilledAction = ReturnType<GenericAsyncThunk['fulfilled']>;

/**
 * Check if the async action type is rejected
 */
export function isRejectedAction(action: UnknownAction) {
  return action.type.endsWith('/rejected');
}

/**
 * Check if the async action type is pending
 */
export function isPendingAction(action: UnknownAction) {
  return action.type.endsWith('/pending');
}

/**
 * Check if the async action type is completed
 */
export function isFulfilledAction(action: UnknownAction) {
  return action.type.endsWith('/fulfilled');
}

const commonErrorProperties: (keyof SerializedError)[] = ['name', 'message', 'stack', 'code'];

/**
 * Serialize function used for async action errors,
 * since the default function from Redux Toolkit strips useful info from axios errors
 */
export const serializeAxiosError = (value: any): AxiosError | SerializedError => {
  if (typeof value === 'object' && value !== null) {
    if (isAxiosError(value)) {
      return value;
    }
    const simpleError: SerializedError = {};
    for (const property of commonErrorProperties) {
      if (typeof value[property] === 'string') {
        simpleError[property] = value[property];
      }
    }

    return simpleError;
  }
  return { message: String(value) };
};

export interface ParsedBackendError {
  status?: number;
  code?: string;
  message: string;
  details: ErrorDetailItem[];
  isNetworkOrServerError: boolean;
}

export const extractBackendErrorMessage = (error: unknown, fallback = 'Request failed'): string => {
  const axiosError = error as AxiosError<{ error?: { message?: string }; message?: string }> | undefined;
  return axiosError?.response?.data?.error?.message ?? axiosError?.response?.data?.message ?? axiosError?.message ?? fallback;
};

export const parseBackendError = (error: unknown, fallback = 'Request failed'): ParsedBackendError => {
  if (isAxiosError<StandardErrorResponse & { message?: string }>(error)) {
    const status = error.response?.status;
    const errorBody = error.response?.data?.error;
    const details = Array.isArray(errorBody?.details) ? errorBody.details : [];
    const message = errorBody?.message ?? error.response?.data?.message ?? error.message ?? fallback;
    return {
      status,
      code: errorBody?.code,
      message,
      details,
      isNetworkOrServerError: !error.response || (typeof status === 'number' && status >= 500),
    };
  }
  if (error instanceof Error) {
    return {
      message: error.message || fallback,
      details: [],
      isNetworkOrServerError: false,
    };
  }
  return {
    message: fallback,
    details: [],
    isNetworkOrServerError: false,
  };
};

export interface EntityState<T> {
  loading: boolean;
  errorMessage: string | null;
  entities: readonly T[];
  entity: T;
  links?: any;
  updating: boolean;
  totalItems?: number;
  updateSuccess: boolean;
}

/**
 * A wrapper on top of createSlice from Redux Toolkit to extract
 * common reducers and matchers used by entities
 */
export const createEntitySlice = <T, Reducers extends SliceCaseReducers<EntityState<T>>>({
  name = '',
  initialState,
  reducers,
  extraReducers,
  skipRejectionHandling,
}: {
  name: string;
  initialState: EntityState<T>;
  reducers?: ValidateSliceCaseReducers<EntityState<T>, Reducers>;
  extraReducers?: (builder: ActionReducerMapBuilder<EntityState<T>>) => void;
  skipRejectionHandling?: boolean;
}) => {
  return createSlice({
    name,
    initialState,
    reducers: {
      /**
       * Reset the entity state to initial state
       */
      reset() {
        return initialState;
      },
      ...reducers,
    },
    extraReducers(builder) {
      extraReducers?.(builder);
      /*
       * Common rejection logic is handled here.
       * If you want to add your own rejection logic, pass `skipRejectionHandling: true`
       * while calling `createEntitySlice`
       * */
      if (!skipRejectionHandling) {
        builder.addMatcher(isRejectedAction, state => {
          state.loading = false;
          state.updating = false;
          state.updateSuccess = false;
          state.errorMessage = null;
        });
      }
    },
  });
};
