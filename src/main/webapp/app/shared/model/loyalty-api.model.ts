import { AccountStatus } from 'app/shared/model/enumerations/account-status.model';
import { CategoryStatus } from 'app/shared/model/enumerations/category-status.model';
import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { InvoiceStatus } from 'app/shared/model/enumerations/invoice-status.model';
import { LedgerEntryType } from 'app/shared/model/enumerations/ledger-entry-type.model';
import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';
import { Role } from 'app/shared/model/enumerations/role.model';
import { RuleStatus } from 'app/shared/model/enumerations/rule-status.model';
import { StoreStatus } from 'app/shared/model/enumerations/store-status.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';

export interface PaginationDTO {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PageResponseDTO<T> {
  data: T[];
  pagination: PaginationDTO;
}

export interface DataResponseDTO<T> {
  data: T[];
}

export interface ErrorDetailItem {
  field?: string;
  issue?: string;
  [key: string]: unknown;
}

export interface StandardErrorResponse {
  error?: {
    code?: string;
    message?: string;
    details?: ErrorDetailItem[] | null;
  };
}

// ── Customer Dashboard & Rewards ─────────────────────────────────

export interface CustomerProfileResponseDTO {
  id: number;
  memberId: number;
  name: string;
  email: string;
  qrCode: string;
  tier: string;
  memberSince: string;
}

export interface WalletBalanceResponseDTO {
  availableBalance: number;
  totalEarned: number;
  totalRedeemed: number;
  totalExpired: number;
}

export interface CustomerTierInfoDTO {
  id: number;
  name: string;
  rankOrder: number;
  pointMultiplier: number;
  benefits: string | null;
}

export interface CustomerTierProgressDTO {
  currentSpending: number;
  nextTierName: string | null;
  nextTierThreshold: number | null;
  evaluationPeriodMonths: number;
}

export interface CustomerTierResponseDTO {
  tier: CustomerTierInfoDTO;
  progress: CustomerTierProgressDTO;
  downgradeWarning: boolean;
}

export interface CustomerLedgerEntryResponseDTO {
  id: number;
  entryType: LedgerEntryType;
  pointsDelta: number;
  expiresAt?: string | null;
  invoiceNo?: string | null;
  voucherCode?: string | null;
  createdAt: string;
}

export interface CustomerVoucherResponseDTO {
  id: number;
  code: string;
  rewardName: string;
  discountType: DiscountType;
  discountValue: number;
  minInvoiceAmount: number;
  status: VoucherStatus;
  issuedAt: string;
  expiryDate: string;
  usedAt?: string | null;
  invoiceNo?: string | null;
}

export interface CustomerInvoiceSummaryResponseDTO {
  id: number;
  invoiceNo: string;
  storeName: string;
  total: number;
  pointsEarned: number;
  paidAt: string;
}

export interface CustomerInvoiceItemDTO {
  productName: string;
  categoryName: string | null;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface CustomerInvoiceVoucherDTO {
  code: string;
  discountType: DiscountType;
  discountValue: number;
}

export interface CustomerInvoiceDetailResponseDTO {
  id: number;
  invoiceNo: string;
  storeName: string;
  paidAt: string;
  items: CustomerInvoiceItemDTO[];
  grossTotal: number;
  discountAmount: number;
  voucher: CustomerInvoiceVoucherDTO | null;
  total: number;
  pointsEarned: number;
}

export interface RewardResponseDTO {
  id: number;
  name: string;
  description?: string | null;
  discountType: DiscountType;
  discountValue: number;
  minInvoiceAmount: number;
  pointsRequired: number;
  stockQuantity: number;
  validityDays: number;
  status: RewardStatus;
  version?: number | null;
}

export interface RedeemRewardResponseDTO {
  voucherId: number;
  voucherCode: string;
  expiryDate: string;
  pointsSpent: number;
}

// ── Cashier POS Operations ───────────────────────────────────────

export interface IdentifyMemberResponseDTO {
  memberId: number;
  name: string;
  tier: string;
  availablePoints: number;
}

export interface InvoiceItemResponseDTO {
  id: number;
  productId: number | null;
  productName: string;
  categoryName: string | null;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface InvoiceVoucherResponseDTO {
  id: number;
  code: string | null;
  lockExpiresAt: string | null;
}

export interface InvoiceResponseDTO {
  id: number;
  invoiceNo: string | null;
  status: InvoiceStatus;
  memberId: number | null;
  items: InvoiceItemResponseDTO[];
  grossTotal: number;
  discountAmount: number;
  total: number;
  voucher: InvoiceVoucherResponseDTO | null;
}

export interface DraftInvoiceResponseDTO {
  id: number;
  status: InvoiceStatus;
  memberId: number;
  storeId: number;
  items: InvoiceItemResponseDTO[];
  grossTotal: number;
  discountAmount: number;
  total: number;
  voucher: InvoiceVoucherResponseDTO | null;
}

export interface InvoiceItemUpdateResponseDTO extends InvoiceResponseDTO {
  voucherRemoved: boolean;
  notice: string | null;
}

export interface ApplyVoucherResponseDTO {
  discountAmount: number;
  newTotal: number;
  lockExpiresAt: string;
  replacedVoucherCode: string | null;
}

export interface RemoveVoucherResponseDTO {
  message: string;
  discountAmount: number;
  newTotal: number;
}

export interface InvoiceConfirmResponseDTO {
  invoiceNo: string;
  grossTotal: number;
  discountAmount: number;
  totalPaid: number;
  pointsEarned: number;
  newTier: string | null;
}

export interface InvoiceCancelResponseDTO {
  id: number;
  status: InvoiceStatus;
}

export interface ProductResponseDTO {
  id: number;
  code: string;
  name: string;
  price: number;
  categoryId: number | null;
  categoryName: string | null;
  status: ProductStatus;
}

// ── Store & Staff Management ─────────────────────────────────────

export interface CashierResponseDTO {
  id: number;
  name: string;
  email: string;
  status: AccountStatus;
  createdAt?: string | null;
}

export interface StoreManagerSummaryDTO {
  id: number;
  name: string;
  email: string;
}

export interface StoreListItemResponseDTO {
  id: number;
  name: string;
  address: string | null;
  phone: string | null;
  status: StoreStatus;
  manager: StoreManagerSummaryDTO | null;
  cashierCount: number;
  createdAt: string;
}

export interface StoreResponseDTO {
  id: number;
  name: string;
  address: string | null;
  phone: string | null;
  status: StoreStatus;
  createdAt: string;
}

export interface StoreSummaryDTO {
  id: number;
  name: string;
}

export interface StoreManagerResponseDTO {
  id: number;
  name: string;
  email: string;
  status: AccountStatus;
  createdAt: string;
  store: StoreSummaryDTO | null;
}

// ── Admin Catalog, Rules, Vouchers & Tiers ───────────────────────

export interface CategoryResponseDTO {
  id: number;
  name: string;
  status: CategoryStatus;
}

export interface EarningRuleResponseDTO {
  id: number;
  name: string;
  amountPerPoint: number;
  categoryId: number | null;
  categoryName: string | null;
  timeFrom: string | null;
  timeTo: string | null;
  validFrom: string;
  validTo: string;
  status: RuleStatus;
  version: number;
}

export interface VoucherResponseDTO {
  id: number;
  code: string | null;
  rewardName: string | null;
  memberName: string | null;
  status: VoucherStatus;
  issuedAt: string;
  expiryDate: string;
}

export interface MembershipTierResponseDTO {
  id: number;
  name: string;
  rankOrder: number;
  threshold: number;
  pointMultiplier: number;
  evaluationMonths: number;
  benefits: string | null;
  isActive: boolean;
  memberCount: number;
  version: number;
}

// ── Reports & System Administration ──────────────────────────────

export type ReportType = 'REVENUE' | 'POINTS' | 'TIERS';
export type ReportGroupBy = 'DAY' | 'MONTH' | 'QUARTER';

export interface ReportOptionsResponseDTO {
  reportTypes: ReportType[];
  storeFilter: StoreSummaryDTO[];
}

export interface RevenueReportResponseDTO {
  empty: boolean;
  summary: {
    totalRevenue: number;
    totalInvoices: number;
    averageOrderValue: number;
  };
  series: { period: string; revenue: number; invoiceCount: number }[];
  byStore?: { storeId: number; storeName: string; revenue: number; invoiceCount: number }[] | null;
  excludedStores: number[];
}

export interface PointsReportResponseDTO {
  empty: boolean;
  summary: {
    totalEarned: number;
    totalRedeemed: number;
    redemptionRate: number;
  };
  series: { period: string; earned: number; redeemed: number }[];
}

export interface TiersReportResponseDTO {
  empty: boolean;
  summary: {
    totalMembers: number;
    upgradeRate: number;
  };
  distribution: { tier: string; count: number; percentage: number }[];
}

export interface SystemConfigItemResponseDTO {
  key: string;
  value: string;
}

export interface AuditLogResponseDTO {
  id: number;
  actorId: number | null;
  actorName: string | null;
  action: string;
  entityType: string;
  entityId: number;
  reason: string | null;
  oldValue: unknown;
  newValue: unknown;
  createdAt: string;
}

// ── Phase 3 Store Manager & Admin Requests / Status Responses ───

export interface AccountStatusResponseDTO {
  id: number;
  status: AccountStatus;
}

export interface StoreStatusResponseDTO {
  id: number;
  status: StoreStatus;
}

export interface AssignStoreManagerResponseDTO {
  id: number;
  storeId: number | null;
  message: string;
}

export interface CategoryStatusResponseDTO {
  id: number;
  status: CategoryStatus;
}

export interface ProductStatusResponseDTO {
  id: number;
  status: ProductStatus;
}

export interface EarningRuleStatusResponseDTO {
  id: number;
  status: RuleStatus;
}

export interface RewardStockResponseDTO {
  id: number;
  stockQuantity: number;
  previousQuantity: number;
  version: number;
}

export interface RewardStatusResponseDTO {
  id: number;
  status: RewardStatus;
}

export interface CancelVoucherResponseDTO {
  id: number;
  status: VoucherStatus;
}

export interface CreateCashierRequestDTO {
  name: string;
  email: string;
  password: string;
}

export interface UpdateCashierRequestDTO {
  name: string;
}

export interface UpdateAccountStatusRequestDTO {
  status: AccountStatus;
}

export interface CreateStoreRequestDTO {
  name: string;
  address: string;
  phone: string;
  managerId?: number | null;
}

export interface UpdateStoreRequestDTO {
  name: string;
  address: string;
  phone: string;
}

export interface UpdateStoreStatusRequestDTO {
  status: StoreStatus;
  confirm?: boolean;
}

export interface CreateStoreManagerRequestDTO {
  name: string;
  email: string;
  password: string;
  storeId?: number | null;
}

export interface AssignStoreManagerRequestDTO {
  storeId: number | null;
}

export interface CategoryRequestDTO {
  name: string;
}

export interface UpdateCategoryStatusRequestDTO {
  status: CategoryStatus;
  confirm?: boolean;
}

export interface ProductRequestDTO {
  code: string;
  name: string;
  price: number;
  categoryId: number;
}

export interface UpdateProductStatusRequestDTO {
  status: ProductStatus;
}

export interface CreateEarningRuleRequestDTO {
  name: string;
  amountPerPoint: number;
  categoryId: number | null;
  timeFrom: string | null;
  timeTo: string | null;
  validFrom: string;
  validTo: string;
}

export interface UpdateEarningRuleRequestDTO extends CreateEarningRuleRequestDTO {
  version: number;
}

export interface UpdateEarningRuleStatusRequestDTO {
  status: RuleStatus;
}

export interface CreateRewardRequestDTO {
  name: string;
  description?: string | null;
  discountType: DiscountType;
  discountValue: number;
  minInvoiceAmount?: number;
  pointsRequired: number;
  stockQuantity: number;
  validityDays: number;
}

export interface UpdateRewardRequestDTO {
  name: string;
  description?: string | null;
  discountType: DiscountType;
  discountValue: number;
  minInvoiceAmount?: number;
  pointsRequired: number;
  validityDays: number;
  version: number;
}

export interface UpdateRewardStockRequestDTO {
  delta: number;
  reason: string;
  version: number;
}

export interface UpdateRewardStatusRequestDTO {
  status: RewardStatus;
}

export interface CancelVoucherRequestDTO {
  reason: string;
}

// ── Phase 4 Admin Tiers & System Config Requests / Status ────────

export interface MembershipTierStatusResponseDTO {
  id: number;
  isActive: boolean;
}

export interface CreateMembershipTierRequestDTO {
  name: string;
  threshold: number;
  pointMultiplier: number;
  evaluationMonths: number;
  benefits: string;
  rankOrder?: number | null;
}

export interface UpdateMembershipTierRequestDTO {
  threshold: number;
  pointMultiplier: number;
  benefits: string;
  version: number;
  confirm?: boolean;
}

export interface UpdateMembershipTierStatusRequestDTO {
  isActive: boolean;
}

export interface UpdateSystemConfigRequestDTO {
  value: string;
}

export { Role };
