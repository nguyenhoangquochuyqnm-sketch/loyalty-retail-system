import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { MemoryRouter } from 'react-router';

import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axios, { AxiosError, AxiosHeaders } from 'axios';

import AuditLogsViewer from './audit-logs-viewer';
import MembershipTiersManagement from './membership-tiers-management';
import SystemConfigManagement from './system-config-management';

const makeAxiosError = (status: number, data: unknown): AxiosError =>
  new AxiosError('Request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    statusText: 'Error',
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data,
  });

describe('Admin Phase 4 Modules (UC 16 & System Admin)', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('MembershipTiersManagement enforces base tier guards, two-step edit confirm, and HAS_MEMBERS deactivate fallback (UC 16)', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue({
      data: {
        data: [
          {
            id: 1,
            name: 'Silver',
            rankOrder: 1,
            threshold: 0,
            pointMultiplier: 1.0,
            evaluationMonths: 12,
            benefits: 'Basic rewards access',
            isActive: true,
            memberCount: 1250,
            version: 2,
          },
          {
            id: 2,
            name: 'Gold',
            rankOrder: 2,
            threshold: 5000000,
            pointMultiplier: 1.5,
            evaluationMonths: 12,
            benefits: 'Priority support',
            isActive: true,
            memberCount: 340,
            version: 4,
          },
        ],
      },
    });

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: {
        id: 3,
        name: 'Platinum',
        rankOrder: 3,
        threshold: 20000000,
        pointMultiplier: 2.0,
        evaluationMonths: 12,
        benefits: 'VIP lounge',
        isActive: true,
        memberCount: 0,
        version: 0,
      },
    });

    const putSpy = vi
      .spyOn(axios, 'put')
      .mockRejectedValueOnce(
        makeAxiosError(409, {
          error: {
            code: 'CONFIRMATION_REQUIRED',
            message: 'Members would be affected and confirmation is required',
            details: [{ affectedCount: 12 }],
          },
        }),
      )
      .mockResolvedValueOnce({
        data: {
          id: 2,
          name: 'Gold',
          rankOrder: 2,
          threshold: 6000000,
          pointMultiplier: 1.5,
          evaluationMonths: 12,
          benefits: 'Priority support',
          isActive: true,
          memberCount: 340,
          version: 5,
        },
      });

    vi.spyOn(axios, 'delete').mockRejectedValue(
      makeAxiosError(409, {
        error: {
          code: 'HAS_MEMBERS',
          message: 'Tier has assigned members or history and cannot be deleted',
        },
      }),
    );

    const patchSpy = vi.spyOn(axios, 'patch').mockResolvedValue({ data: { id: 2, isActive: false } });

    const { container } = render(
      <MemoryRouter>
        <MembershipTiersManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText(/#1 Silver/)).toBeTruthy());

    // Base tier Silver cannot be deactivated or deleted
    expect((container.querySelector('[data-cy="toggleTierStatusBtn-1"]') as HTMLButtonElement).disabled).toBe(true);
    expect((container.querySelector('[data-cy="deleteTierBtn-1"]') as HTMLButtonElement).disabled).toBe(true);

    // Create Platinum tier
    fireEvent.click(container.querySelector('[data-cy="addTierBtn"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="createTierNameInput"]') as HTMLInputElement, { target: { value: 'Platinum' } });
    fireEvent.change(container.querySelector('[data-cy="createTierThresholdInput"]') as HTMLInputElement, {
      target: { value: '20000000' },
    });
    fireEvent.change(container.querySelector('[data-cy="createTierMultiplierInput"]') as HTMLInputElement, { target: { value: '2.0' } });
    fireEvent.change(container.querySelector('[data-cy="createTierBenefitsInput"]') as HTMLTextAreaElement, {
      target: { value: 'VIP lounge' },
    });
    fireEvent.submit(container.querySelector('[data-cy="createTierDialog"] form') as HTMLFormElement);

    await waitFor(() =>
      expect(postSpy).toHaveBeenCalledWith('/api/v1/membership-tiers', {
        name: 'Platinum',
        threshold: 20000000,
        pointMultiplier: 2,
        evaluationMonths: 12,
        benefits: 'VIP lounge',
        rankOrder: null,
      }),
    );

    // Edit Gold -> 409 CONFIRMATION_REQUIRED -> TwoStepConfirmModal -> confirm: true
    fireEvent.click(container.querySelector('[data-cy="editTierBtn-2"]') as HTMLElement);
    fireEvent.change(container.querySelector('[data-cy="editTierThresholdInput"]') as HTMLInputElement, { target: { value: '6000000' } });
    fireEvent.submit(container.querySelector('[data-cy="editTierDialog"] form') as HTMLFormElement);

    await waitFor(() => expect(container.querySelector('[data-cy="confirmTierUpdateDialog"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="confirmTierUpdateDialog"]')?.textContent).toContain('12');

    fireEvent.click(container.querySelector('[data-cy="confirmTierUpdateDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);
    await waitFor(() =>
      expect(putSpy).toHaveBeenLastCalledWith('/api/v1/membership-tiers/2', {
        threshold: 6000000,
        pointMultiplier: 1.5,
        benefits: 'Priority support',
        version: 4,
        confirm: true,
      }),
    );

    // Delete Gold -> 409 HAS_MEMBERS -> Deactivate Tier Instead
    fireEvent.click(container.querySelector('[data-cy="deleteTierBtn-2"]') as HTMLElement);
    fireEvent.click(container.querySelector('[data-cy="deleteTierConfirmDialog"] [data-cy="confirmModalSubmit"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="tierHasMembersDialog"]')).toBeTruthy());

    fireEvent.click(container.querySelector('[data-cy="deactivateTierInsteadBtn"]') as HTMLElement);
    await waitFor(() => expect(patchSpy).toHaveBeenCalledWith('/api/v1/membership-tiers/2/status', { isActive: false }));
  });

  it('SystemConfigManagement validates and updates runtime configuration parameters', async () => {
    vi.spyOn(axios, 'get').mockResolvedValue({
      data: {
        data: [
          { key: 'voucher.lockTtlMinutes', value: '15' },
          { key: 'points.expiryMonths', value: '12' },
          { key: 'invoice.draftTtlMinutes', value: '120' },
          { key: 'report.maxRangeDays', value: '365' },
        ],
      },
    });
    const putSpy = vi.spyOn(axios, 'put').mockResolvedValue({ data: { key: 'voucher.lockTtlMinutes', value: '20' } });

    const { container } = render(
      <MemoryRouter>
        <SystemConfigManagement />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('voucher.lockTtlMinutes')).toBeTruthy());
    expect(container.querySelector('[data-cy="configValue-voucher.lockTtlMinutes"]')?.textContent).toContain('15');

    fireEvent.click(container.querySelector('[data-cy="editConfigBtn-voucher.lockTtlMinutes"]') as HTMLElement);

    // Non-positive value shows validation feedback
    fireEvent.change(container.querySelector('[data-cy="editConfigValueInput"]') as HTMLInputElement, { target: { value: '0' } });
    fireEvent.submit(container.querySelector('[data-cy="editSystemConfigDialog"] form') as HTMLFormElement);
    await waitFor(() => expect(container.querySelector('[data-cy="editConfigValidationError"]')).toBeTruthy());
    expect(putSpy).not.toHaveBeenCalled();

    // Valid value updates via PUT
    fireEvent.change(container.querySelector('[data-cy="editConfigValueInput"]') as HTMLInputElement, { target: { value: '20' } });
    fireEvent.submit(container.querySelector('[data-cy="editSystemConfigDialog"] form') as HTMLFormElement);
    await waitFor(() => expect(putSpy).toHaveBeenCalledWith('/api/v1/system-config/voucher.lockTtlMinutes', { value: '20' }));
  });

  it('AuditLogsViewer filters entries and opens JSON diff/snapshot modal', async () => {
    const getSpy = vi.spyOn(axios, 'get').mockResolvedValue({
      data: {
        data: [
          {
            id: 9001,
            actorId: 3,
            actorName: 'Admin One',
            action: 'TIER_UPDATED',
            entityType: 'MEMBERSHIP_TIER',
            entityId: 2,
            reason: null,
            oldValue: { threshold: 5000000, pointMultiplier: 1.5 },
            newValue: { threshold: 6000000, pointMultiplier: 1.5 },
            createdAt: '2026-10-05T09:00:00Z',
          },
        ],
        pagination: { page: 1, size: 20, totalElements: 1, totalPages: 1 },
      },
    });

    const { container } = render(
      <MemoryRouter>
        <AuditLogsViewer />
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('TIER_UPDATED')).toBeTruthy());

    // Submit action + entityType filter
    fireEvent.change(container.querySelector('[data-cy="auditActionFilter"]') as HTMLInputElement, { target: { value: 'TIER_UPDATED' } });
    fireEvent.change(container.querySelector('[data-cy="auditEntityTypeFilter"]') as HTMLInputElement, {
      target: { value: 'MEMBERSHIP_TIER' },
    });
    fireEvent.click(container.querySelector('[data-cy="auditFilterSubmitBtn"]') as HTMLElement);

    await waitFor(() =>
      expect(getSpy).toHaveBeenCalledWith(
        '/api/v1/audit-logs',
        expect.objectContaining({
          params: expect.objectContaining({ action: 'TIER_UPDATED', entityType: 'MEMBERSHIP_TIER' }),
        }),
      ),
    );

    // Inspect snapshot & field-level diff modal
    fireEvent.click(container.querySelector('[data-cy="inspectAuditLogBtn-9001"]') as HTMLElement);
    await waitFor(() => expect(container.querySelector('[data-cy="auditLogDetailDialog"]')).toBeTruthy());
    expect(container.querySelector('[data-cy="auditLogFieldDiffTable"]')?.textContent).toContain('threshold');
    expect(container.querySelector('[data-cy="auditOldValuePre"]')?.textContent).toContain('5000000');
    expect(container.querySelector('[data-cy="auditNewValuePre"]')?.textContent).toContain('6000000');
  });
});
