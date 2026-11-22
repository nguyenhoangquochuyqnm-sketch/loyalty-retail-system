import { beforeEach, describe, expect, it } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { render } from '@testing-library/react';
import { Provider } from 'react-redux';

import initStore from 'app/config/store';
import { Authority } from 'app/shared/jhipster/constants';

import Header, { IHeaderProps } from './header';

describe('Header', () => {
  const renderHeader = (props: IHeaderProps) => {
    const store = initStore();
    const { container } = render(
      <Provider store={store}>
        <MemoryRouter>
          <Header {...props} />
        </MemoryRouter>
      </Provider>,
    );
    return container.innerHTML;
  };

  const baseProps: IHeaderProps = {
    isAuthenticated: true,
    isAdmin: true,
    authorities: [Authority.ADMIN],
    userEmail: 'admin@loyalty.local',
    role: 'ADMIN',
    currentLocale: 'en',
    ribbonEnv: 'dev',
    isInProduction: false,
    isOpenAPIEnabled: true,
    hasSidebar: true,
    sidebarOpen: false,
  };

  beforeEach(() => {
    // Keep clean DOM per test
  });

  it('should render sidebar toggle and dev ribbon instead of topbar admin dropdown when authenticated as ADMIN in dev profile', () => {
    const html = renderHeader(baseProps);

    expect(html).toContain('navbar');
    expect(html).toContain('controlPanelToggleBtn');
    expect(html).toContain('account-menu');
    expect(html).toContain('ribbon');
    expect(html).not.toContain('admin-menu');
    expect(html).not.toContain('entity-menu');
  });

  it('should omit dev ribbon in production profile', () => {
    const html = renderHeader({
      ...baseProps,
      ribbonEnv: 'prod',
      isInProduction: true,
      isOpenAPIEnabled: false,
    });

    expect(html).toContain('controlPanelToggleBtn');
    expect(html).not.toContain('ribbon');
  });

  it('should render customer navigation links for CUSTOMER role', () => {
    const html = renderHeader({
      ...baseProps,
      isAdmin: false,
      hasSidebar: false,
      authorities: [Authority.CUSTOMER],
      userEmail: 'customer@loyalty.local',
      role: 'CUSTOMER',
      isInProduction: true,
    });

    expect(html).not.toContain('controlPanelToggleBtn');
    expect(html).toContain('customerMobileNav');
    expect(html).toContain('/customer/rewards');
    expect(html).toContain('/customer/vouchers');
    expect(html).toContain('/customer/ledger');
    expect(html).toContain('/customer/invoices');
  });

  it('should omit customerMobileNav for non-customer roles and guests', () => {
    const adminHtml = renderHeader(baseProps);
    expect(adminHtml).not.toContain('customerMobileNav');

    const guestHtml = renderHeader({
      ...baseProps,
      isAuthenticated: false,
      isAdmin: false,
      hasSidebar: false,
      authorities: [],
      userEmail: undefined,
      role: undefined,
      isInProduction: true,
    });
    expect(guestHtml).not.toContain('customerMobileNav');
  });

  it('should render guest Home and Account links when unauthenticated', () => {
    const html = renderHeader({
      ...baseProps,
      isAuthenticated: false,
      isAdmin: false,
      hasSidebar: false,
      authorities: [],
      userEmail: undefined,
      role: undefined,
      isInProduction: true,
    });

    expect(html).not.toContain('controlPanelToggleBtn');
    expect(html).toContain('/login');
    expect(html).toContain('/account/register');
  });
});
