import { ILedger } from 'app/shared/model/ledger.model';

export interface ILedgerAllocation {
  id?: number;
  points?: number;
  spendLedger?: ILedger | null;
  earnLedger?: ILedger | null;
}

export const defaultValue: Readonly<ILedgerAllocation> = {};
