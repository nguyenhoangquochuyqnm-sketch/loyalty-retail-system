import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';

export interface IReward {
  id?: number;
  name?: string;
  description?: string | null;
  discountType?: keyof typeof DiscountType;
  discountValue?: number;
  minInvoiceAmount?: number | null;
  pointsRequired?: number;
  stockQuantity?: number;
  validityDays?: number;
  status?: keyof typeof RewardStatus;
  version?: number | null;
}

export const defaultValue: Readonly<IReward> = {};
