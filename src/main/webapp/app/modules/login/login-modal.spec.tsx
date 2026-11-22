import { describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, waitFor } from '@testing-library/react';

import LoginModal from './login-modal';

const renderLoginModal = (overrides: Partial<React.ComponentProps<typeof LoginModal>> = {}) => {
  const props = {
    showModal: true,
    loginError: false,
    handleLogin: vi.fn(),
    handleClose: vi.fn(),
    ...overrides,
  };

  render(
    <MemoryRouter>
      <LoginModal {...props} />
    </MemoryRouter>,
  );

  return props;
};

describe('LoginModal', () => {
  it('renders masked password input with autocomplete attributes and accessible visibility toggle', () => {
    renderLoginModal();

    const emailInput = document.querySelector('[data-cy="email"]') as HTMLInputElement;
    const passwordInput = document.querySelector('[data-cy="password"]') as HTMLInputElement;
    const toggleBtn = document.querySelector('[data-cy="togglePasswordVisibility"]') as HTMLButtonElement;

    expect(emailInput.getAttribute('autocomplete')).toBe('username');
    expect(emailInput.getAttribute('spellcheck')).toBe('false');
    expect(emailInput.getAttribute('aria-invalid')).toBe('false');
    expect(passwordInput.type).toBe('password');
    expect(passwordInput.getAttribute('autocomplete')).toBe('current-password');
    expect(passwordInput.getAttribute('aria-invalid')).toBe('false');

    expect(toggleBtn.type).toBe('button');
    expect(toggleBtn.getAttribute('aria-pressed')).toBe('false');
    expect(toggleBtn.getAttribute('aria-label')).toBe('Show password');

    fireEvent.click(toggleBtn);

    expect(passwordInput.type).toBe('text');
    expect(toggleBtn.getAttribute('aria-pressed')).toBe('true');
    expect(toggleBtn.getAttribute('aria-label')).toBe('Hide password');

    fireEvent.click(toggleBtn);

    expect(passwordInput.type).toBe('password');
    expect(toggleBtn.getAttribute('aria-pressed')).toBe('false');
    expect(toggleBtn.getAttribute('aria-label')).toBe('Show password');
  });

  it('shows accessible validation errors only after interaction/submit', async () => {
    const props = renderLoginModal();
    const form = document.querySelector('#login-page form') as HTMLFormElement;
    const emailInput = document.querySelector('[data-cy="email"]') as HTMLInputElement;
    const passwordInput = document.querySelector('[data-cy="password"]') as HTMLInputElement;

    fireEvent.submit(form);

    await waitFor(() => {
      expect(emailInput.getAttribute('aria-invalid')).toBe('true');
      expect(passwordInput.getAttribute('aria-invalid')).toBe('true');
      expect(emailInput.getAttribute('aria-describedby')).toContain('email-error');
      expect(passwordInput.getAttribute('aria-describedby')).toContain('password-error');
    });
    expect(props.handleLogin).not.toHaveBeenCalled();
  });

  it('submits entered credentials via handleLogin', async () => {
    const props = renderLoginModal();

    const emailInput = document.querySelector('[data-cy="email"]') as HTMLInputElement;
    const passwordInput = document.querySelector('[data-cy="password"]') as HTMLInputElement;
    const form = document.querySelector('#login-page form') as HTMLFormElement;

    fireEvent.change(emailInput, { target: { value: 'customer@loyalty.local' } });
    fireEvent.change(passwordInput, { target: { value: 'Secret123!' } });
    fireEvent.submit(form);

    await waitFor(() => {
      expect(props.handleLogin).toHaveBeenCalledWith('customer@loyalty.local', 'Secret123!', false);
    });
  });
});
