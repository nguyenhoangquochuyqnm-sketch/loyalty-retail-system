package vn.edu.uit.loyalty.web.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.MemberService;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.WalletService;
import vn.edu.uit.loyalty.service.dto.response.CustomerProfileResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.WalletBalanceResponseDTO;

@RestController
@RequestMapping({ "/api/v1", "/api" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.CUSTOMER + "\")")
public class CustomerDashBoardController {

    private static final Logger LOG = LoggerFactory.getLogger(CustomerDashBoardController.class);

    @Autowired
    private MemberService memberService;

    @Autowired
    private MembershipTierService membershipTierService;

    @Autowired
    private WalletService walletService;

    @GetMapping("/me")
    public ResponseEntity<CustomerProfileResponseDTO> getCustomerProfile() {
        LOG.debug("REST request to get Customer profile");
        return ResponseEntity.ok(memberService.getCustomerProfile());
    }

    @GetMapping("/wallet/balance")
    public ResponseEntity<WalletBalanceResponseDTO> getWalletBalance() {
        LOG.debug("REST request to get Customer wallet balance");
        return ResponseEntity.ok(walletService.getCustomerWalletBalance());
    }

    @GetMapping("/membership/tier")
    public ResponseEntity<CustomerTierResponseDTO> getMembershipTier() {
        LOG.debug("REST request to get Customer Membership Tier progress");
        return ResponseEntity.ok(membershipTierService.getCustomerTierProgress());
    }
}
