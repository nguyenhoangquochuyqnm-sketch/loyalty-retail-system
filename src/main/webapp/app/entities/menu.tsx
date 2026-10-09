import React from 'react';
import { Translate } from 'react-jhipster';

import MenuItem from 'app/shared/layout/menus/menu-item';

const EntitiesMenu = () => {
  return (
    <>
      {/* prettier-ignore */}
      <MenuItem icon="asterisk" to="/product-category">
        <Translate contentKey="global.menu.entities.productCategory" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/product">
        <Translate contentKey="global.menu.entities.product" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/store">
        <Translate contentKey="global.menu.entities.store" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/user-account">
        <Translate contentKey="global.menu.entities.userAccount" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/refresh-token">
        <Translate contentKey="global.menu.entities.refreshToken" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/otp-verification">
        <Translate contentKey="global.menu.entities.otpVerification" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/membership-tier">
        <Translate contentKey="global.menu.entities.membershipTier" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/member">
        <Translate contentKey="global.menu.entities.member" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/tier-history">
        <Translate contentKey="global.menu.entities.tierHistory" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/wallet">
        <Translate contentKey="global.menu.entities.wallet" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/reward">
        <Translate contentKey="global.menu.entities.reward" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/voucher">
        <Translate contentKey="global.menu.entities.voucher" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/invoice">
        <Translate contentKey="global.menu.entities.invoice" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/invoice-item">
        <Translate contentKey="global.menu.entities.invoiceItem" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/earning-rule">
        <Translate contentKey="global.menu.entities.earningRule" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/invoice-rule-hit">
        <Translate contentKey="global.menu.entities.invoiceRuleHit" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/ledger">
        <Translate contentKey="global.menu.entities.ledger" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/ledger-allocation">
        <Translate contentKey="global.menu.entities.ledgerAllocation" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/audit-log">
        <Translate contentKey="global.menu.entities.auditLog" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/system-config">
        <Translate contentKey="global.menu.entities.systemConfig" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/idempotency-key">
        <Translate contentKey="global.menu.entities.idempotencyKey" />
      </MenuItem>
      {/* jhipster-needle-add-entity-to-menu - JHipster will add entities to the menu here */}
    </>
  );
};

export default EntitiesMenu;
