import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axios, { AxiosError, AxiosHeaders } from 'axios';

import { InvoiceStatus } from 'app/shared/model/enumerations/invoice-status.model';
import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';

import PosWorkspace from './pos-workspace';

const makeAxiosError = (status: number, data: unknown): AxiosError =>
  new AxiosError('Request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    statusText: 'Error',
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data,
  });

const mockProductsPage = () => ({
  data: {
    data: [
      {
        id: 10,
        code: 'COF-001',
        name: 'Signature Espresso',
        price: 55000,
        categoryId: 1,
        categoryName: 'Beverages',
        status: ProductStatus.ACTIVE,
      },
    ],
    pagination: { page: 1, size: 10, totalElements: 1, totalPages: 1 },
  },
});

const identifiedMember = {
  memberId: 1,
  name: 'Loyal Customer',
  tier: 'Gold',
  availablePoints: 1250,
};

const emptyDraftInvoice = {
  id: 500,
  status: InvoiceStatus.DRAFT,
  memberId: 1,
  storeId: 1,
  items: [],
  grossTotal: 0,
  discountAmount: 0,
  total: 0,
  voucher: null,
};

describe('Cashier POS Workspace', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    sessionStorage.clear();
  });

  it('identifies customer by QR and creates a draft invoice (UC 7 & UC 9)', async () => {
    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/products') {
        return Promise.resolve(mockProductsPage());
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const postSpy = vi.spyOn(axios, 'post').mockImplementation(url => {
      if (url === '/api/v1/members/identify') {
        return Promise.resolve({ data: identifiedMember });
      }
      if (url === '/api/v1/invoices') {
        return Promise.resolve({ data: emptyDraftInvoice });
      }
      return Promise.reject(new Error(`Unexpected POST ${url}`));
    });

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Signature Espresso')).toBeTruthy());

    // Add button disabled before draft invoice is started
    const addBtnBeforeDraft = container.querySelector('[data-cy="posAddProductBtn-10"]') as HTMLButtonElement;
    expect(addBtnBeforeDraft.disabled).toBe(true);

    // Identify via QR code
    const qrInput = container.querySelector('[data-cy="posQrInput"]') as HTMLInputElement;
    fireEvent.change(qrInput, { target: { value: '  MEM-000001-QR-CODE  ' } });
    fireEvent.click(container.querySelector('[data-cy="posIdentifyBtn"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="posIdentifiedMemberCard"]')).toBeTruthy());
    expect(postSpy).toHaveBeenCalledWith('/api/v1/members/identify', { qrCode: 'MEM-000001-QR-CODE' });
    expect(screen.getByText('Loyal Customer')).toBeTruthy();
    expect(screen.getByText(/1,250 pts/)).toBeTruthy();

    // Create draft invoice
    fireEvent.click(container.querySelector('[data-cy="posCreateDraftBtn"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posDraftBadge"]')).toBeTruthy());
    expect(postSpy).toHaveBeenCalledWith('/api/v1/invoices', { memberId: 1 });
    expect(sessionStorage.getItem('pos_active_session')).toContain('"invoiceId":500');
  });

  it('supports manual QR submission in QrScannerModal when camera scanner is unavailable', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue(mockProductsPage());
    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({ data: identifiedMember });

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Signature Espresso')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="posOpenScannerBtn"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="qrScannerStatus"]')).toBeTruthy());

    const manualInput = container.querySelector('[data-cy="qrScannerManualInput"]') as HTMLInputElement;
    fireEvent.change(manualInput, { target: { value: 'MEM-000001-QR-CODE' } });
    fireEvent.click(container.querySelector('[data-cy="qrScannerManualSubmit"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="posIdentifiedMemberCard"]')).toBeTruthy());
    expect(postSpy).toHaveBeenCalledWith('/api/v1/members/identify', { qrCode: 'MEM-000001-QR-CODE' });
  });

  it('requests camera permission via getUserMedia without BarcodeDetector and allows retry', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue(mockProductsPage());
    const stopTrackSpy = vi.fn();
    const getUserMediaMock = vi
      .fn()
      .mockRejectedValueOnce(Object.assign(new Error('Permission denied'), { name: 'NotAllowedError' }))
      .mockResolvedValueOnce({
        getTracks: () => [{ stop: stopTrackSpy }],
      });

    const originalMediaDevices = Object.getOwnPropertyDescriptor(navigator, 'mediaDevices');
    Object.defineProperty(navigator, 'mediaDevices', {
      value: { getUserMedia: getUserMediaMock },
      configurable: true,
    });

    try {
      const { container } = render(
        <MemoryRouter>
          <PosWorkspace />
        </MemoryRouter>,
      );

      await waitFor(() => expect(screen.getByText('Signature Espresso')).toBeTruthy());

      // Opening scanner modal immediately triggers browser camera permission prompt even without BarcodeDetector
      fireEvent.click(container.querySelector('[data-cy="posOpenScannerBtn"]') as HTMLElement);
      await waitFor(() => expect(getUserMediaMock).toHaveBeenCalledTimes(1));
      await waitFor(() => expect(container.querySelector('[data-cy="qrScannerStatus"]')?.textContent).toMatch(/permission was denied/i));

      // Clicking Request Camera retries getUserMedia and activates live camera stream
      const retryBtn = container.querySelector('[data-cy="qrScannerRequestCameraBtn"]') as HTMLElement;
      expect(retryBtn).toBeTruthy();
      fireEvent.click(retryBtn);

      await waitFor(() => expect(getUserMediaMock).toHaveBeenCalledTimes(2));
      await waitFor(() => expect(container.querySelector('[data-cy="qrScannerStatus"]')?.textContent).toMatch(/Camera active/i));

      // Closing modal stops active camera tracks
      fireEvent.click(container.querySelector('[data-cy="qrScannerModal"] [aria-label="Close dialog"]') as HTMLElement);
      await waitFor(() => expect(stopTrackSpy).toHaveBeenCalled());
    } finally {
      if (originalMediaDevices) {
        Object.defineProperty(navigator, 'mediaDevices', originalMediaDevices);
      } else {
        Object.defineProperty(navigator, 'mediaDevices', { value: undefined, configurable: true });
      }
    }
  });

  it('adds items, adjusts quantities, and displays auto-removed voucher notice (UC 9)', async () => {
    sessionStorage.setItem('pos_active_session', JSON.stringify({ invoiceId: 500, member: identifiedMember }));

    const draftWithTwoItems = {
      id: 500,
      invoiceNo: null,
      status: InvoiceStatus.DRAFT,
      memberId: 1,
      items: [
        {
          id: 901,
          productId: 10,
          productName: 'Signature Espresso',
          categoryName: 'Beverages',
          unitPrice: 55000,
          quantity: 2,
          lineTotal: 110000,
        },
      ],
      grossTotal: 110000,
      discountAmount: 20000,
      total: 90000,
      voucher: { id: 77, code: '11111111-1111-1111-1111-111111111111', lockExpiresAt: '2026-11-18T10:00:00Z' },
    };

    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/products') {
        return Promise.resolve(mockProductsPage());
      }
      if (url === '/api/v1/invoices/500') {
        return Promise.resolve({ data: emptyDraftInvoice });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({ data: draftWithTwoItems });
    const patchSpy = vi.spyOn(axios, 'patch').mockResolvedValue({
      data: {
        ...draftWithTwoItems,
        items: [{ ...draftWithTwoItems.items[0], quantity: 1, lineTotal: 55000 }],
        grossTotal: 55000,
        discountAmount: 0,
        total: 55000,
        voucher: null,
        voucherRemoved: true,
        notice: 'Voucher removed: invoice no longer meets the minimum amount.',
      },
    });
    const deleteSpy = vi.spyOn(axios, 'delete').mockResolvedValue({
      data: {
        ...emptyDraftInvoice,
        voucherRemoved: false,
        notice: null,
      },
    });

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="posDraftBadge"]')).toBeTruthy());

    // Add product with qty 2
    const qtyInput = container.querySelector('[data-cy="posProductQtyInput-10"]') as HTMLInputElement;
    fireEvent.change(qtyInput, { target: { value: '2' } });
    fireEvent.click(container.querySelector('[data-cy="posAddProductBtn-10"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="posItemQty-901"]')?.textContent).toBe('2'));
    expect(postSpy).toHaveBeenCalledWith('/api/v1/invoices/500/items', { productId: 10, quantity: 2 });

    // Decrease qty -> triggers voucherRemoved notice
    fireEvent.click(container.querySelector('[data-cy="posDecQty-901"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="voucherAutoRemovedNotice"]')).toBeTruthy());
    expect(patchSpy).toHaveBeenCalledWith('/api/v1/invoices/500/items/901', { quantity: 1 });
    expect(screen.getByText('Voucher removed: invoice no longer meets the minimum amount.')).toBeTruthy();

    // Remove item -> calls DELETE
    fireEvent.click(container.querySelector('[data-cy="posRemoveItem-901"]') as HTMLElement);
    await waitFor(() => expect(deleteSpy).toHaveBeenCalledWith('/api/v1/invoices/500/items/901'));
  });

  it('handles voucher conflict replacement (409) and structured voucher errors (UC 8)', async () => {
    sessionStorage.setItem('pos_active_session', JSON.stringify({ invoiceId: 500, member: identifiedMember }));

    const currentDraft = {
      id: 500,
      invoiceNo: null,
      status: InvoiceStatus.DRAFT,
      memberId: 1,
      items: [
        {
          id: 901,
          productId: 10,
          productName: 'Signature Espresso',
          categoryName: 'Beverages',
          unitPrice: 55000,
          quantity: 1,
          lineTotal: 55000,
        },
      ],
      grossTotal: 55000,
      discountAmount: 0,
      total: 55000,
      voucher: null,
    };

    const refreshedAfterApply = {
      ...currentDraft,
      discountAmount: 20000,
      total: 35000,
      voucher: { id: 88, code: '22222222-2222-2222-2222-222222222222', lockExpiresAt: '2026-11-18T10:15:00Z' },
    };

    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/products') {
        return Promise.resolve(mockProductsPage());
      }
      if (url === '/api/v1/invoices/500') {
        return Promise.resolve({ data: refreshedAfterApply });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const postSpy = vi
      .spyOn(axios, 'post')
      // 1st attempt: 409 VOUCHER_ALREADY_APPLIED
      .mockRejectedValueOnce(
        makeAxiosError(409, {
          error: {
            code: 'VOUCHER_ALREADY_APPLIED',
            message: 'Invoice already has a voucher applied',
            details: [{ currentVoucherCode: '11111111-1111-1111-1111-111111111111' }],
          },
        }),
      )
      // 2nd attempt (replace: true): succeeds
      .mockResolvedValueOnce({
        data: {
          discountAmount: 20000,
          newTotal: 35000,
          lockExpiresAt: '2026-11-18T10:15:00Z',
          replacedVoucherCode: '11111111-1111-1111-1111-111111111111',
        },
      })
      // 3rd attempt: 400 BELOW_MIN_AMOUNT
      .mockRejectedValueOnce(
        makeAxiosError(400, {
          error: {
            code: 'BELOW_MIN_AMOUNT',
            message: 'Invoice total does not meet minimum',
            details: [{ shortfall: 45000 }],
          },
        }),
      )
      // 4th attempt: 400 VOUCHER_UNAVAILABLE (EXPIRED)
      .mockRejectedValueOnce(
        makeAxiosError(400, {
          error: {
            code: 'VOUCHER_UNAVAILABLE',
            message: 'Voucher unavailable',
            details: [{ reason: 'EXPIRED', expiredOn: '2026-10-01' }],
          },
        }),
      );

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="posDraftBadge"]')).toBeTruthy());

    const voucherInput = container.querySelector('[data-cy="posVoucherInput"]') as HTMLInputElement;
    fireEvent.change(voucherInput, { target: { value: '22222222-2222-2222-2222-222222222222' } });
    fireEvent.click(container.querySelector('[data-cy="posApplyVoucherBtn"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="posReplaceVoucherDialog"]')?.hasAttribute('open')).toBe(true));
    expect(screen.getByText(/11111111-1111-1111-1111-111111111111/)).toBeTruthy();

    fireEvent.click(container.querySelector('[data-cy="posReplaceVoucherDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posVoucherNotice"]')).toBeTruthy());
    expect(postSpy).toHaveBeenNthCalledWith(1, '/api/v1/invoices/500/voucher', {
      voucherCode: '22222222-2222-2222-2222-222222222222',
      replace: false,
    });
    expect(postSpy).toHaveBeenNthCalledWith(2, '/api/v1/invoices/500/voucher', {
      voucherCode: '22222222-2222-2222-2222-222222222222',
      replace: true,
    });

    // BELOW_MIN_AMOUNT shortfall display
    fireEvent.change(voucherInput, { target: { value: '33333333-3333-3333-3333-333333333333' } });
    fireEvent.click(container.querySelector('[data-cy="posApplyVoucherBtn"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posVoucherError"]')?.textContent).toMatch(/45\.000/));

    // VOUCHER_UNAVAILABLE EXPIRED detail display
    fireEvent.change(voucherInput, { target: { value: '44444444-4444-4444-4444-444444444444' } });
    fireEvent.click(container.querySelector('[data-cy="posApplyVoucherBtn"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posVoucherError"]')?.textContent).toMatch(/2026-10-01/));
  });

  it('confirms invoice payment and displays receipt with tier upgrade (UC 9)', async () => {
    sessionStorage.setItem('pos_active_session', JSON.stringify({ invoiceId: 500, member: identifiedMember }));

    const payableDraft = {
      id: 500,
      invoiceNo: null,
      status: InvoiceStatus.DRAFT,
      memberId: 1,
      items: [
        {
          id: 901,
          productId: 10,
          productName: 'Signature Espresso',
          categoryName: 'Beverages',
          unitPrice: 250000,
          quantity: 2,
          lineTotal: 500000,
        },
      ],
      grossTotal: 500000,
      discountAmount: 50000,
      total: 450000,
      voucher: null,
    };

    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/products') {
        return Promise.resolve(mockProductsPage());
      }
      if (url === '/api/v1/invoices/500') {
        return Promise.resolve({ data: payableDraft });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: {
        invoiceNo: 'INV-20261118-001',
        grossTotal: 500000,
        discountAmount: 50000,
        totalPaid: 450000,
        pointsEarned: 45,
        newTier: 'Diamond',
      },
    });

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="posConfirmPaymentBtn"]')).toBeTruthy());
    fireEvent.click(container.querySelector('[data-cy="posConfirmPaymentBtn"]') as HTMLElement);

    await waitFor(() => expect(container.querySelector('[data-cy="posReceiptDialog"]')?.hasAttribute('open')).toBe(true));
    expect(postSpy).toHaveBeenCalledWith('/api/v1/invoices/500/confirm', {});
    expect(container.querySelector('[data-cy="receiptInvoiceNo"]')?.textContent).toBe('INV-20261118-001');
    expect(container.querySelector('[data-cy="receiptPointsEarned"]')?.textContent).toContain('+45 pts');
    expect(container.querySelector('[data-cy="receiptNewTier"]')?.textContent).toContain('Tier Upgraded to Diamond!');
    expect(sessionStorage.getItem('pos_active_session')).toBeNull();
  });

  it('cancels a draft invoice after two-step confirmation', async () => {
    sessionStorage.setItem('pos_active_session', JSON.stringify({ invoiceId: 500, member: identifiedMember }));

    vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/products') {
        return Promise.resolve(mockProductsPage());
      }
      if (url === '/api/v1/invoices/500') {
        return Promise.resolve({ data: emptyDraftInvoice });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: { id: 500, status: InvoiceStatus.CANCELLED },
    });

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="posDraftBadge"]')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="posCancelDraftBtn"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posCancelDraftDialog"]')?.hasAttribute('open')).toBe(true));

    fireEvent.click(container.querySelector('[data-cy="posCancelDraftDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posDraftBadge"]')).toBeNull());
    expect(postSpy).toHaveBeenCalledWith('/api/v1/invoices/500/cancel', {});
    expect(sessionStorage.getItem('pos_active_session')).toBeNull();
  });

  it('releases an applied voucher and keeps draft open if confirmation fails with VOUCHER_NO_LONGER_VALID', async () => {
    sessionStorage.setItem('pos_active_session', JSON.stringify({ invoiceId: 500, member: identifiedMember }));

    const draftWithVoucher = {
      id: 500,
      invoiceNo: null,
      status: InvoiceStatus.DRAFT,
      memberId: 1,
      items: [
        {
          id: 901,
          productId: 10,
          productName: 'Signature Espresso',
          categoryName: 'Beverages',
          unitPrice: 100000,
          quantity: 1,
          lineTotal: 100000,
        },
      ],
      grossTotal: 100000,
      discountAmount: 20000,
      total: 80000,
      voucher: { id: 88, code: '55555555-5555-5555-5555-555555555555', lockExpiresAt: '2026-11-18T10:15:00Z' },
    };

    const draftWithoutVoucher = {
      ...draftWithVoucher,
      discountAmount: 0,
      total: 100000,
      voucher: null,
    };

    const deleteSpy = vi.spyOn(axios, 'delete').mockResolvedValue({
      data: { message: 'Voucher released', discountAmount: 0, newTotal: 100000 },
    });

    const getSpy = vi.spyOn(axios, 'get').mockImplementation(url => {
      if (url === '/api/v1/products') {
        return Promise.resolve(mockProductsPage());
      }
      if (url === '/api/v1/invoices/500') {
        // Keep voucher on draft until DELETE /voucher is called
        const wasDeleted = deleteSpy.mock.calls.length > 0;
        return Promise.resolve({ data: wasDeleted ? draftWithoutVoucher : draftWithVoucher });
      }
      return Promise.reject(new Error(`Unexpected GET ${url}`));
    });

    vi.spyOn(axios, 'post').mockRejectedValueOnce(
      makeAxiosError(409, {
        error: {
          code: 'VOUCHER_NO_LONGER_VALID',
          message: 'Voucher lock expired',
        },
      }),
    );

    const { container } = render(
      <MemoryRouter>
        <PosWorkspace />
      </MemoryRouter>,
    );

    await waitFor(() => expect(container.querySelector('[data-cy="posAppliedVoucherCard"]')).toBeTruthy());

    // Confirm fails with VOUCHER_NO_LONGER_VALID -> keeps draft open and shows error
    fireEvent.click(container.querySelector('[data-cy="posConfirmPaymentBtn"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="posCheckoutError"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="posDraftBadge"]')).toBeTruthy();

    // Cashier clicks Remove Voucher to release it cleanly
    fireEvent.click(container.querySelector('[data-cy="posRemoveVoucherBtn"]') as HTMLElement);
    await waitFor(() => expect(deleteSpy).toHaveBeenCalledWith('/api/v1/invoices/500/voucher'));
    await waitFor(() => expect(container.querySelector('[data-cy="posAppliedVoucherCard"]')).toBeNull());
    expect(getSpy).toHaveBeenCalledWith('/api/v1/invoices/500');
  });
});
