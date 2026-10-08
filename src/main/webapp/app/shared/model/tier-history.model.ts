import dayjs from 'dayjs';

import { TierChangeReason } from 'app/shared/model/enumerations/tier-change-reason.model';
import { IMember } from 'app/shared/model/member.model';
import { IMembershipTier } from 'app/shared/model/membership-tier.model';

export interface ITierHistory {
  id?: number;
  reason?: keyof typeof TierChangeReason;
  periodSpending?: number;
  changedAt?: dayjs.Dayjs;
  member?: IMember;
  fromTier?: IMembershipTier | null;
  toTier?: IMembershipTier;
}

export const defaultValue: Readonly<ITierHistory> = {};
