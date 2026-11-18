import { describe, expect, it } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { render } from '@testing-library/react';

import { AccountMenu } from './account';

describe('AccountMenu', () => {
  it('should render an authenticated AccountMenu with single and all-device logout links', () => {
    const { container } = render(
      <MemoryRouter>
        <ul>
          <AccountMenu isAuthenticated userEmail="customer@loyalty.local" role="CUSTOMER" />
        </ul>
      </MemoryRouter>,
    );

    const html = container.innerHTML;
    expect(html).not.toContain('/login');
    expect(html).toContain('/logout');
    expect(html).toContain('allDevices=true');
  });

  it('should render a guest AccountMenu with login and register links', () => {
    const { container } = render(
      <MemoryRouter>
        <ul>
          <AccountMenu isAuthenticated={false} />
        </ul>
      </MemoryRouter>,
    );

    const html = container.innerHTML;
    expect(html).toContain('/login');
    expect(html).toContain('/account/register');
    expect(html).not.toContain('/logout');
  });
});
