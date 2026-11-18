import axios from 'axios';

import {
  CustomerInvoiceDetailResponseDTO,
  CustomerInvoiceSummaryResponseDTO,
  CustomerLedgerEntryResponseDTO,
  CustomerProfileResponseDTO,
  CustomerTierResponseDTO,
  CustomerVoucherResponseDTO,
  PageResponseDTO,
  RedeemRewardResponseDTO,
  RewardResponseDTO,
  WalletBalanceResponseDTO,
} from 'app/shared/model/loyalty-api.model';

export const getCustomerProfile = async (): Promise<CustomerProfileResponseDTO> => {
  const response = await axios.get<CustomerProfileResponseDTO>('/api/v1/me');
  return response.data;
};

export const getCustomerWallet = async (): Promise<WalletBalanceResponseDTO> => {
  const response = await axios.get<WalletBalanceResponseDTO>('/api/v1/me/wallet');
  return response.data;
};

export const getCustomerTier = async (): Promise<CustomerTierResponseDTO> => {
  const response = await axios.get<CustomerTierResponseDTO>('/api/v1/me/tier');
  return response.data;
};

export interface LedgerQueryParams {
  type?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export const getCustomerLedger = async (params: LedgerQueryParams): Promise<PageResponseDTO<CustomerLedgerEntryResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<CustomerLedgerEntryResponseDTO>>('/api/v1/me/ledger', {
    params: {
      ...(params.type ? { type: params.type } : {}),
      ...(params.from ? { from: params.from } : {}),
      ...(params.to ? { to: params.to } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export interface CustomerVouchersQueryParams {
  status?: string;
  page?: number;
  size?: number;
}

export const getCustomerVouchers = async (params: CustomerVouchersQueryParams): Promise<PageResponseDTO<CustomerVoucherResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<CustomerVoucherResponseDTO>>('/api/v1/me/vouchers', {
    params: {
      ...(params.status ? { status: params.status } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export interface CustomerInvoicesQueryParams {
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export const getCustomerInvoices = async (
  params: CustomerInvoicesQueryParams,
): Promise<PageResponseDTO<CustomerInvoiceSummaryResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<CustomerInvoiceSummaryResponseDTO>>('/api/v1/me/invoices', {
    params: {
      ...(params.from ? { from: params.from } : {}),
      ...(params.to ? { to: params.to } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const getCustomerInvoiceDetail = async (id: number): Promise<CustomerInvoiceDetailResponseDTO> => {
  const response = await axios.get<CustomerInvoiceDetailResponseDTO>(`/api/v1/me/invoices/${id}`);
  return response.data;
};

export const getActiveRewards = async (page = 1, size = 12): Promise<PageResponseDTO<RewardResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<RewardResponseDTO>>('/api/v1/rewards', {
    params: { status: 'ACTIVE', page, size },
  });
  return response.data;
};

export const redeemReward = async (rewardId: number, idempotencyKey: string): Promise<RedeemRewardResponseDTO> => {
  const response = await axios.post<RedeemRewardResponseDTO>(
    `/api/v1/rewards/${rewardId}/redeem`,
    {},
    {
      headers: {
        'Idempotency-Key': idempotencyKey,
      },
    },
  );
  return response.data;
};
