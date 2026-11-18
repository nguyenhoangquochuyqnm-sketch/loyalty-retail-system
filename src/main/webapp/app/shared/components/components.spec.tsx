import { describe, expect, it, vi } from 'vitest';
import React from 'react';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import jsQR from 'jsqr';

import ApiPagination from './api-pagination';
import CopyButton from './copy-button';
import QrCodeCard from './qr-code-card';
import ResponsiveTable, { ResponsiveColumn } from './responsive-table';
import TwoStepConfirmModal from './two-step-confirm-modal';

describe('Shared UI components', () => {
  it('renders QrCodeCard with a real scannable ISO/IEC 18004 SVG QR code and copyable token', () => {
    const { container } = render(<QrCodeCard value="MEM-000001-QR-CODE" title="Member QR" />);

    const svg = screen.getByRole('img', { name: /MEM-000001-QR-CODE/i });
    expect(svg).toBeTruthy();
    expect(screen.getByText('MEM-000001-QR-CODE')).toBeTruthy();
    expect(screen.getByRole('button', { name: /Copy/i })).toBeTruthy();

    // Verify rendered SVG modules decode back to exact member QR token using jsQR
    const viewBoxParts = (svg.getAttribute('viewBox') ?? '').split(' ').map(Number);
    const totalUnits = viewBoxParts[2];
    const quietZone = Math.abs(viewBoxParts[0]);
    const pathD = container.querySelector('svg path')?.getAttribute('d') ?? '';

    const scale = 4;
    const pixelSize = totalUnits * scale;
    const rgba = new Uint8ClampedArray(pixelSize * pixelSize * 4).fill(255);
    for (const match of pathD.matchAll(/M(\d+),(\d+)h1v1h-1z/g)) {
      const col = Number.parseInt(match[1], 10) + quietZone;
      const row = Number.parseInt(match[2], 10) + quietZone;
      for (let dy = 0; dy < scale; dy++) {
        for (let dx = 0; dx < scale; dx++) {
          const offset = ((row * scale + dy) * pixelSize + (col * scale + dx)) * 4;
          rgba[offset] = 15;
          rgba[offset + 1] = 23;
          rgba[offset + 2] = 42;
        }
      }
    }

    const decoded = jsQR(rgba, pixelSize, pixelSize);
    expect(decoded?.data).toBe('MEM-000001-QR-CODE');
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
