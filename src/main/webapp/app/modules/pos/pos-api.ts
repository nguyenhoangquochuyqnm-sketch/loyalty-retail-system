import axios from 'axios';

import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';
import {
  ApplyVoucherResponseDTO,
  DraftInvoiceResponseDTO,
  IdentifyMemberResponseDTO,
  InvoiceCancelResponseDTO,
  InvoiceConfirmResponseDTO,
  InvoiceItemUpdateResponseDTO,
  InvoiceResponseDTO,
  PageResponseDTO,
  ProductResponseDTO,
  RemoveVoucherResponseDTO,
} from 'app/shared/model/loyalty-api.model';

export interface PosProductSearchParams {
  search?: string;
  categoryId?: number;
  page?: number;
  size?: number;
}

export const identifyMember = async (qrCode: string): Promise<IdentifyMemberResponseDTO> => {
  const response = await axios.post<IdentifyMemberResponseDTO>('/api/v1/members/identify', {
    qrCode: qrCode.trim(),
  });
  return response.data;
};

export const createDraftInvoice = async (memberId: number): Promise<DraftInvoiceResponseDTO> => {
  const response = await axios.post<DraftInvoiceResponseDTO>('/api/v1/invoices', {
    memberId,
  });
  return response.data;
};

export const getInvoice = async (id: number): Promise<InvoiceResponseDTO> => {
  const response = await axios.get<InvoiceResponseDTO>(`/api/v1/invoices/${id}`);
  return response.data;
};

export const searchPosProducts = async (params: PosProductSearchParams = {}): Promise<PageResponseDTO<ProductResponseDTO>> => {
  const trimmedSearch = params.search?.trim();
  const response = await axios.get<PageResponseDTO<ProductResponseDTO>>('/api/v1/products', {
    params: {
      ...(trimmedSearch ? { search: trimmedSearch } : {}),
      ...(params.categoryId != null ? { categoryId: params.categoryId } : {}),
      status: ProductStatus.ACTIVE,
      page: params.page ?? 1,
      size: params.size ?? 12,
    },
  });
  return response.data;
};

export const addInvoiceItem = async (invoiceId: number, productId: number, quantity: number): Promise<InvoiceResponseDTO> => {
  const response = await axios.post<InvoiceResponseDTO>(`/api/v1/invoices/${invoiceId}/items`, {
    productId,
    quantity,
  });
  return response.data;
};

export const updateInvoiceItem = async (invoiceId: number, itemId: number, quantity: number): Promise<InvoiceItemUpdateResponseDTO> => {
  const response = await axios.patch<InvoiceItemUpdateResponseDTO>(`/api/v1/invoices/${invoiceId}/items/${itemId}`, {
    quantity,
  });
  return response.data;
};

export const deleteInvoiceItem = async (invoiceId: number, itemId: number): Promise<InvoiceItemUpdateResponseDTO> => {
  const response = await axios.delete<InvoiceItemUpdateResponseDTO>(`/api/v1/invoices/${invoiceId}/items/${itemId}`);
  return response.data;
};

export const applyVoucherToInvoice = async (invoiceId: number, voucherCode: string, replace = false): Promise<ApplyVoucherResponseDTO> => {
  const response = await axios.post<ApplyVoucherResponseDTO>(`/api/v1/invoices/${invoiceId}/voucher`, {
    voucherCode: voucherCode.trim(),
    replace,
  });
  return response.data;
};

export const removeVoucherFromInvoice = async (invoiceId: number): Promise<RemoveVoucherResponseDTO> => {
  const response = await axios.delete<RemoveVoucherResponseDTO>(`/api/v1/invoices/${invoiceId}/voucher`);
  return response.data;
};

export const confirmInvoicePayment = async (invoiceId: number): Promise<InvoiceConfirmResponseDTO> => {
  const response = await axios.post<InvoiceConfirmResponseDTO>(`/api/v1/invoices/${invoiceId}/confirm`, {});
  return response.data;
};

export const cancelDraftInvoice = async (invoiceId: number): Promise<InvoiceCancelResponseDTO> => {
  const response = await axios.post<InvoiceCancelResponseDTO>(`/api/v1/invoices/${invoiceId}/cancel`, {});
  return response.data;
};
