import dayjs from 'dayjs';

import { IUserAccount } from 'app/shared/model/user-account.model';

export interface ISystemConfig {
  id?: number;
  configKey?: string;
  configValue?: string;
  updatedAt?: dayjs.Dayjs;
  updatedBy?: IUserAccount | null;
}

export const defaultValue: Readonly<ISystemConfig> = {};
