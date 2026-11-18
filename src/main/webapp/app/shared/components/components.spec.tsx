import { describe, expect, it, vi } from 'vitest';
import React from 'react';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';

import ApiPagination from './api-pagination';
import CopyButton from './copy-button';
import QrCodeCard from './qr-code-card';
import ResponsiveTable, { ResponsiveColumn } from './responsive-table';
import TwoStepConfirmModal from './two-step-confirm-modal';

describe('Shared UI components', () => {
  it('renders QrCodeCard with SVG matrix and copyable token', () => {
    render(<QrCodeCard value="MEM-000001-QR-CODE" title="Member QR" />);

    expect(screen.getByRole('img', { name: /MEM-000001-QR-CODE/i })).toBeTruthy();
    expect(screen.getByText('MEM-000001-QR-CODE')).toBeTruthy();
    expect(screen.getByRole('button', { name: /Copy/i })).toBeTruthy();
  });

  it('renders CopyButton with separate status live region', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText },
      configurable: true,
    });

    render(
      <div>
        <code id="copy-target">ABC-123</code>
        <CopyButton targetId="copy-target" label="Copy" />
      </div>,
    );

    const button = screen.getByRole('button', { name: /Copy/i });
    fireEvent.click(button);

    expect(button.getAttribute('command')).toBe('--copy');
    expect(button.getAttribute('commandfor')).toBe('copy-target');
    expect(screen.getByRole('status')).toBeTruthy();
    await waitFor(() => expect(writeText).toHaveBeenCalledWith('ABC-123'));
  });

  it('renders ResponsiveTable with semantic headers and empty state', () => {
    interface RowItem {
      id: number;
      code: string;
      name: string;
    }
    const cols: ResponsiveColumn<RowItem>[] = [
      { key: 'code', header: 'Code', render: r => r.code },
      { key: 'name', header: 'Name', render: r => r.name },
    ];

    const { rerender } = render(<ResponsiveTable caption="Items" columns={cols} rows={[]} getRowKey={r => r.id} emptyMessage="Empty" />);
    expect(screen.getByText('Empty')).toBeTruthy();

    rerender(<ResponsiveTable caption="Items" columns={cols} rows={[{ id: 1, code: 'P1', name: 'Coffee' }]} getRowKey={r => r.id} />);
    expect(screen.getByRole('region', { name: 'Items' })).toBeTruthy();
    expect(screen.getByText('P1')).toBeTruthy();
    expect(screen.getByText('Coffee')).toBeTruthy();
  });

  it('renders ApiPagination and dispatches page/size callbacks', () => {
    const onPageChange = vi.fn();
    const onSizeChange = vi.fn();

    render(
      <ApiPagination
        pagination={{ page: 2, size: 20, totalElements: 50, totalPages: 3 }}
        onPageChange={onPageChange}
        onSizeChange={onSizeChange}
      />,
    );

    expect(screen.getByText(/Showing 21–40 of 50 items/)).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: 'Next' }));
    expect(onPageChange).toHaveBeenCalledWith(3);

    fireEvent.change(screen.getByLabelText('Items per page'), { target: { value: '50' } });
    expect(onSizeChange).toHaveBeenCalledWith(50);
  });

  it('renders TwoStepConfirmModal and triggers confirm/cancel actions', () => {
    const onConfirm = vi.fn();
    const onCancel = vi.fn();

    render(
      <TwoStepConfirmModal
        open
        title="Confirm Action"
        message={<p>12 members affected</p>}
        confirmLabel="Proceed"
        onConfirm={onConfirm}
        onCancel={onCancel}
      />,
    );

    expect(screen.getByText('12 members affected')).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: 'Proceed' }));
    expect(onConfirm).toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    expect(onCancel).toHaveBeenCalled();
  });
});
