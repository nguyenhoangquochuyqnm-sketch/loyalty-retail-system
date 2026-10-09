import dayjs from 'dayjs';

import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';
import { IInvoice } from 'app/shared/model/invoice.model';
import { IMember } from 'app/shared/model/member.model';
import { IReward } from 'app/shared/model/reward.model';
import { IUserAccount } from 'app/shared/model/user-account.model';

export interface IVoucher {
  id?: number;
  code?: string;
  discountType?: keyof typeof DiscountType;
  discountValue?: number;
  minInvoiceAmount?: number | null;
  status?: keyof typeof VoucherStatus;
  issuedAt?: dayjs.Dayjs;
  expiryDate?: dayjs.Dayjs;
  idempotencyKey?: string | null;
  lockedAt?: dayjs.Dayjs | null;
  lockExpiresAt?: dayjs.Dayjs | null;
  usedAt?: dayjs.Dayjs | null;
  reward?: IReward;
  member?: IMember;
  invoice?: IInvoice | null;
  cancelledBy?: IUserAccount | null;
}

export const defaultValue: Readonly<IVoucher> = {};
