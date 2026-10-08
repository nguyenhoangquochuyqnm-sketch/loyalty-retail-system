import auditLog from 'app/entities/audit-log/audit-log.reducer';
import earningRule from 'app/entities/earning-rule/earning-rule.reducer';
import idempotencyKey from 'app/entities/idempotency-key/idempotency-key.reducer';
import invoice from 'app/entities/invoice/invoice.reducer';
import invoiceItem from 'app/entities/invoice-item/invoice-item.reducer';
import invoiceRuleHit from 'app/entities/invoice-rule-hit/invoice-rule-hit.reducer';
import member from 'app/entities/member/member.reducer';
import membershipTier from 'app/entities/membership-tier/membership-tier.reducer';
import otpVerification from 'app/entities/otp-verification/otp-verification.reducer';
import product from 'app/entities/product/product.reducer';
import productCategory from 'app/entities/product-category/product-category.reducer';
import store from 'app/entities/store/store.reducer';
import tierHistory from 'app/entities/tier-history/tier-history.reducer';
import userAccount from 'app/entities/user-account/user-account.reducer';
import refreshToken from 'app/entities/refresh-token/refresh-token.reducer';
import voucher from 'app/entities/voucher/voucher.reducer';
import wallet from 'app/entities/wallet/wallet.reducer';
import reward from 'app/entities/reward/reward.reducer';
import ledger from 'app/entities/ledger/ledger.reducer';
import ledgerAllocation from 'app/entities/ledger-allocation/ledger-allocation.reducer';
import systemConfig from 'app/entities/system-config/system-config.reducer';
/* jhipster-needle-add-reducer-import - JHipster will add reducer here */

const entitiesReducers = {
  productCategory,
  product,
  store,
  userAccount,
  refreshToken,
  otpVerification,
  membershipTier,
  member,
  tierHistory,
  wallet,
  reward,
  voucher,
  invoice,
  invoiceItem,
  earningRule,
  invoiceRuleHit,
  ledger,
  ledgerAllocation,
  auditLog,
  systemConfig,
  idempotencyKey,
  // jhipster-needle-add-reducer-combine - JHipster will add reducer here
};

export default entitiesReducers;
