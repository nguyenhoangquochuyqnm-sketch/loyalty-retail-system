import { beforeAll, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { TranslatorContext } from 'react-jhipster';
import { MemoryRouter, Route, Routes } from 'react-router';

import { configureStore } from '@reduxjs/toolkit';
import { render } from '@testing-library/react';
import { Provider } from 'react-redux';

import { Authority } from 'app/shared/jhipster/constants';

import PrivateRoute, { hasAnyAuthority } from './private-route';

const TestComp = () => <div>Test</div>;

describe('private-route component', () => {
  beforeAll(() => {
    TranslatorContext.registerTranslations('en', {
      'error.http.403': 'You are not authorized to access this page.',
    });
  });

  const wrapper = (Elem: React.JSX.Element, authentication) => {
    const store = configureStore({
      reducer: {
        authentication: () => authentication,
      },
    });
    return render(
      <Provider store={store}>
        <MemoryRouter>{Elem}</MemoryRouter>
      </Provider>,
    );
  };

  it('should throw error when falsy children are provided', () => {
    const originalError = console.error;
    console.error = vi.fn();
    expect(() =>
      wrapper(<PrivateRoute>{null}</PrivateRoute>, {
        isAuthenticated: true,
        sessionHasBeenFetched: true,
        account: {
          authorities: [],
        },
      }),
    ).toThrow(Error);
    console.error = originalError;
  });

  it('should render an error message when the user has no authorities', () => {
    const { container } = wrapper(
      <PrivateRoute>
        <TestComp />
      </PrivateRoute>,
      {
        isAuthenticated: true,
        sessionHasBeenFetched: true,
        account: {
          authorities: [],
        },
      },
    );
    expect(container.innerHTML).toMatch(/<div class="insufficient-authority"><div class="alert alert-danger">.*<\/div><\/div>/);
  });

  it('should render a route for the component provided when authenticated', () => {
    const { container } = wrapper(
      <PrivateRoute hasAnyAuthorities={[Authority.ADMIN]}>
        <TestComp />
      </PrivateRoute>,
      {
        isAuthenticated: true,
        sessionHasBeenFetched: true,
        account: {
          authorities: [Authority.ADMIN],
        },
      },
    );
    expect(container.innerHTML).toEqual('<div>Test</div>');
  });

  it('should redirect when not authenticated', () => {
    const { container } = wrapper(
      <Routes>
        <Route
          path="/"
          element={
            <PrivateRoute>
              <TestComp />
            </PrivateRoute>
          }
        />
        <Route path="/login" element={<div>Login</div>} />
      </Routes>,
      {
        isAuthenticated: false,
        sessionHasBeenFetched: true,
        account: {
          authorities: [Authority.CUSTOMER],
        },
      },
    );
    expect(container.innerHTML).not.toEqual('<div>Test</div>');
    expect(container.innerHTML).toEqual('<div>Login</div>');
  });
});

describe('hasAnyAuthority', () => {
  it('should return false when authorities is invalid', () => {
    expect(hasAnyAuthority(undefined, undefined)).toEqual(false);
    expect(hasAnyAuthority(null, [])).toEqual(false);
    expect(hasAnyAuthority([], [])).toEqual(false);
    expect(hasAnyAuthority([], [Authority.CUSTOMER])).toEqual(false);
  });

  it('should return true when authorities is valid and hasAnyAuthorities is empty', () => {
    expect(hasAnyAuthority([Authority.CUSTOMER], [])).toEqual(true);
    expect(hasAnyAuthority([Authority.CASHIER], [])).toEqual(true);
  });

  it('should return true when authorities is valid and hasAnyAuthorities contains an authority', () => {
    expect(hasAnyAuthority([Authority.CUSTOMER], [Authority.CUSTOMER])).toEqual(true);
    expect(hasAnyAuthority([Authority.CASHIER], [Authority.CASHIER, Authority.STORE_MANAGER])).toEqual(true);
    expect(hasAnyAuthority([Authority.STORE_MANAGER], [Authority.STORE_MANAGER, Authority.ADMIN])).toEqual(true);
    expect(hasAnyAuthority([Authority.ADMIN], [Authority.ADMIN])).toEqual(true);
  });

  it('should return false when authorities is valid and hasAnyAuthorities does not contain an authority', () => {
    expect(hasAnyAuthority([Authority.CUSTOMER], [Authority.ADMIN])).toEqual(false);
    expect(hasAnyAuthority([Authority.CASHIER], [Authority.STORE_MANAGER, Authority.ADMIN])).toEqual(false);
    expect(hasAnyAuthority([Authority.CUSTOMER, Authority.CASHIER], ['ROLECUSTOMER', 'ROLEADMIN'])).toEqual(false);
  });
});
