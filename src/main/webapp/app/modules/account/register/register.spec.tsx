import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router';
import { configureStore } from '@reduxjs/toolkit';

import { fireEvent, render, waitFor } from '@testing-library/react';
import axios from 'axios';
import { TranslatorContext } from 'react-jhipster';

import authentication from 'app/shared/reducers/authentication';

import register from './register.reducer';
import RegisterPage from './register';

const createTestStore = () =>
  configureStore({
    reducer: {
      authentication,
      register,
    },
  });

const renderRegisterPage = () => {
  const store = createTestStore();
  render(
    <Provider store={store}>
      <MemoryRouter>
        <RegisterPage />
      </MemoryRouter>
    </Provider>,
  );
  return store;
};

describe('RegisterPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    TranslatorContext.registerTranslations('en', {
      global: {
        form: {
          'email.label': 'Email',
          'email.placeholder': 'Your email',
          'newpassword.label': 'New password',
          'newpassword.placeholder': 'New password',
          'confirmpassword.label': 'New password confirmation',
          'confirmpassword.placeholder': 'Confirm the new password',
        },
        messages: {
          validate: {
            email: {
              required: 'Your email is required.',
              invalid: 'Your email is invalid.',
              minlength: 'Your email is required to be at least 5 characters.',
              maxlength: 'Your email cannot be longer than 50 characters.',
            },
            newpassword: {
              required: 'Your password is required.',
            },
            confirmpassword: {
              required: 'Your confirmation password is required.',
            },
          },
          error: {
            dontmatch: 'The password and its confirmation do not match!',
          },
        },
      },
      register: {
        title: 'Registration',
        form: {
          button: 'Register',
        },
      },
    });
  });

  it('renders without password strength bar, with autofill attributes, and toggles password visibility', () => {
    renderRegisterPage();

    expect(document.body.textContent).not.toContain('Password strength');
    expect(document.querySelector('#strengthBar')).toBeNull();

    const nameInput = document.querySelector('[data-cy="name"]') as HTMLInputElement;
    const emailInput = document.querySelector('[data-cy="email"]') as HTMLInputElement;
    const firstPassword = document.querySelector('[data-cy="firstPassword"]') as HTMLInputElement;
    const secondPassword = document.querySelector('[data-cy="secondPassword"]') as HTMLInputElement;
    const toggleFirst = document.querySelector('[data-cy="toggleFirstPasswordVisibility"]') as HTMLButtonElement;
    const toggleSecond = document.querySelector('[data-cy="toggleSecondPasswordVisibility"]') as HTMLButtonElement;

    expect(nameInput.getAttribute('autocomplete')).toBe('name');
    expect(nameInput.getAttribute('aria-invalid')).toBe('false');
    expect(emailInput.getAttribute('autocomplete')).toBe('username');
    expect(emailInput.getAttribute('spellcheck')).toBe('false');
    expect(firstPassword.type).toBe('password');
    expect(firstPassword.getAttribute('autocomplete')).toBe('new-password');
    expect(firstPassword.getAttribute('aria-describedby')).toBe('firstPassword-hint');
    expect(secondPassword.type).toBe('password');
    expect(secondPassword.getAttribute('autocomplete')).toBe('new-password');

    fireEvent.click(toggleFirst);
    expect(firstPassword.type).toBe('text');
    expect(toggleFirst.getAttribute('aria-pressed')).toBe('true');
    expect(secondPassword.type).toBe('password');

    fireEvent.click(toggleSecond);
    expect(secondPassword.type).toBe('text');
    expect(toggleSecond.getAttribute('aria-pressed')).toBe('true');
  });

  it('validates only after interaction and transitions to numeric OTP verification on submit', async () => {
    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: { message: 'OTP sent' },
    });
    renderRegisterPage();

    const form = document.querySelector('#register-form') as HTMLFormElement;
    const nameInput = document.querySelector('[data-cy="name"]') as HTMLInputElement;
    const emailInput = document.querySelector('[data-cy="email"]') as HTMLInputElement;
    const firstPassword = document.querySelector('[data-cy="firstPassword"]') as HTMLInputElement;
    const secondPassword = document.querySelector('[data-cy="secondPassword"]') as HTMLInputElement;

    // Empty submit flags errors with aria-invalid + aria-describedby
    fireEvent.submit(form);
    await waitFor(() => {
      expect(nameInput.getAttribute('aria-invalid')).toBe('true');
      expect(nameInput.getAttribute('aria-describedby')).toBe('name-error');
      expect(firstPassword.getAttribute('aria-describedby')).toBe('firstPassword-hint firstPassword-error');
    });

    fireEvent.change(nameInput, { target: { value: 'Nguyen Van A' } });
    fireEvent.change(emailInput, { target: { value: 'a@loyalty.local' } });
    fireEvent.change(firstPassword, { target: { value: 'StrongPass123' } });
    fireEvent.change(secondPassword, { target: { value: 'StrongPass123' } });
    fireEvent.submit(form);

    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith('/api/v1/auth/register', {
        name: 'Nguyen Van A',
        email: 'a@loyalty.local',
        password: 'StrongPass123',
      });
    });

    const otpInput = await waitFor(() => document.querySelector('[data-cy="otp"]') as HTMLInputElement);
    expect(otpInput.type).toBe('text');
    expect(otpInput.getAttribute('inputmode')).toBe('numeric');
    expect(otpInput.getAttribute('autocomplete')).toBe('one-time-code');
  });
});
