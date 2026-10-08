import dayjs from 'dayjs';

import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { Role } from 'app/shared/model/enumerations/role.model';
import { IStore } from 'app/shared/model/store.model';

export interface IUserAccount {
  id?: number;
  email?: string;
  passwordHash?: string;
  name?: string;
  role?: keyof typeof Role;
  status?: keyof typeof AccountStatus;
  emailVerified?: boolean;
  createdAt?: dayjs.Dayjs;
  store?: IStore | null;
}

export const defaultValue: Readonly<IUserAccount> = {
  emailVerified: false,
};
