import dayjs from 'dayjs';

import { RuleStatus } from 'app/shared/model/enumerations/rule-status.model';
import { IProductCategory } from 'app/shared/model/product-category.model';

export interface IEarningRule {
  id?: number;
  name?: string;
  amountPerPoint?: number;
  timeFrom?: string | null;
  timeTo?: string | null;
  validFrom?: dayjs.Dayjs | null;
  validTo?: dayjs.Dayjs | null;
  status?: keyof typeof RuleStatus;
  version?: number | null;
  category?: IProductCategory | null;
}

export const defaultValue: Readonly<IEarningRule> = {};
