import { describe, expect, it } from 'vitest';

import { AxiosError, AxiosHeaders } from 'axios';

import { getRoleHomePath } from 'app/shared/auth/role-home';
import { Authority } from 'app/shared/jhipster/constants';
import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';

import {
  comparePlainDates,
  comparePlainTimes,
  formatBusinessDateTime,
  formatDiscountLabel,
  formatPlainDate,
  formatPoints,
  formatSignedPoints,
  formatVnd,
  generateIdempotencyKey,
  isValidDateRange,
  isValidTimeWindow,
} from './format-utils';

describe('format-utils & backend error parsing', () => {
  it('formats VND currency and point counters', () => {
    expect(formatVnd(50000)).toContain('50.000');
    expect(formatVnd(null)).toContain('0');
    expect(formatPoints(12500)).toBe('12,500');
    expect(formatSignedPoints(250)).toBe('+250');
    expect(formatSignedPoints(-100)).toBe('-100');
  });

  it('formats discount labels for FIXED and PERCENT vouchers', () => {
    expect(formatDiscountLabel(DiscountType.PERCENT, 15)).toBe('15% OFF');
    expect(formatDiscountLabel(DiscountType.FIXED, 50000)).toContain('50.000');
  });

  it('formats UTC timestamps in Asia/Ho_Chi_Minh timezone', () => {
    expect(formatBusinessDateTime('2026-10-05T08:30:00Z')).toContain('05/10/2026');
    expect(formatBusinessDateTime('2026-10-05T08:30:00Z')).toContain('15:30');
    expect(formatBusinessDateTime(null)).toBe('—');
  });

  it('compares and validates location-agnostic calendar dates', () => {
    expect(comparePlainDates('2026-01-01', '2026-01-02')).toBe(-1);
    expect(comparePlainDates('2026-05-10', '2026-05-10')).toBe(0);
    expect(comparePlainDates('2026-10-05', '2026-10-01')).toBe(1);
    expect(isValidDateRange('2026-10-01', '2026-10-31')).toBe(true);
    expect(isValidDateRange('2026-10-31', '2026-10-01')).toBe(false);
    expect(formatPlainDate('2026-10-05')).toBe('05/10/2026');
  });

  it('compares and validates location-agnostic wall-clock time windows', () => {
    expect(comparePlainTimes('14:00', '17:00')).toBe(-1);
    expect(comparePlainTimes('14:00', '14:00')).toBe(0);
    expect(comparePlainTimes('17:00', '14:00')).toBe(1);
    expect(comparePlainTimes('25:00', '14:00')).toBeNull();
    expect(isValidTimeWindow('', '')).toBe(true);
    expect(isValidTimeWindow('14:00', '')).toBe(false);
    expect(isValidTimeWindow('', '17:00')).toBe(false);
    expect(isValidTimeWindow('14:00', '14:00')).toBe(false);
    expect(isValidTimeWindow('08:00', '00:00')).toBe(true);
    expect(isValidTimeWindow('22:00', '02:00')).toBe(true);
    expect(isValidTimeWindow('14:00', '17:00')).toBe(true);
  });

  it('generates valid UUID v4 idempotency keys', () => {
    const k1 = generateIdempotencyKey();
    const k2 = generateIdempotencyKey();
    expect(k1).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i);
    expect(k1).not.toBe(k2);
  });

  it('parses StandardErrorResponse codes, messages, and details', () => {
    const axiosErr = new AxiosError('Conflict', 'ERR_BAD_REQUEST', undefined, undefined, {
      status: 409,
      statusText: 'Conflict',
      headers: new AxiosHeaders(),
      config: { headers: new AxiosHeaders() },
      data: {
        error: {
          code: 'CONFIRMATION_REQUIRED',
          message: 'Members would be affected',
          details: [{ affectedCount: 12 }],
        },
      },
    });

    const parsed = parseBackendError(axiosErr);
    expect(parsed.status).toBe(409);
    expect(parsed.code).toBe('CONFIRMATION_REQUIRED');
    expect(parsed.message).toBe('Members would be affected');
    expect(parsed.details[0]?.affectedCount).toBe(12);
    expect(parsed.isNetworkOrServerError).toBe(false);
  });

  it('resolves role home paths for all 4 roles', () => {
    expect(getRoleHomePath([Authority.CUSTOMER])).toBe('/customer');
    expect(getRoleHomePath([Authority.CASHIER])).toBe('/pos');
    expect(getRoleHomePath([Authority.STORE_MANAGER])).toBe('/manager/cashiers');
    expect(getRoleHomePath([Authority.ADMIN])).toBe('/admin/stores');
    expect(getRoleHomePath([])).toBe('/');
  });
});
