import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';
import { IProductCategory } from 'app/shared/model/product-category.model';

export interface IProduct {
  id?: number;
  code?: string;
  name?: string;
  price?: number;
  status?: keyof typeof ProductStatus;
  category?: IProductCategory;
}

export const defaultValue: Readonly<IProduct> = {};
