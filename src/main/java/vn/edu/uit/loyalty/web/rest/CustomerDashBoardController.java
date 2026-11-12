package vn.edu.uit.loyalty.web.rest;

import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.InvoiceService;
import vn.edu.uit.loyalty.service.LedgerService;
import vn.edu.uit.loyalty.service.MemberService;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.VoucherService;
import vn.edu.uit.loyalty.service.WalletService;
import vn.edu.uit.loyalty.service.dto.response.CustomerInvoiceDetailResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerInvoiceSummaryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerLedgerEntryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerProfileResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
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

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private VoucherService voucherService;

    @Autowired
    private InvoiceService invoiceService;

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

    @GetMapping("/ledger")
    public ResponseEntity<PageResponseDTO<CustomerLedgerEntryResponseDTO>> getLedger(
        @RequestParam(required = false) String type,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get Customer point ledger - type: {}, from: {}, to: {}, page: {}, size: {}", type, from, to, page, size);
        return ResponseEntity.ok(ledgerService.getCustomerLedger(type, from, to, page, size));
    }

    @GetMapping("/membership/tier")
    public ResponseEntity<CustomerTierResponseDTO> getMembershipTier() {
        LOG.debug("REST request to get Customer Membership Tier progress");
        return ResponseEntity.ok(membershipTierService.getCustomerTierProgress());
    }

    @GetMapping("/my/vouchers")
    public ResponseEntity<PageResponseDTO<CustomerVoucherResponseDTO>> getMyVouchers(
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get Customer vouchers - status: {}, page: {}, size: {}", status, page, size);
        return ResponseEntity.ok(voucherService.getCustomerVouchers(status, page, size));
    }

    @GetMapping("/my/invoices")
    public ResponseEntity<PageResponseDTO<CustomerInvoiceSummaryResponseDTO>> getMyInvoices(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get Customer paid purchase history - from: {}, to: {}, page: {}, size: {}", from, to, page, size);
        return ResponseEntity.ok(invoiceService.getCustomerInvoices(from, to, page, size));
    }

    @GetMapping("/my/invoices/{id}")
    public ResponseEntity<CustomerInvoiceDetailResponseDTO> getMyInvoiceDetail(@PathVariable Long id) {
        LOG.debug("REST request to get Customer invoice detail - id: {}", id);
        return ResponseEntity.ok(invoiceService.getCustomerInvoiceDetail(id));
    }
}
