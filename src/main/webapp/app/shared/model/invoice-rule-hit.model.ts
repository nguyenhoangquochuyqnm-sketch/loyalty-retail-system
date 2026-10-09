import { IEarningRule } from 'app/shared/model/earning-rule.model';
import { IInvoice } from 'app/shared/model/invoice.model';

export interface IInvoiceRuleHit {
  id?: number;
  matchedAmount?: number;
  rawPoints?: number;
  invoice?: IInvoice;
  rule?: IEarningRule;
}

export const defaultValue: Readonly<IInvoiceRuleHit> = {};
