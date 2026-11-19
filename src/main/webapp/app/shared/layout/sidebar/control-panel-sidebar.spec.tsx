import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen } from '@testing-library/react';

import ControlPanelSidebar from './control-panel-sidebar';

const mockMatchMedia = (matches: boolean) => {
  Object.defineProperty(window, 'matchMedia', {
    writable: true,
    configurable: true,
    value: vi.fn().mockImplementation((query: string) => ({
      matches,
      media: query,
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn(),
    })),
  });
};

describe('ControlPanelSidebar', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders all Admin control panel navigation links on the left sidebar on desktop and marks the current route', () => {
    mockMatchMedia(true);

    render(
      <MemoryRouter initialEntries={['/admin/store-managers']}>
        <ControlPanelSidebar open={false} showOpenAPI onClose={vi.fn()} />
      </MemoryRouter>,
    );

    const sidebar = document.querySelector('[data-cy="controlPanelSidebar"]');
    expect(sidebar).toBeTruthy();
    expect(sidebar?.getAttribute('role')).toBeNull();

    const storeManagersLink = screen.getByRole('link', { name: 'Store Managers' });
    expect(storeManagersLink.getAttribute('aria-current')).toBe('page');
    expect(screen.getByRole('link', { name: 'Stores' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Products & Categories' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Earning Rules' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Rewards & Vouchers' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Membership Tiers' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Reports' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'System Config' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Audit Logs' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'System Health' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'API Docs' })).toBeTruthy();
  });

  it('omits API Docs when showOpenAPI is false', () => {
    mockMatchMedia(true);

    render(
      <MemoryRouter initialEntries={['/admin/stores']}>
        <ControlPanelSidebar open={false} showOpenAPI={false} onClose={vi.fn()} />
      </MemoryRouter>,
    );

    expect(screen.queryByRole('link', { name: 'API Docs' })).toBeNull();
  });

  it('behaves as a modal-like dialog drawer on narrow viewports and closes on Escape or close click', () => {
    mockMatchMedia(false);
    const onClose = vi.fn();

    render(
      <MemoryRouter initialEntries={['/admin/stores']}>
        <ControlPanelSidebar open showOpenAPI={false} onClose={onClose} />
      </MemoryRouter>,
    );

    const dialogDrawer = screen.getByRole('dialog', { name: 'Control Panel' });
    expect(dialogDrawer.getAttribute('aria-modal')).toBe('true');

    fireEvent.keyDown(document, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);

    fireEvent.click(screen.getByRole('button', { name: 'Close control panel' }));
    expect(onClose).toHaveBeenCalledTimes(2);
  });
});
