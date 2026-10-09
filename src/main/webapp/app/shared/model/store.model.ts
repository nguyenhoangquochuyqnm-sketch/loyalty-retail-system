import dayjs from 'dayjs';

import { StoreStatus } from 'app/shared/model/enumerations/store-status.model';

export interface IStore {
  id?: number;
  name?: string;
  address?: string | null;
  phone?: string | null;
  status?: keyof typeof StoreStatus;
  createdAt?: dayjs.Dayjs;
}

export const defaultValue: Readonly<IStore> = {};
