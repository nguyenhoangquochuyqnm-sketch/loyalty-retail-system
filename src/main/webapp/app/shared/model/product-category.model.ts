import { CategoryStatus } from 'app/shared/model/enumerations/category-status.model';

export interface IProductCategory {
  id?: number;
  name?: string;
  status?: keyof typeof CategoryStatus;
}

export const defaultValue: Readonly<IProductCategory> = {};
