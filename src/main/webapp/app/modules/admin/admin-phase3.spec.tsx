import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axios, { AxiosError, AxiosHeaders } from 'axios';

import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { CategoryStatus } from 'app/shared/model/enumerations/category-status.model';
import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';
import { RuleStatus } from 'app/shared/model/enumerations/rule-status.model';
import { StoreStatus } from 'app/shared/model/enumerations/store-status.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';

import CatalogManagement from './catalog-management';
import EarningRulesManagement from './earning-rules-management';
import RewardsVouchersManagement from './rewards-vouchers-management';
import StoreManagersManagement from './store-managers-management';
import StoresManagement from './stores-management';

const makeAxiosError = (status: number, data: unknown): AxiosError =>
  new AxiosError('Request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    statusText: 'Error',
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data,
  });

describe('Admin Phase 3 Management Modules (UC 11–UC 15)', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('StoresManagement handles creation with unassigned manager and two-step deactivation (UC 14)', async () => {
    vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/stores') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 1,
                name: 'Store ABC',
                address: '123 Le Loi',
                phone: '028-1234',
                status: StoreStatus.ACTIVE,
                manager: { id: 15, name: 'Pham Van D', email: 'd@company.com' },
                cashierCount: 5,
                createdAt: '2026-01-15T08:00:00Z',
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/store-managers') {
        return Promise.resolve({
          data: {
            data: [{ id: 16, name: 'Free Manager', email: 'free@company.com', status: AccountStatus.ACTIVE, createdAt: '', store: null }],
            pagination: { page: 1, size: 100, totalElements: 1, totalPages: 1 },
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: { id: 5, name: 'Store XYZ', address: '456 Nguyen Hue', phone: '028-9999', status: StoreStatus.ACTIVE, createdAt: '' },
    });

    const patchSpy = vi
      .spyOn(axios, 'patch')
      .mockRejectedValueOnce(
        makeAxiosError(409, {
          error: {
            code: 'CONFIRMATION_REQUIRED',
            message: 'Confirmation required',
            details: [{ activeManagers: 1, activeCashiers: 5 }],
          },
        }),
      )
      .mockResolvedValueOnce({ data: { id: 1, status: StoreStatus.INACTIVE } });

    const { container } = render(
      <MemoryRouter>
        <StoresManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Store ABC')).toBeTruthy());

    // Add store with optional manager
    fireEvent.click(container.querySelector('[data-cy="addStoreBtn"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText(/Free Manager/)).toBeTruthy());

    fireEvent.change(container.querySelector('[data-cy="storeNameInput"]') as HTMLInputElement, { target: { value: 'Store XYZ' } });
    fireEvent.change(container.querySelector('[data-cy="storeAddressInput"]') as HTMLInputElement, { target: { value: '456 Nguyen Hue' } });
    fireEvent.change(container.querySelector('[data-cy="storePhoneInput"]') as HTMLInputElement, { target: { value: '028-9999' } });
    fireEvent.change(container.querySelector('[data-cy="storeManagerSelect"]') as HTMLSelectElement, { target: { value: '16' } });
    fireEvent.submit(container.querySelector('[data-cy="storeFormDialog"] form') as HTMLFormElement);

    await waitFor(() =>
      expect(postSpy).toHaveBeenCalledWith('/api/v1/stores', {
        name: 'Store XYZ',
        address: '456 Nguyen Hue',
        phone: '028-9999',
        managerId: 16,
      }),
    );

    // Deactivate triggers 409 CONFIRMATION_REQUIRED -> TwoStepConfirmModal -> confirm: true
    fireEvent.click(container.querySelector('[data-cy="toggleStoreStatusBtn-1"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText(/Confirm Store Deactivation/i)).toBeTruthy());
    expect(screen.getByText(/active store manager\(s\)/i)).toBeTruthy();

    fireEvent.click(container.querySelector('[data-cy="confirmDeactivateStoreDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);
    await waitFor(() =>
      expect(patchSpy).toHaveBeenLastCalledWith('/api/v1/stores/1/status', { status: StoreStatus.INACTIVE, confirm: true }),
    );
  });

  it('StoreManagersManagement assigns stores and toggles lock status (UC 13)', async () => {
    vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/store-managers') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 15,
                name: 'Pham Van D',
                email: 'd@company.com',
                status: AccountStatus.ACTIVE,
                createdAt: '2026-01-15T08:00:00Z',
                store: { id: 1, name: 'Store ABC' },
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/stores') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 2,
                name: 'Store Unassigned',
                address: '789 Pasteur',
                phone: '028-2222',
                status: StoreStatus.ACTIVE,
                manager: null,
                cashierCount: 0,
                createdAt: '2026-02-01T08:00:00Z',
              },
            ],
            pagination: { page: 1, size: 100, totalElements: 1, totalPages: 1 },
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const patchSpy = vi.spyOn(axios, 'patch').mockResolvedValue({
      data: { id: 15, storeId: null, message: 'Manager unassigned from store' },
    });

    const { container } = render(
      <MemoryRouter>
        <StoreManagersManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Pham Van D')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="unassignManagerBtn-15"]') as HTMLElement);
    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/store-managers/15', { storeId: null }));

    fireEvent.click(container.querySelector('[data-cy="toggleManagerStatusBtn-15"]') as HTMLElement);
    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/store-managers/15/status', { status: AccountStatus.LOCKED }));
  });

  it('CatalogManagement manages products and confirms category deactivation with activeRules (UC 11)', async () => {
    vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/categories') {
        return Promise.resolve({
          data: {
            data: [{ id: 1, name: 'Beverages', status: CategoryStatus.ACTIVE }],
          },
        });
      }
      if (url === '/api/v1/products') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 101,
                code: 'PRD-001',
                name: 'Premium Coffee',
                price: 50000,
                categoryId: 1,
                categoryName: 'Beverages',
                status: ProductStatus.ACTIVE,
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const patchSpy = vi
      .spyOn(axios, 'patch')
      .mockRejectedValueOnce(
        makeAxiosError(409, {
          error: {
            code: 'CONFIRMATION_REQUIRED',
            message: 'Category used by active earning rules',
            details: [{ activeRules: ['Happy Hour Beverages'] }],
          },
        }),
      )
      .mockResolvedValueOnce({ data: { id: 1, status: CategoryStatus.INACTIVE } });

    const { container } = render(
      <MemoryRouter>
        <CatalogManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Premium Coffee')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="catalogCategoriesTab"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="toggleCategoryStatusBtn-1"]')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="toggleCategoryStatusBtn-1"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText('Happy Hour Beverages')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="confirmDeactivateCategoryDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);
    await waitFor(() =>
      expect(patchSpy).toHaveBeenLastCalledWith('/api/v1/categories/1/status', { status: CategoryStatus.INACTIVE, confirm: true }),
    );
  });

  it('EarningRulesManagement handles overlapping rule conflict and HAS_HISTORY fallback (UC 12)', async () => {
    vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/earning-rules') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 2,
                name: 'Happy Hour Beverages',
                amountPerPoint: 5000,
                categoryId: 1,
                categoryName: 'Beverages',
                timeFrom: '14:00',
                timeTo: '17:00',
                validFrom: '2026-10-01',
                validTo: '2026-10-31',
                status: RuleStatus.ACTIVE,
                version: 3,
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/categories') {
        return Promise.resolve({ data: { data: [{ id: 1, name: 'Beverages', status: CategoryStatus.ACTIVE }] } });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    vi.spyOn(axios, 'post').mockRejectedValue(
      makeAxiosError(409, {
        error: { code: 'OVERLAPPING_RULE', message: 'An active rule with identical conditions overlaps in date and time' },
      }),
    );

    vi.spyOn(axios, 'delete').mockRejectedValue(
      makeAxiosError(409, {
        error: { code: 'HAS_HISTORY', message: 'Earning rule has invoice history and cannot be deleted. Deactivate instead' },
      }),
    );

    const patchSpy = vi.spyOn(axios, 'patch').mockResolvedValue({ data: { id: 2, status: RuleStatus.INACTIVE } });

    const { container } = render(
      <MemoryRouter>
        <EarningRulesManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Happy Hour Beverages')).toBeTruthy());

    // Attempt creating an overlapping rule (including midnight-ending 08:00 - 00:00 window)
    fireEvent.click(container.querySelector('[data-cy="addRuleBtn"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="ruleNameInput"]') as HTMLInputElement, { target: { value: 'Overlap Rule' } });
    fireEvent.change(container.querySelector('[data-cy="ruleAmountInput"]') as HTMLInputElement, { target: { value: '5000' } });
    fireEvent.change(container.querySelector('[data-cy="ruleValidFromInput"]') as HTMLInputElement, { target: { value: '2026-10-05' } });
    fireEvent.change(container.querySelector('[data-cy="ruleValidToInput"]') as HTMLInputElement, { target: { value: '2026-10-20' } });
    fireEvent.change(container.querySelector('[data-cy="ruleTimeFromInput"]') as HTMLInputElement, { target: { value: '08:00' } });
    fireEvent.change(container.querySelector('[data-cy="ruleTimeToInput"]') as HTMLInputElement, { target: { value: '00:00' } });
    fireEvent.submit(container.querySelector('[data-cy="ruleFormDialog"] form') as HTMLFormElement);

    await waitFor(() => expect(container.querySelector('[data-cy="ruleFormErrorAlert"]')).toBeTruthy());
    expect(screen.getByText(/overlaps in date and time/i)).toBeTruthy();

    // Close form and test delete -> HAS_HISTORY -> deactivate instead
    fireEvent.click(container.querySelector('[data-cy="ruleFormDialog"] button[aria-label="Close dialog"]') as HTMLElement);
    fireEvent.click(container.querySelector('[data-cy="deleteRuleBtn-2"]') as HTMLElement);
    fireEvent.click(container.querySelector('[data-cy="deleteRuleConfirmDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);

    await waitFor(() => expect(screen.getByText(/Cannot Delete Rule With History/i)).toBeTruthy());
    fireEvent.click(container.querySelector('[data-cy="deactivateRuleInsteadBtn"]') as HTMLElement);
    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/earning-rules/2/status', { status: RuleStatus.INACTIVE }));
  });

  it('RewardsVouchersManagement adjusts stock and cancels active vouchers (UC 15)', async () => {
    vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/rewards') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 11,
                name: '50K Discount Voucher',
                description: '50k off',
                discountType: DiscountType.FIXED,
                discountValue: 50000,
                minInvoiceAmount: 200000,
                pointsRequired: 100,
                stockQuantity: 50,
                validityDays: 90,
                status: RewardStatus.ACTIVE,
                version: 2,
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/vouchers') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 55,
                code: 'VOUCH-ABC-55',
                rewardName: '50K Discount Voucher',
                memberName: 'Nguyen Van A',
                status: VoucherStatus.ACTIVE,
                issuedAt: '2026-09-20T10:00:00Z',
                expiryDate: '2099-12-20T23:59:59Z',
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const patchSpy = vi.spyOn(axios, 'patch').mockImplementation((url: string) => {
      if (url === '/api/v1/rewards/11/stock') {
        return Promise.resolve({ data: { id: 11, stockQuantity: 75, previousQuantity: 50, version: 3 } });
      }
      if (url === '/api/v1/vouchers/55/cancel') {
        return Promise.resolve({ data: { id: 55, status: VoucherStatus.CANCELLED } });
      }
      return Promise.reject(new Error(`Unexpected PATCH ${url}`));
    });

    const { container } = render(
      <MemoryRouter>
        <RewardsVouchersManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getAllByText('50K Discount Voucher').length).toBeGreaterThan(0));

    // Adjust stock
    fireEvent.click(container.querySelector('[data-cy="adjustStockBtn-11"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="stockDeltaInput"]') as HTMLInputElement, { target: { value: '25' } });
    fireEvent.change(container.querySelector('[data-cy="stockReasonInput"]') as HTMLInputElement, { target: { value: 'Restock' } });
    fireEvent.submit(container.querySelector('[data-cy="adjustStockDialog"] form') as HTMLFormElement);

    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/rewards/11/stock', { delta: 25, reason: 'Restock', version: 2 }));

    // Switch to Issued Vouchers tab and cancel active voucher
    fireEvent.click(container.querySelector('[data-cy="issuedVouchersTab"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText('VOUCH-ABC-55')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="cancelVoucherBtn-55"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="cancelVoucherReasonInput"]') as HTMLInputElement, {
      target: { value: 'Issued by mistake' },
    });
    fireEvent.submit(container.querySelector('[data-cy="cancelVoucherDialog"] form') as HTMLFormElement);

    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/vouchers/55/cancel', { reason: 'Issued by mistake' }));
  });
});
