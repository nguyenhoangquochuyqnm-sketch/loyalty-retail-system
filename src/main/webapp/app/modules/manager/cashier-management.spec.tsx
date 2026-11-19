import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axios, { AxiosError, AxiosHeaders } from 'axios';

import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';

import CashierManagement from './cashier-management';

const makeAxiosError = (status: number, data: unknown): AxiosError =>
  new AxiosError('Request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    statusText: 'Error',
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data,
  });

const mockCashiersPage = () => ({
  data: {
    data: [
      {
        id: 20,
        name: 'Tran Van B',
        email: 'b@store.com',
        status: AccountStatus.ACTIVE,
        createdAt: '2026-06-15T09:00:00Z',
      },
      {
        id: 21,
        name: 'Le Thi C',
        email: 'c@store.com',
        status: AccountStatus.LOCKED,
        createdAt: '2026-06-16T09:00:00Z',
      },
    ],
    pagination: { page: 1, size: 20, totalElements: 2, totalPages: 1 },
  },
});

describe('Store Manager CashierManagement (UC 10)', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('lists cashiers, creates a cashier, updates name, and toggles status', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue(mockCashiersPage());
    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: { id: 25, name: 'Nguyen Van D', email: 'd@store.com', status: AccountStatus.ACTIVE },
    });
    const patchSpy = vi.spyOn(axios, 'patch').mockImplementation((url: string) => {
      if (url === '/api/v1/cashiers/20') {
        return Promise.resolve({ data: { id: 20, name: 'Tran Van B Updated', email: 'b@store.com', status: AccountStatus.ACTIVE } });
      }
      if (url === '/api/v1/cashiers/20/status') {
        return Promise.resolve({ data: { id: 20, status: AccountStatus.LOCKED } });
      }
      return Promise.reject(new Error(`Unexpected PATCH ${url}`));
    });

    const { container } = render(
      <MemoryRouter>
        <CashierManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Tran Van B')).toBeTruthy());

    // Create cashier
    fireEvent.click(container.querySelector('[data-cy="addCashierBtn"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="createCashierNameInput"]') as HTMLInputElement, {
      target: { value: 'Nguyen Van D' },
    });
    fireEvent.change(container.querySelector('[data-cy="createCashierEmailInput"]') as HTMLInputElement, {
      target: { value: 'd@store.com' },
    });
    fireEvent.change(container.querySelector('[data-cy="createCashierPasswordInput"]') as HTMLInputElement, {
      target: { value: 'password123' },
    });
    const createForm = container.querySelector('[data-cy="createCashierDialog"] form') as HTMLFormElement;
    fireEvent.submit(createForm);

    await waitFor(() =>
      expect(postSpy).toHaveBeenCalledWith('/api/v1/cashiers', {
        name: 'Nguyen Van D',
        email: 'd@store.com',
        password: 'password123',
      }),
    );

    // Edit cashier name
    fireEvent.click(container.querySelector('[data-cy="editCashierBtn-20"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="editCashierNameInput"]') as HTMLInputElement, {
      target: { value: 'Tran Van B Updated' },
    });
    const editForm = container.querySelector('[data-cy="editCashierDialog"] form') as HTMLFormElement;
    fireEvent.submit(editForm);

    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/cashiers/20', { name: 'Tran Van B Updated' }));

    // Toggle lock status
    fireEvent.click(container.querySelector('[data-cy="toggleCashierStatusBtn-20"]') as HTMLElement);
    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/cashiers/20/status', { status: AccountStatus.LOCKED }));
  });

  it('handles 409 HAS_TRANSACTION_HISTORY on delete and offers one-click Lock Instead', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue(mockCashiersPage());
    const deleteSpy = vi.spyOn(axios, 'delete').mockRejectedValue(
      makeAxiosError(409, {
        error: {
          code: 'HAS_TRANSACTION_HISTORY',
          message: 'Cannot delete cashier with transaction history. Lock the account instead',
        },
      }),
    );
    const patchSpy = vi.spyOn(axios, 'patch').mockResolvedValue({
      data: { id: 20, status: AccountStatus.LOCKED },
    });

    const { container } = render(
      <MemoryRouter>
        <CashierManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Tran Van B')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="deleteCashierBtn-20"]') as HTMLElement);
    const confirmDeleteBtn = container.querySelector(
      '[data-cy="deleteCashierConfirmDialog"] [data-cy="confirmModalSubmit"]',
    ) as HTMLElement;
    fireEvent.click(confirmDeleteBtn);

    await waitFor(() => expect(deleteSpy).toHaveBeenCalledWith('/api/v1/cashiers/20'));
    await waitFor(() => expect(screen.getByText(/Cannot Delete Cashier With History/i)).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="lockCashierInsteadBtn"]') as HTMLElement);
    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/cashiers/20/status', { status: AccountStatus.LOCKED }));
  });
});
