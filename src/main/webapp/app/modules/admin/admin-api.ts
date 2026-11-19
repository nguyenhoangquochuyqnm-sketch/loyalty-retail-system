import axios from 'axios';

import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { CategoryStatus } from 'app/shared/model/enumerations/category-status.model';
import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';
import { RuleStatus } from 'app/shared/model/enumerations/rule-status.model';
import { StoreStatus } from 'app/shared/model/enumerations/store-status.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';
import {
  AccountStatusResponseDTO,
  AssignStoreManagerRequestDTO,
  AssignStoreManagerResponseDTO,
  AuditLogResponseDTO,
  CancelVoucherRequestDTO,
  CancelVoucherResponseDTO,
  CategoryRequestDTO,
  CategoryResponseDTO,
  CategoryStatusResponseDTO,
  CreateEarningRuleRequestDTO,
  CreateMembershipTierRequestDTO,
  CreateRewardRequestDTO,
  CreateStoreManagerRequestDTO,
  CreateStoreRequestDTO,
  DataResponseDTO,
  EarningRuleResponseDTO,
  EarningRuleStatusResponseDTO,
  MembershipTierResponseDTO,
  MembershipTierStatusResponseDTO,
  PageResponseDTO,
  ProductRequestDTO,
  ProductResponseDTO,
  ProductStatusResponseDTO,
  RewardResponseDTO,
  RewardStatusResponseDTO,
  RewardStockResponseDTO,
  StoreListItemResponseDTO,
  StoreManagerResponseDTO,
  StoreResponseDTO,
  StoreStatusResponseDTO,
  SystemConfigItemResponseDTO,
  UpdateAccountStatusRequestDTO,
  UpdateCategoryStatusRequestDTO,
  UpdateEarningRuleRequestDTO,
  UpdateEarningRuleStatusRequestDTO,
  UpdateMembershipTierRequestDTO,
  UpdateMembershipTierStatusRequestDTO,
  UpdateProductStatusRequestDTO,
  UpdateRewardRequestDTO,
  UpdateRewardStatusRequestDTO,
  UpdateRewardStockRequestDTO,
  UpdateStoreRequestDTO,
  UpdateStoreStatusRequestDTO,
  UpdateSystemConfigRequestDTO,
  VoucherResponseDTO,
} from 'app/shared/model/loyalty-api.model';

// ── Stores (UC 14) ───────────────────────────────────────────────

export const getStores = async (
  params: { hasManager?: boolean; status?: StoreStatus | ''; page?: number; size?: number } = {},
): Promise<PageResponseDTO<StoreListItemResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<StoreListItemResponseDTO>>('/api/v1/stores', {
    params: {
      ...(typeof params.hasManager === 'boolean' ? { hasManager: params.hasManager } : {}),
      ...(params.status ? { status: params.status } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const createStore = async (payload: CreateStoreRequestDTO): Promise<StoreResponseDTO> => {
  const response = await axios.post<StoreResponseDTO>('/api/v1/stores', payload);
  return response.data;
};

export const updateStore = async (id: number, payload: UpdateStoreRequestDTO): Promise<StoreResponseDTO> => {
  const response = await axios.put<StoreResponseDTO>(`/api/v1/stores/${id}`, payload);
  return response.data;
};

export const updateStoreStatus = async (id: number, payload: UpdateStoreStatusRequestDTO): Promise<StoreStatusResponseDTO> => {
  const response = await axios.patch<StoreStatusResponseDTO>(`/api/v1/stores/${id}/status`, payload);
  return response.data;
};

// ── Store Managers (UC 13) ───────────────────────────────────────

export const getStoreManagers = async (
  params: { q?: string; unassigned?: boolean; status?: AccountStatus | ''; page?: number; size?: number } = {},
): Promise<PageResponseDTO<StoreManagerResponseDTO>> => {
  const trimmedQ = params.q?.trim();
  const response = await axios.get<PageResponseDTO<StoreManagerResponseDTO>>('/api/v1/store-managers', {
    params: {
      ...(trimmedQ ? { q: trimmedQ } : {}),
      ...(typeof params.unassigned === 'boolean' ? { unassigned: params.unassigned } : {}),
      ...(params.status ? { status: params.status } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const getStoreManager = async (id: number): Promise<StoreManagerResponseDTO> => {
  const response = await axios.get<StoreManagerResponseDTO>(`/api/v1/store-managers/${id}`);
  return response.data;
};

export const createStoreManager = async (payload: CreateStoreManagerRequestDTO): Promise<StoreManagerResponseDTO> => {
  const response = await axios.post<StoreManagerResponseDTO>('/api/v1/store-managers', payload);
  return response.data;
};

export const assignStoreManager = async (id: number, payload: AssignStoreManagerRequestDTO): Promise<AssignStoreManagerResponseDTO> => {
  const response = await axios.patch<AssignStoreManagerResponseDTO>(`/api/v1/store-managers/${id}`, payload);
  return response.data;
};

export const updateStoreManagerStatus = async (id: number, payload: UpdateAccountStatusRequestDTO): Promise<AccountStatusResponseDTO> => {
  const response = await axios.patch<AccountStatusResponseDTO>(`/api/v1/store-managers/${id}/status`, payload);
  return response.data;
};

// ── Categories & Products (UC 11) ────────────────────────────────

export const getCategories = async (status?: CategoryStatus | ''): Promise<DataResponseDTO<CategoryResponseDTO>> => {
  const response = await axios.get<DataResponseDTO<CategoryResponseDTO>>('/api/v1/categories', {
    params: {
      ...(status ? { status } : {}),
    },
  });
  return response.data;
};

export const createCategory = async (payload: CategoryRequestDTO): Promise<CategoryResponseDTO> => {
  const response = await axios.post<CategoryResponseDTO>('/api/v1/categories', payload);
  return response.data;
};

export const updateCategory = async (id: number, payload: CategoryRequestDTO): Promise<CategoryResponseDTO> => {
  const response = await axios.put<CategoryResponseDTO>(`/api/v1/categories/${id}`, payload);
  return response.data;
};

export const updateCategoryStatus = async (id: number, payload: UpdateCategoryStatusRequestDTO): Promise<CategoryStatusResponseDTO> => {
  const response = await axios.patch<CategoryStatusResponseDTO>(`/api/v1/categories/${id}/status`, payload);
  return response.data;
};

export const getProducts = async (
  params: { search?: string; categoryId?: number; status?: ProductStatus | ''; page?: number; size?: number } = {},
): Promise<PageResponseDTO<ProductResponseDTO>> => {
  const trimmedSearch = params.search?.trim();
  const response = await axios.get<PageResponseDTO<ProductResponseDTO>>('/api/v1/products', {
    params: {
      ...(trimmedSearch ? { search: trimmedSearch } : {}),
      ...(params.categoryId != null ? { categoryId: params.categoryId } : {}),
      ...(params.status ? { status: params.status } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const createProduct = async (payload: ProductRequestDTO): Promise<ProductResponseDTO> => {
  const response = await axios.post<ProductResponseDTO>('/api/v1/products', payload);
  return response.data;
};

export const updateProduct = async (id: number, payload: ProductRequestDTO): Promise<ProductResponseDTO> => {
  const response = await axios.put<ProductResponseDTO>(`/api/v1/products/${id}`, payload);
  return response.data;
};

export const updateProductStatus = async (id: number, payload: UpdateProductStatusRequestDTO): Promise<ProductStatusResponseDTO> => {
  const response = await axios.patch<ProductStatusResponseDTO>(`/api/v1/products/${id}/status`, payload);
  return response.data;
};

// ── Earning Rules (UC 12) ────────────────────────────────────────

export const getEarningRules = async (
  params: { status?: RuleStatus | ''; page?: number; size?: number } = {},
): Promise<PageResponseDTO<EarningRuleResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<EarningRuleResponseDTO>>('/api/v1/earning-rules', {
    params: {
      ...(params.status ? { status: params.status } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const createEarningRule = async (payload: CreateEarningRuleRequestDTO): Promise<EarningRuleResponseDTO> => {
  const response = await axios.post<EarningRuleResponseDTO>('/api/v1/earning-rules', payload);
  return response.data;
};

export const updateEarningRule = async (id: number, payload: UpdateEarningRuleRequestDTO): Promise<EarningRuleResponseDTO> => {
  const response = await axios.put<EarningRuleResponseDTO>(`/api/v1/earning-rules/${id}`, payload);
  return response.data;
};

export const updateEarningRuleStatus = async (
  id: number,
  payload: UpdateEarningRuleStatusRequestDTO,
): Promise<EarningRuleStatusResponseDTO> => {
  const response = await axios.patch<EarningRuleStatusResponseDTO>(`/api/v1/earning-rules/${id}/status`, payload);
  return response.data;
};

export const deleteEarningRule = async (id: number): Promise<void> => {
  await axios.delete(`/api/v1/earning-rules/${id}`);
};

// ── Rewards & Vouchers (UC 15) ───────────────────────────────────

export const getRewards = async (
  params: { status?: RewardStatus; page?: number; size?: number } = {},
): Promise<PageResponseDTO<RewardResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<RewardResponseDTO>>('/api/v1/rewards', {
    params: {
      status: params.status ?? RewardStatus.ACTIVE,
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const createReward = async (payload: CreateRewardRequestDTO): Promise<RewardResponseDTO> => {
  const response = await axios.post<RewardResponseDTO>('/api/v1/rewards', payload);
  return response.data;
};

export const updateReward = async (id: number, payload: UpdateRewardRequestDTO): Promise<RewardResponseDTO> => {
  const response = await axios.put<RewardResponseDTO>(`/api/v1/rewards/${id}`, payload);
  return response.data;
};

export const updateRewardStock = async (id: number, payload: UpdateRewardStockRequestDTO): Promise<RewardStockResponseDTO> => {
  const response = await axios.patch<RewardStockResponseDTO>(`/api/v1/rewards/${id}/stock`, payload);
  return response.data;
};

export const updateRewardStatus = async (id: number, payload: UpdateRewardStatusRequestDTO): Promise<RewardStatusResponseDTO> => {
  const response = await axios.patch<RewardStatusResponseDTO>(`/api/v1/rewards/${id}/status`, payload);
  return response.data;
};

export const deleteReward = async (id: number): Promise<void> => {
  await axios.delete(`/api/v1/rewards/${id}`);
};

export const getVouchers = async (
  params: { rewardId?: number; memberId?: number; code?: string; status?: VoucherStatus | ''; page?: number; size?: number } = {},
): Promise<PageResponseDTO<VoucherResponseDTO>> => {
  const trimmedCode = params.code?.trim();
  const response = await axios.get<PageResponseDTO<VoucherResponseDTO>>('/api/v1/vouchers', {
    params: {
      ...(params.rewardId != null ? { rewardId: params.rewardId } : {}),
      ...(params.memberId != null ? { memberId: params.memberId } : {}),
      ...(trimmedCode ? { code: trimmedCode } : {}),
      ...(params.status ? { status: params.status } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const cancelVoucher = async (id: number, payload: CancelVoucherRequestDTO): Promise<CancelVoucherResponseDTO> => {
  const response = await axios.patch<CancelVoucherResponseDTO>(`/api/v1/vouchers/${id}/cancel`, payload);
  return response.data;
};

// ── Membership Tiers (UC 16) ─────────────────────────────────────

export const getMembershipTiers = async (): Promise<DataResponseDTO<MembershipTierResponseDTO>> => {
  const response = await axios.get<DataResponseDTO<MembershipTierResponseDTO>>('/api/v1/membership-tiers');
  return response.data;
};

export const createMembershipTier = async (payload: CreateMembershipTierRequestDTO): Promise<MembershipTierResponseDTO> => {
  const response = await axios.post<MembershipTierResponseDTO>('/api/v1/membership-tiers', payload);
  return response.data;
};

export const updateMembershipTier = async (id: number, payload: UpdateMembershipTierRequestDTO): Promise<MembershipTierResponseDTO> => {
  const response = await axios.put<MembershipTierResponseDTO>(`/api/v1/membership-tiers/${id}`, payload);
  return response.data;
};

export const updateMembershipTierStatus = async (
  id: number,
  payload: UpdateMembershipTierStatusRequestDTO,
): Promise<MembershipTierStatusResponseDTO> => {
  const response = await axios.patch<MembershipTierStatusResponseDTO>(`/api/v1/membership-tiers/${id}/status`, payload);
  return response.data;
};

export const deleteMembershipTier = async (id: number): Promise<void> => {
  await axios.delete(`/api/v1/membership-tiers/${id}`);
};

// ── System Configuration (Section 13.2–13.3) ─────────────────────

export const getSystemConfigs = async (): Promise<DataResponseDTO<SystemConfigItemResponseDTO>> => {
  const response = await axios.get<DataResponseDTO<SystemConfigItemResponseDTO>>('/api/v1/system-config');
  return response.data;
};

export const updateSystemConfig = async (key: string, payload: UpdateSystemConfigRequestDTO): Promise<SystemConfigItemResponseDTO> => {
  const response = await axios.put<SystemConfigItemResponseDTO>(`/api/v1/system-config/${encodeURIComponent(key)}`, payload);
  return response.data;
};

// ── Audit Logs (Section 13.1) ────────────────────────────────────

export interface AuditLogQueryParams {
  actorId?: number;
  action?: string;
  entityType?: string;
  entityId?: number;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export const getAuditLogs = async (params: AuditLogQueryParams = {}): Promise<PageResponseDTO<AuditLogResponseDTO>> => {
  const trimmedAction = params.action?.trim();
  const trimmedEntityType = params.entityType?.trim();
  const response = await axios.get<PageResponseDTO<AuditLogResponseDTO>>('/api/v1/audit-logs', {
    params: {
      ...(params.actorId != null ? { actorId: params.actorId } : {}),
      ...(trimmedAction ? { action: trimmedAction } : {}),
      ...(trimmedEntityType ? { entityType: trimmedEntityType } : {}),
      ...(params.entityId != null ? { entityId: params.entityId } : {}),
      ...(params.from ? { from: params.from } : {}),
      ...(params.to ? { to: params.to } : {}),
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};
