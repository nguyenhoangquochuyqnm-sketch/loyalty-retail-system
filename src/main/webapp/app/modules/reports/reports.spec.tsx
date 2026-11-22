import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axios, { AxiosError, AxiosHeaders } from 'axios';

import ReportsPage from './reports-page';

const makeAxiosError = (status: number, data: unknown): AxiosError =>
  new AxiosError('Request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    statusText: 'Error',
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data,
  });

describe('ReportsPage (UC 17)', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('displays Contact Admin banner when Store Manager receives 400 NO_STORE_ASSIGNED', async () => {
    vi.spyOn(axios, 'get').mockRejectedValue(
      makeAxiosError(400, {
        error: {
          code: 'NO_STORE_ASSIGNED',
          message: 'No store assigned. Please contact Admin',
        },
      }),
    );

    const { container } = render(
      <MemoryRouter>
        <ReportsPage />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="noStoreAssignedBanner"]')).toBeTruthy());
    expect(screen.getByText(/Contact Admin/i)).toBeTruthy();
  });

  it('renders Store Manager revenue report with scoped store badge, KPIs, and SVG chart', async () => {
    vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/reports/options') {
        return Promise.resolve({
          data: {
            reportTypes: ['REVENUE'],
            storeFilter: [{ id: 1, name: 'Store ABC' }],
          },
        });
      }
      if (url === '/api/v1/reports/REVENUE') {
        return Promise.resolve({
          data: {
            empty: false,
            summary: { totalRevenue: 15000000, totalInvoices: 45, averageOrderValue: 333333 },
            series: [{ period: '2026-10-01', revenue: 15000000, invoiceCount: 45 }],
            byStore: null,
            excludedStores: [],
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const { container } = render(
      <MemoryRouter>
        <ReportsPage />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="revenueReportSection"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="scopedStoreBadge"]')?.textContent).toContain('Store ABC');
    expect(container.querySelector('[data-cy="kpiTotalInvoices"]')?.textContent).toBe('45');
    expect(container.querySelector('[data-cy="revenueChartSvg"]')).toBeTruthy();
    expect(container.querySelector('[data-cy="revenueSeriesTable"]')).toBeTruthy();
  });

  it('renders Admin multi-store Revenue, Points, and Tiers reports including byStore and excludedStores', async () => {
    const getSpy = vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/reports/options') {
        return Promise.resolve({
          data: {
            reportTypes: ['REVENUE', 'POINTS', 'TIERS'],
            storeFilter: [
              { id: 1, name: 'Store ABC' },
              { id: 2, name: 'Store XYZ' },
            ],
          },
        });
      }
      if (url === '/api/v1/reports/REVENUE') {
        return Promise.resolve({
          data: {
            empty: false,
            summary: { totalRevenue: 500000000, totalInvoices: 1500, averageOrderValue: 333333 },
            series: [
              { period: '2026-10-01', revenue: 200000000, invoiceCount: 600 },
              { period: '2026-10-02', revenue: 300000000, invoiceCount: 900 },
            ],
            byStore: [
              { storeId: 1, storeName: 'Store ABC', revenue: 300000000, invoiceCount: 900 },
              { storeId: 2, storeName: 'Store XYZ', revenue: 200000000, invoiceCount: 600 },
            ],
            excludedStores: [99],
          },
        });
      }
      if (url === '/api/v1/reports/POINTS') {
        return Promise.resolve({
          data: {
            empty: false,
            summary: { totalEarned: 250000, totalRedeemed: 80000, redemptionRate: 0.32 },
            series: [{ period: '2026-10-01', earned: 250000, redeemed: 80000 }],
          },
        });
      }
      if (url === '/api/v1/reports/TIERS') {
        return Promise.resolve({
          data: {
            empty: false,
            summary: { totalMembers: 1635, upgradeRate: 0.15 },
            distribution: [
              { tier: 'Silver', count: 1250, percentage: 76.5 },
              { tier: 'Gold', count: 340, percentage: 20.8 },
              { tier: 'Diamond', count: 45, percentage: 2.7 },
            ],
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const { container } = render(
      <MemoryRouter>
        <ReportsPage />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="revenueByStoreTable"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="excludedStoresNotice"]')?.textContent).toContain('99');
    expect(container.querySelector('[data-cy="revenueChartReadout"]')?.textContent).toContain('2026-10-02');
    expect(container.querySelectorAll('.report-store-share__fill').length).toBe(2);

    const bars = container.querySelectorAll('.report-chart-bar');
    expect(bars.length).toBe(2);
    fireEvent.focus(bars[0]);
    expect(container.querySelector('[data-cy="revenueChartReadout"]')?.textContent).toContain('2026-10-01');

    // Filter by Store 1 explicitly
    fireEvent.click(container.querySelector('[data-cy="reportStoreCheckbox-1"]') as HTMLElement);
    fireEvent.click(container.querySelector('[data-cy="runReportBtn"]') as HTMLElement);
    await waitFor(() =>
      expect(getSpy).toHaveBeenCalledWith(
        '/api/v1/reports/REVENUE',
        expect.objectContaining({ params: expect.objectContaining({ storeIds: '1' }) }),
      ),
    );

    // Switch to Points tab
    fireEvent.click(container.querySelector('[data-cy="reportTab-POINTS"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="pointsChartSvg"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="kpiRedemptionRate"]')?.textContent).toBe('32%');

    // Switch to Tiers tab
    fireEvent.click(container.querySelector('[data-cy="reportTab-TIERS"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="tiersChartSvg"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="kpiTotalMembers"]')?.textContent).toBe('1,635');
    expect(container.querySelector('[data-cy="tiersDistributionTable"]')).toBeTruthy();
  });

  it('handles empty state and validates invalid date ranges before querying', async () => {
    const getSpy = vi.spyOn(axios, 'get').mockImplementation((url: string) => {
      if (url === '/api/v1/reports/options') {
        return Promise.resolve({
          data: {
            reportTypes: ['REVENUE'],
            storeFilter: [{ id: 1, name: 'Store ABC' }],
          },
        });
      }
      if (url === '/api/v1/reports/REVENUE') {
        return Promise.resolve({
          data: {
            empty: true,
            summary: { totalRevenue: 0, totalInvoices: 0, averageOrderValue: 0 },
            series: [],
            byStore: null,
            excludedStores: [],
          },
        });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const { container } = render(
      <MemoryRouter>
        <ReportsPage />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="reportEmptyState"]')).toBeTruthy());

    const callsBeforeInvalidSubmit = getSpy.mock.calls.length;
    fireEvent.change(container.querySelector('[data-cy="reportFromInput"]') as HTMLInputElement, { target: { value: '2026-10-31' } });
    fireEvent.change(container.querySelector('[data-cy="reportToInput"]') as HTMLInputElement, { target: { value: '2026-10-01' } });
    fireEvent.click(container.querySelector('[data-cy="runReportBtn"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="reportDateRangeError"]')).toBeTruthy());
    expect(getSpy.mock.calls.length).toBe(callsBeforeInvalidSubmit);
  });
});
