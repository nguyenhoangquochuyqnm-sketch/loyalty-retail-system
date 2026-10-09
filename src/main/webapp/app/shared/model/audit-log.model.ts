import dayjs from 'dayjs';

import { IUserAccount } from 'app/shared/model/user-account.model';

export interface IAuditLog {
  id?: number;
  action?: string;
  reason?: string | null;
  entityType?: string;
  entityId?: number;
  oldValue?: string | null;
  newValue?: string | null;
  createdAt?: dayjs.Dayjs;
  actor?: IUserAccount | null;
}

export const defaultValue: Readonly<IAuditLog> = {};
