import { IInvoice } from 'app/shared/model/invoice.model';
import { IProduct } from 'app/shared/model/product.model';

export interface IInvoiceItem {
  id?: number;
  productName?: string;
  categoryName?: string;
  unitPrice?: number;
  quantity?: number;
  lineTotal?: number;
  invoice?: IInvoice;
  product?: IProduct;
}

export const defaultValue: Readonly<IInvoiceItem> = {};
