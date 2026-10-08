import dayjs from 'dayjs';

export interface IOtpVerification {
  id?: number;
  email?: string;
  name?: string;
  passwordHash?: string;
  otpHash?: string;
  attempts?: number;
  expiresAt?: dayjs.Dayjs;
  consumedAt?: dayjs.Dayjs | null;
}

export const defaultValue: Readonly<IOtpVerification> = {};
