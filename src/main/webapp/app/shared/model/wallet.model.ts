import dayjs from 'dayjs';

import { IMember } from 'app/shared/model/member.model';

export interface IWallet {
  id?: number;
  balanceCache?: number;
  version?: number | null;
  updatedAt?: dayjs.Dayjs;
  member?: IMember;
}

export const defaultValue: Readonly<IWallet> = {};
