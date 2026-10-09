import dayjs from 'dayjs';

import { IUserAccount } from 'app/shared/model/user-account.model';

export interface IRefreshToken {
  id?: number;
  tokenHash?: string;
  expiresAt?: dayjs.Dayjs;
  revokedAt?: dayjs.Dayjs | null;
  user?: IUserAccount;
}

export const defaultValue: Readonly<IRefreshToken> = {};
