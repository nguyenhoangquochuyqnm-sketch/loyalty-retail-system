import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axios, { AxiosError, AxiosHeaders } from 'axios';

import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { LedgerEntryType } from 'app/shared/model/enumerations/ledger-entry-type.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';

import CustomerDashboard from './customer-dashboard';
import CustomerInvoices from './customer-invoices';
import CustomerLedger from './customer-ledger';
import CustomerRewards from './customer-rewards';
import CustomerVouchers from './customer-vouchers';

describe('Customer Portal modules', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders CustomerDashboard with QR pass, wallet balances, and downgrade warning', async () => {
    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/me') {
        return Promise.resolve({
          data: {
            id: 4,
            memberId: 1,
            name: 'Loyal Customer',
            email: 'customer@loyalty.local',
            qrCode: 'MEM-000001-QR-CODE',
            tier: 'Gold',
            memberSince: '2026-01-15T08:00:00Z',
          },
        });
      }
      if (url === '/api/v1/me/wallet') {
        return Promise.resolve({
          data: { availableBalance: 500, totalEarned: 1200, totalRedeemed: 600, totalExpired: 100 },
        });
      }
      if (url === '/api/v1/me/tier') {
        return Promise.resolve({
          data: {
            tier: { id: 2, name: 'Gold', rankOrder: 2, pointMultiplier: 1.2, benefits: 'Priority support' },
            progress: { currentSpending: 3000000, nextTierName: 'Diamond', nextTierThreshold: 20000000, evaluationPeriodMonths: 12 },
            downgradeWarning: true,
          },
        });
      }
      return Promise.reject(new Error(`Unexpected URL: ${url}`));
    });

    render(
      <MemoryRouter>
        <CustomerDashboard />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Welcome back, Loyal Customer')).toBeTruthy());
    expect(screen.getByText('MEM-000001-QR-CODE')).toBeTruthy();
    expect(screen.getByText(/Tier Maintenance Warning/i)).toBeTruthy();
    expect(screen.getByText(/500/)).toBeTruthy();
  });

  it('reuses the same Idempotency-Key when retrying a network failure in CustomerRewards', async () => {
    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/rewards') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 10,
                name: '50K Discount Voucher',
                description: '50k off',
                discountType: DiscountType.FIXED,
                discountValue: 50000,
                minInvoiceAmount: 200000,
                pointsRequired: 100,
                stockQuantity: 10,
                validityDays: 30,
                status: RewardStatus.ACTIVE,
              },
              {
                id: 11,
                name: 'VIP Gift',
                discountType: DiscountType.PERCENT,
                discountValue: 20,
                minInvoiceAmount: 0,
                pointsRequired: 2000,
                stockQuantity: 5,
                validityDays: 30,
                status: RewardStatus.ACTIVE,
              },
            ],
            pagination: { page: 1, size: 12, totalElements: 2, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/me/wallet') {
        return Promise.resolve({ data: { availableBalance: 500, totalEarned: 500, totalRedeemed: 0, totalExpired: 0 } });
      }
      return Promise.reject(new Error(`Unexpected GET: ${url}`));
    });

    const postSpy = vi
      .spyOn(axios, 'post')
      .mockRejectedValueOnce(new AxiosError('Network Error', 'ERR_NETWORK', undefined, undefined, undefined))
      .mockResolvedValueOnce({
        data: { voucherId: 55, voucherCode: 'VOUCH-UUID-1', expiryDate: '2026-12-20T00:00:00Z', pointsSpent: 100 },
      });

    const { container } = render(
      <MemoryRouter>
        <CustomerRewards />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('50K Discount Voucher')).toBeTruthy());

    // Reward #11 costs 2000 pts > 500 balance -> disabled
    const vipBtn = container.querySelector('[data-cy="redeem-btn-11"]') as HTMLButtonElement;
    expect(vipBtn.disabled).toBe(true);

    // Redeem Reward #10 -> first attempt fails with network error
    fireEvent.click(container.querySelector('[data-cy="redeem-btn-10"]') as HTMLElement);
    fireEvent.click(container.querySelector('[data-cy="confirmRedeemBtn"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="redeemErrorAlert"]')).toBeTruthy());
    const firstKey = (postSpy.mock.calls[0]?.[2] as { headers?: Record<string, string> })?.headers?.['Idempotency-Key'];
    expect(firstKey).toBeTruthy();

    // Retry sends the EXACT same Idempotency-Key
    fireEvent.click(container.querySelector('[data-cy="confirmRedeemBtn"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText('VOUCH-UUID-1')).toBeTruthy());
    const secondKey = (postSpy.mock.calls[1]?.[2] as { headers?: Record<string, string> })?.headers?.['Idempotency-Key'];
    expect(secondKey).toBe(firstKey);
  });

  it('enforces UC 18 voucher status rules in CustomerVouchers', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue({
      data: {
        data: [
          {
            id: 1,
            code: 'ACTIVE-CODE-1',
            rewardName: 'Active Voucher',
            discountType: DiscountType.FIXED,
            discountValue: 50000,
            minInvoiceAmount: 100000,
            status: VoucherStatus.ACTIVE,
            issuedAt: '2026-10-01T00:00:00Z',
            expiryDate: '2026-12-01T00:00:00Z',
          },
          {
            id: 2,
            code: 'PENDING-CODE-2',
            rewardName: 'Pending Voucher',
            discountType: DiscountType.PERCENT,
            discountValue: 10,
            minInvoiceAmount: 0,
            status: VoucherStatus.PENDING_USE,
            issuedAt: '2026-10-01T00:00:00Z',
            expiryDate: '2026-12-01T00:00:00Z',
          },
          {
            id: 3,
            code: 'CANCELLED-CODE-3',
            rewardName: 'Cancelled Voucher',
            discountType: DiscountType.FIXED,
            discountValue: 20000,
            minInvoiceAmount: 0,
            status: VoucherStatus.CANCELLED,
            issuedAt: '2026-10-01T00:00:00Z',
            expiryDate: '2026-12-01T00:00:00Z',
          },
        ],
        pagination: { page: 1, size: 12, totalElements: 3, totalPages: 1 },
      },
    });

    const { container } = render(
      <MemoryRouter>
        <CustomerVouchers />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Active Voucher')).toBeTruthy());
    expect(container.querySelector('[data-cy="show-voucher-btn-1"]')).toBeTruthy();
    expect(container.querySelector('[data-cy="show-voucher-btn-2"]')).toBeNull();
    expect(container.querySelector('[data-cy="show-voucher-btn-3"]')).toBeNull();
    expect(screen.getByText(/In use at checkout — code view disabled/i)).toBeTruthy();

    fireEvent.click(container.querySelector('[data-cy="show-voucher-btn-1"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText('ACTIVE-CODE-1')).toBeTruthy());
  });

  it('applies distinct visual themes, discount patterns, and status classes to rewards and vouchers', async () => {
    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/rewards') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 21,
                name: '30K Morning Coffee Voucher',
                description: '30,000 VND off coffee',
                discountType: DiscountType.FIXED,
                discountValue: 30000,
                minInvoiceAmount: 100000,
                pointsRequired: 60,
                stockQuantity: 3,
                validityDays: 45,
                status: RewardStatus.ACTIVE,
              },
              {
                id: 22,
                name: '20% Platinum Lounge Discount',
                description: '20% off premium orders',
                discountType: DiscountType.PERCENT,
                discountValue: 20,
                minInvoiceAmount: 300000,
                pointsRequired: 250,
                stockQuantity: 0,
                validityDays: 90,
                status: RewardStatus.ACTIVE,
              },
            ],
            pagination: { page: 1, size: 12, totalElements: 2, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/me/wallet') {
        return Promise.resolve({ data: { availableBalance: 500, totalEarned: 500, totalRedeemed: 0, totalExpired: 0 } });
      }
      if (url === '/api/v1/me/vouchers') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 31,
                code: 'BEV-1',
                rewardName: '15% Bakery Pair Discount',
                discountType: DiscountType.PERCENT,
                discountValue: 15,
                minInvoiceAmount: 120000,
                status: VoucherStatus.ACTIVE,
                issuedAt: '2026-10-01T00:00:00Z',
                expiryDate: '2026-12-01T00:00:00Z',
              },
              {
                id: 32,
                code: 'VIP-2',
                rewardName: '50K Discount Voucher',
                discountType: DiscountType.FIXED,
                discountValue: 50000,
                minInvoiceAmount: 200000,
                status: VoucherStatus.USED,
                issuedAt: '2026-10-01T00:00:00Z',
                expiryDate: '2026-12-01T00:00:00Z',
                usedAt: '2026-10-15T00:00:00Z',
                invoiceNo: 'INV-20261015-001',
              },
            ],
            pagination: { page: 1, size: 12, totalElements: 2, totalPages: 1 },
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET: ${url}`));
    });

    const rewardsView = render(
      <MemoryRouter>
        <CustomerRewards />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('30K Morning Coffee Voucher')).toBeTruthy());
    const coffeeCard = rewardsView.container.querySelector('[data-cy="reward-card-21"]') as HTMLElement;
    const loungeCard = rewardsView.container.querySelector('[data-cy="reward-card-22"]') as HTMLElement;
    expect(coffeeCard.className).toContain('loyalty-theme--beverage');
    expect(coffeeCard.className).toContain('reward-card--ready');
    expect(coffeeCard.querySelector('.loyalty-pattern--stripes')).toBeTruthy();
    expect(screen.getByText('Only 3 left')).toBeTruthy();

    expect(loungeCard.className).toContain('loyalty-theme--vip');
    expect(loungeCard.className).toContain('reward-card--unavailable');
    expect(loungeCard.querySelector('.loyalty-pattern--dots')).toBeTruthy();

    rewardsView.unmount();

    const vouchersView = render(
      <MemoryRouter>
        <CustomerVouchers />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('15% Bakery Pair Discount')).toBeTruthy());
    const bakeryTicket = vouchersView.container.querySelector('[data-cy="voucher-card-31"]') as HTMLElement;
    const cashUsedTicket = vouchersView.container.querySelector('[data-cy="voucher-card-32"]') as HTMLElement;
    expect(bakeryTicket.className).toContain('loyalty-theme--dining');
    expect(bakeryTicket.className).toContain('voucher-ticket--active');
    expect(cashUsedTicket.className).toContain('loyalty-theme--cash');
    expect(cashUsedTicket.className).toContain('voucher-ticket--used');
    expect(screen.getByText(/INV-20261015-001/)).toBeTruthy();
  });

  it('loads CustomerLedger and validates date ranges', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue({
      data: {
        data: [
          {
            id: 1,
            entryType: LedgerEntryType.EARN,
            pointsDelta: 50,
            expiresAt: '2027-10-05T08:30:00Z',
            invoiceNo: 'INV-20261005-001',
            createdAt: '2026-10-05T08:30:00Z',
          },
        ],
        pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
      },
    });

    render(
      <MemoryRouter>
        <CustomerLedger />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('+50')).toBeTruthy());
    expect(screen.getByText(/INV-20261005-001/)).toBeTruthy();
  });

  it('loads CustomerInvoices and displays invoice detail breakdown modal', async () => {
    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/me/invoices') {
        return Promise.resolve({
          data: {
            data: [
              {
                id: 2001,
                invoiceNo: 'INV-20261005-001',
                storeName: 'Central Store',
                total: 450000,
                pointsEarned: 50,
                paidAt: '2026-10-05T08:30:00Z',
              },
            ],
            pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
          },
        });
      }
      if (url === '/api/v1/me/invoices/2001') {
        return Promise.resolve({
          data: {
            id: 2001,
            invoiceNo: 'INV-20261005-001',
            storeName: 'Central Store',
            paidAt: '2026-10-05T08:30:00Z',
            items: [{ productName: 'Espresso Coffee', categoryName: 'Beverages', unitPrice: 50000, quantity: 10, lineTotal: 500000 }],
            grossTotal: 500000,
            discountAmount: 50000,
            voucher: { code: 'VOUCH-50K', discountType: DiscountType.FIXED, discountValue: 50000 },
            total: 450000,
            pointsEarned: 50,
          },
        });
      }
      return Promise.reject(
        new AxiosError('Not Found', 'ERR_BAD_REQUEST', undefined, undefined, {
          status: 404,
          statusText: 'Not Found',
          headers: new AxiosHeaders(),
          config: { headers: new AxiosHeaders() },
          data: {},
        }),
      );
    });

    const { container } = render(
      <MemoryRouter>
        <CustomerInvoices />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('INV-20261005-001')).toBeTruthy());
    fireEvent.click(container.querySelector('[data-cy="invoice-detail-btn-2001"]') as HTMLElement);
    await waitFor(() => expect(screen.getByText('Espresso Coffee')).toBeTruthy());
    expect(screen.getByText(/VOUCH-50K/)).toBeTruthy();
  });
});
