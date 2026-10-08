import dayjs from 'dayjs';

import { IMembershipTier } from 'app/shared/model/membership-tier.model';
import { IUserAccount } from 'app/shared/model/user-account.model';

export interface IMember {
  id?: number;
  qrCode?: string;
  tierChangedAt?: dayjs.Dayjs | null;
  createdAt?: dayjs.Dayjs;
  user?: IUserAccount;
  tier?: IMembershipTier;
}

export const defaultValue: Readonly<IMember> = {};
