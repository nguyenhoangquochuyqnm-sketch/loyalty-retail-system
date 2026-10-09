import dayjs from 'dayjs';

import { InvoiceStatus } from 'app/shared/model/enumerations/invoice-status.model';
import { IMember } from 'app/shared/model/member.model';
import { IStore } from 'app/shared/model/store.model';
import { IUserAccount } from 'app/shared/model/user-account.model';

export interface IInvoice {
  id?: number;
  invoiceNo?: string;
  status?: keyof typeof InvoiceStatus;
  grossTotal?: number;
  discountAmount?: number | null;
  total?: number;
  multiplierSnapshot?: number | null;
  createdAt?: dayjs.Dayjs;
  paidAt?: dayjs.Dayjs | null;
  member?: IMember;
  store?: IStore;
  cashier?: IUserAccount;
}

export const defaultValue: Readonly<IInvoice> = {};
