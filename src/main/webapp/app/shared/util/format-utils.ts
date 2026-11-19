import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';

export const BUSINESS_TIME_ZONE = 'Asia/Ho_Chi_Minh';

const vndFormatter = new Intl.NumberFormat('vi-VN', {
  style: 'currency',
  currency: 'VND',
  maximumFractionDigits: 0,
});

const pointsFormatter = new Intl.NumberFormat('en-US', {
  maximumFractionDigits: 0,
});

const dateTimeFormatter = new Intl.DateTimeFormat('en-GB', {
  timeZone: BUSINESS_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hour12: false,
});

const dateOnlyFormatter = new Intl.DateTimeFormat('en-GB', {
  timeZone: BUSINESS_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
});

export const formatVnd = (amount?: number | null): string => {
  if (amount == null || Number.isNaN(Number(amount))) {
    return vndFormatter.format(0);
  }
  return vndFormatter.format(Math.round(Number(amount)));
};

export const formatPoints = (points?: number | null): string => {
  if (points == null || Number.isNaN(Number(points))) {
    return '0';
  }
  return pointsFormatter.format(Math.trunc(Number(points)));
};

export const formatSignedPoints = (delta?: number | null): string => {
  const value = Math.trunc(Number(delta ?? 0));
  if (value > 0) {
    return `+${pointsFormatter.format(value)}`;
  }
  return pointsFormatter.format(value);
};

export const formatDiscountLabel = (discountType: DiscountType, discountValue: number): string => {
  if (discountType === DiscountType.PERCENT) {
    return `${Number(discountValue)}% OFF`;
  }
  return `${formatVnd(discountValue)} OFF`;
};

export const formatBusinessDateTime = (iso?: string | null): string => {
  if (!iso) {
    return '—';
  }
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return dateTimeFormatter.format(date);
};

export const formatBusinessDateFromInstant = (iso?: string | null): string => {
  if (!iso) {
    return '—';
  }
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return dateOnlyFormatter.format(date);
};

interface TemporalPlainDateLike {
  year: number;
  month: number;
  day: number;
}

interface TemporalPlainTimeLike {
  hour: number;
  minute: number;
}

interface TemporalApiLike {
  PlainDate?: {
    from: (value: string) => TemporalPlainDateLike;
    compare: (a: TemporalPlainDateLike, b: TemporalPlainDateLike) => number;
  };
  PlainTime?: {
    from: (value: string) => TemporalPlainTimeLike;
    compare: (a: TemporalPlainTimeLike, b: TemporalPlainTimeLike) => number;
  };
}

const parseIsoPlainDate = (value?: string | null): { year: number; month: number; day: number } | null => {
  if (!value) {
    return null;
  }
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value.trim());
  if (!match) {
    return null;
  }
  const year = Number.parseInt(match[1], 10);
  const month = Number.parseInt(match[2], 10);
  const day = Number.parseInt(match[3], 10);
  if (month < 1 || month > 12 || day < 1 || day > 31) {
    return null;
  }
  return { year, month, day };
};

/**
 * Compares two YYYY-MM-DD calendar dates without timezone drift.
 * Uses native Temporal.PlainDate when supported, falling back to numeric Y/M/D comparison.
 */
export const comparePlainDates = (a: string, b: string): number | null => {
  const temporal = (globalThis as { Temporal?: TemporalApiLike }).Temporal;
  if (temporal?.PlainDate) {
    try {
      return temporal.PlainDate.compare(temporal.PlainDate.from(a), temporal.PlainDate.from(b));
    } catch {
      return null;
    }
  }
  const da = parseIsoPlainDate(a);
  const db = parseIsoPlainDate(b);
  if (!da || !db) {
    return null;
  }
  if (da.year !== db.year) {
    return da.year < db.year ? -1 : 1;
  }
  if (da.month !== db.month) {
    return da.month < db.month ? -1 : 1;
  }
  if (da.day !== db.day) {
    return da.day < db.day ? -1 : 1;
  }
  return 0;
};

export const isValidDateRange = (from?: string, to?: string): boolean => {
  if (!from || !to) {
    return true;
  }
  const cmp = comparePlainDates(from, to);
  return cmp !== null && cmp <= 0;
};

const parseIsoPlainTime = (value?: string | null): { hour: number; minute: number } | null => {
  if (!value) {
    return null;
  }
  const match = /^(\d{2}):(\d{2})(?::\d{2})?$/.exec(value.trim());
  if (!match) {
    return null;
  }
  const hour = Number.parseInt(match[1], 10);
  const minute = Number.parseInt(match[2], 10);
  if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
    return null;
  }
  return { hour, minute };
};

/**
 * Compares two HH:mm wall-clock times without timezone drift.
 * Uses native Temporal.PlainTime when supported, falling back to numeric H/M comparison.
 */
export const comparePlainTimes = (a: string, b: string): number | null => {
  const temporal = (globalThis as { Temporal?: TemporalApiLike }).Temporal;
  if (temporal?.PlainTime) {
    try {
      return temporal.PlainTime.compare(temporal.PlainTime.from(a), temporal.PlainTime.from(b));
    } catch {
      return null;
    }
  }
  const ta = parseIsoPlainTime(a);
  const tb = parseIsoPlainTime(b);
  if (!ta || !tb) {
    return null;
  }
  if (ta.hour !== tb.hour) {
    return ta.hour < tb.hour ? -1 : 1;
  }
  if (ta.minute !== tb.minute) {
    return ta.minute < tb.minute ? -1 : 1;
  }
  return 0;
};

export const isValidTimeWindow = (timeFrom?: string | null, timeTo?: string | null): boolean => {
  const fromTrimmed = timeFrom?.trim() ?? '';
  const toTrimmed = timeTo?.trim() ?? '';
  if (!fromTrimmed && !toTrimmed) {
    return true;
  }
  if (!fromTrimmed || !toTrimmed) {
    return false;
  }
  const cmp = comparePlainTimes(fromTrimmed, toTrimmed);
  return cmp !== null && cmp !== 0;
};

export const formatPlainDate = (plainDate?: string | null): string => {
  if (!plainDate) {
    return '—';
  }
  const parsed = parseIsoPlainDate(plainDate);
  if (!parsed) {
    return plainDate;
  }
  const dd = String(parsed.day).padStart(2, '0');
  const mm = String(parsed.month).padStart(2, '0');
  return `${dd}/${mm}/${parsed.year}`;
};

export const generateIdempotencyKey = (): string => {
  const cryptoObj = globalThis.crypto;
  if (cryptoObj && typeof cryptoObj.randomUUID === 'function') {
    return cryptoObj.randomUUID();
  }
  const bytes = new Uint8Array(16);
  if (cryptoObj && typeof cryptoObj.getRandomValues === 'function') {
    cryptoObj.getRandomValues(bytes);
  } else {
    for (let i = 0; i < bytes.length; i++) {
      bytes[i] = Math.floor(Math.random() * 256);
    }
  }
  // Set RFC 4122 version (4) and variant (10xx) using arithmetic instead of bitwise ops
  bytes[6] = (bytes[6] % 16) + 64;
  bytes[8] = (bytes[8] % 64) + 128;
  const hex = Array.from(bytes, b => b.toString(16).padStart(2, '0'));
  return `${hex.slice(0, 4).join('')}-${hex.slice(4, 6).join('')}-${hex.slice(6, 8).join('')}-${hex.slice(8, 10).join('')}-${hex.slice(10, 16).join('')}`;
};
