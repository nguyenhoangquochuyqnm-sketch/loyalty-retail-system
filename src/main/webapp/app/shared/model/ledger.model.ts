import dayjs from 'dayjs';

import { LedgerEntryType } from 'app/shared/model/enumerations/ledger-entry-type.model';
import { IInvoice } from 'app/shared/model/invoice.model';
import { IVoucher } from 'app/shared/model/voucher.model';
import { IWallet } from 'app/shared/model/wallet.model';

export interface ILedger {
  id?: number;
  entryType?: keyof typeof LedgerEntryType;
  pointsDelta?: number;
  expiresAt?: dayjs.Dayjs | null;
  createdAt?: dayjs.Dayjs;
  wallet?: IWallet;
  invoice?: IInvoice | null;
  voucher?: IVoucher | null;
  referenceLedger?: ILedger | null;
}

export const defaultValue: Readonly<ILedger> = {};
