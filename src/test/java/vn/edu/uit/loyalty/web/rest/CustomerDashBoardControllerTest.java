package vn.edu.uit.loyalty.web.rest;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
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
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class CustomerDashBoardControllerTest {

    @Mock
    private MemberService memberService;

    @Mock
    private MembershipTierService membershipTierService;

    @Mock
    private WalletService walletService;

    @Mock
    private LedgerService ledgerService;

    @Mock
    private VoucherService voucherService;

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private CustomerDashBoardController customerDashBoardController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(customerDashBoardController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void getCustomerProfile_success_returns200() throws Exception {
        CustomerProfileResponseDTO responseDTO = new CustomerProfileResponseDTO(
            42L,
            1234L,
            "Nguyen Van A",
            "a@example.com",
            "opaque-token-xyz",
            "Gold",
            Instant.parse("2026-01-15T08:00:00Z")
        );

        when(memberService.getCustomerProfile()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/me").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(42))
            .andExpect(jsonPath("$.memberId").value(1234))
            .andExpect(jsonPath("$.name").value("Nguyen Van A"))
            .andExpect(jsonPath("$.email").value("a@example.com"))
            .andExpect(jsonPath("$.qrCode").value("opaque-token-xyz"))
            .andExpect(jsonPath("$.tier").value("Gold"))
            .andExpect(jsonPath("$.memberSince").value("2026-01-15T08:00:00Z"));

        verify(memberService).getCustomerProfile();
    }

    @Test
    void getCustomerProfile_viaApiPrefix_success_returns200() throws Exception {
        CustomerProfileResponseDTO responseDTO = new CustomerProfileResponseDTO(
            42L,
            1234L,
            "Nguyen Van A",
            "a@example.com",
            "opaque-token-xyz",
            "Silver",
            Instant.parse("2026-01-15T08:00:00Z")
        );

        when(memberService.getCustomerProfile()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/me").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(1234))
            .andExpect(jsonPath("$.tier").value("Silver"));

        verify(memberService).getCustomerProfile();
    }

    @Test
    void getCustomerProfile_unauthorized_returns401() throws Exception {
        when(memberService.getCustomerProfile()).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/me").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }

    @Test
    void getCustomerProfile_memberNotFound_returns404() throws Exception {
        when(memberService.getCustomerProfile()).thenThrow(new ResourceNotFoundException("Member", 999L));

        mockMvc
            .perform(get("/api/v1/me").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void getWalletBalance_success_returns200() throws Exception {
        WalletBalanceResponseDTO responseDTO = new WalletBalanceResponseDTO(5200L, 12000L, 6000L, 800L);

        when(walletService.getCustomerWalletBalance()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/wallet/balance").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.availableBalance").value(5200))
            .andExpect(jsonPath("$.totalEarned").value(12000))
            .andExpect(jsonPath("$.totalRedeemed").value(6000))
            .andExpect(jsonPath("$.totalExpired").value(800));

        verify(walletService).getCustomerWalletBalance();
    }

    @Test
    void getWalletBalance_viaApiPrefix_success_returns200() throws Exception {
        WalletBalanceResponseDTO responseDTO = new WalletBalanceResponseDTO(100L, 200L, 100L, 0L);

        when(walletService.getCustomerWalletBalance()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/wallet/balance").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.availableBalance").value(100))
            .andExpect(jsonPath("$.totalEarned").value(200));

        verify(walletService).getCustomerWalletBalance();
    }

    @Test
    void getWalletBalance_unauthorized_returns401() throws Exception {
        when(walletService.getCustomerWalletBalance()).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/wallet/balance").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }

    @Test
    void getWalletBalance_walletNotFound_returns404() throws Exception {
        when(walletService.getCustomerWalletBalance()).thenThrow(new ResourceNotFoundException("Wallet", 999L));

        mockMvc
            .perform(get("/api/v1/wallet/balance").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void getMembershipTier_success_returns200() throws Exception {
        CustomerTierResponseDTO.TierInfo tierInfo = new CustomerTierResponseDTO.TierInfo(
            2L,
            "Gold",
            2,
            BigDecimal.valueOf(1.5),
            "Free shipping, priority support, 1.5x points"
        );
        CustomerTierResponseDTO.ProgressInfo progressInfo = new CustomerTierResponseDTO.ProgressInfo(
            BigDecimal.valueOf(7500000),
            "Diamond",
            BigDecimal.valueOf(15000000),
            12
        );
        CustomerTierResponseDTO responseDTO = new CustomerTierResponseDTO(tierInfo, progressInfo, false);

        when(membershipTierService.getCustomerTierProgress()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/membership/tier").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tier.id").value(2))
            .andExpect(jsonPath("$.tier.name").value("Gold"))
            .andExpect(jsonPath("$.tier.rankOrder").value(2))
            .andExpect(jsonPath("$.tier.pointMultiplier").value(1.5))
            .andExpect(jsonPath("$.tier.benefits").value("Free shipping, priority support, 1.5x points"))
            .andExpect(jsonPath("$.progress.currentSpending").value(7500000))
            .andExpect(jsonPath("$.progress.nextTierName").value("Diamond"))
            .andExpect(jsonPath("$.progress.nextTierThreshold").value(15000000))
            .andExpect(jsonPath("$.progress.evaluationPeriodMonths").value(12))
            .andExpect(jsonPath("$.downgradeWarning").value(false));

        verify(membershipTierService).getCustomerTierProgress();
    }

    @Test
    void getMembershipTier_viaApiPrefix_success_returns200() throws Exception {
        CustomerTierResponseDTO.TierInfo tierInfo = new CustomerTierResponseDTO.TierInfo(
            1L,
            "Silver",
            1,
            BigDecimal.valueOf(1.0),
            "Basic benefits"
        );
        CustomerTierResponseDTO.ProgressInfo progressInfo = new CustomerTierResponseDTO.ProgressInfo(
            BigDecimal.valueOf(2000000),
            "Gold",
            BigDecimal.valueOf(5000000),
            12
        );
        CustomerTierResponseDTO responseDTO = new CustomerTierResponseDTO(tierInfo, progressInfo, false);

        when(membershipTierService.getCustomerTierProgress()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/membership/tier").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tier.name").value("Silver"));

        verify(membershipTierService).getCustomerTierProgress();
    }

    @Test
    void getMembershipTier_topTier_returnsNullNextTier() throws Exception {
        CustomerTierResponseDTO.TierInfo tierInfo = new CustomerTierResponseDTO.TierInfo(
            3L,
            "Diamond",
            3,
            BigDecimal.valueOf(2.0),
            "VIP benefits"
        );
        CustomerTierResponseDTO.ProgressInfo progressInfo = new CustomerTierResponseDTO.ProgressInfo(
            BigDecimal.valueOf(25000000),
            null,
            null,
            12
        );
        CustomerTierResponseDTO responseDTO = new CustomerTierResponseDTO(tierInfo, progressInfo, false);

        when(membershipTierService.getCustomerTierProgress()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/membership/tier").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tier.name").value("Diamond"))
            .andExpect(jsonPath("$.progress.nextTierName").value(nullValue()))
            .andExpect(jsonPath("$.progress.nextTierThreshold").value(nullValue()));
    }

    @Test
    void getMembershipTier_downgradeWarning_true() throws Exception {
        CustomerTierResponseDTO.TierInfo tierInfo = new CustomerTierResponseDTO.TierInfo(
            2L,
            "Gold",
            2,
            BigDecimal.valueOf(1.5),
            "Gold benefits"
        );
        CustomerTierResponseDTO.ProgressInfo progressInfo = new CustomerTierResponseDTO.ProgressInfo(
            BigDecimal.valueOf(3000000),
            "Diamond",
            BigDecimal.valueOf(15000000),
            12
        );
        CustomerTierResponseDTO responseDTO = new CustomerTierResponseDTO(tierInfo, progressInfo, true);

        when(membershipTierService.getCustomerTierProgress()).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/membership/tier").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.downgradeWarning").value(true));
    }

    @Test
    void getMembershipTier_unauthorized_returns401() throws Exception {
        when(membershipTierService.getCustomerTierProgress()).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/membership/tier").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }

    @Test
    void getMembershipTier_memberNotFound_returns404() throws Exception {
        when(membershipTierService.getCustomerTierProgress()).thenThrow(new ResourceNotFoundException("Member", 999L));

        mockMvc
            .perform(get("/api/v1/membership/tier").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void getLedger_success_returns200() throws Exception {
        CustomerLedgerEntryResponseDTO earn = new CustomerLedgerEntryResponseDTO(
            501L,
            LedgerEntryType.EARN,
            50,
            Instant.parse("2027-10-05T08:30:00Z"),
            "INV-20261005-001",
            null,
            Instant.parse("2026-10-05T08:30:00Z")
        );

        CustomerLedgerEntryResponseDTO redeem = new CustomerLedgerEntryResponseDTO(
            498L,
            LedgerEntryType.REDEEM,
            -100,
            null,
            null,
            "a3b8f1d2-0000-0000-0000-000000000000",
            Instant.parse("2026-10-04T14:20:00Z")
        );

        PageResponseDTO<CustomerLedgerEntryResponseDTO> pageResponse = PageResponseDTO.of(List.of(earn, redeem), 1, 20, 87, 5);

        when(ledgerService.getCustomerLedger("EARN", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(
                get("/api/v1/ledger")
                    .param("type", "EARN")
                    .param("from", "2026-10-01")
                    .param("to", "2026-10-05")
                    .param("page", "1")
                    .param("size", "20")
                    .accept(MediaType.APPLICATION_JSON)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(501))
            .andExpect(jsonPath("$.data[0].entryType").value("EARN"))
            .andExpect(jsonPath("$.data[0].pointsDelta").value(50))
            .andExpect(jsonPath("$.data[0].expiresAt").value("2027-10-05T08:30:00Z"))
            .andExpect(jsonPath("$.data[0].invoiceNo").value("INV-20261005-001"))
            .andExpect(jsonPath("$.data[0].voucherCode").doesNotExist())
            .andExpect(jsonPath("$.data[1].id").value(498))
            .andExpect(jsonPath("$.data[1].entryType").value("REDEEM"))
            .andExpect(jsonPath("$.data[1].pointsDelta").value(-100))
            .andExpect(jsonPath("$.data[1].voucherCode").value("a3b8f1d2-0000-0000-0000-000000000000"))
            .andExpect(jsonPath("$.data[1].invoiceNo").doesNotExist())
            .andExpect(jsonPath("$.data[1].expiresAt").doesNotExist())
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(87))
            .andExpect(jsonPath("$.pagination.totalPages").value(5));

        verify(ledgerService).getCustomerLedger("EARN", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), 1, 20);
    }

    @Test
    void getLedger_viaApiPrefix_success_returns200() throws Exception {
        PageResponseDTO<CustomerLedgerEntryResponseDTO> pageResponse = PageResponseDTO.of(List.of(), 1, 20, 0, 0);

        when(ledgerService.getCustomerLedger(null, null, null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/ledger").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verify(ledgerService).getCustomerLedger(null, null, null, 1, 20);
    }

    @Test
    void getLedger_invalidDateRange_returns400() throws Exception {
        when(ledgerService.getCustomerLedger(null, LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 5), 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE)
        );

        mockMvc
            .perform(get("/api/v1/ledger").param("from", "2026-10-10").param("to", "2026-10-05").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_DATE_RANGE));
    }

    @Test
    void getLedger_invalidType_returns400() throws Exception {
        when(ledgerService.getCustomerLedger("UNKNOWN", null, null, 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        mockMvc
            .perform(get("/api/v1/ledger").param("type", "UNKNOWN").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));
    }

    @Test
    void getLedger_unauthorized_returns401() throws Exception {
        when(ledgerService.getCustomerLedger(null, null, null, 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/ledger").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }

    @Test
    void getLedger_walletNotFound_returns404() throws Exception {
        when(ledgerService.getCustomerLedger(null, null, null, 1, 20)).thenThrow(new ResourceNotFoundException("Wallet", 999L));

        mockMvc
            .perform(get("/api/v1/ledger").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void getMyVouchers_success_returns200() throws Exception {
        CustomerVoucherResponseDTO activeVoucher = new CustomerVoucherResponseDTO(
            55L,
            "a3b8f1d2-0000-0000-0000-000000000000",
            "50K Off Next Purchase",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            VoucherStatus.ACTIVE,
            Instant.parse("2026-09-20T10:00:00Z"),
            Instant.parse("2026-12-20T23:59:59Z"),
            null,
            null
        );

        CustomerVoucherResponseDTO usedVoucher = new CustomerVoucherResponseDTO(
            50L,
            "c7e9a4b1-0000-0000-0000-000000000000",
            "10% Discount",
            DiscountType.PERCENT,
            BigDecimal.valueOf(10),
            BigDecimal.valueOf(500000),
            VoucherStatus.USED,
            Instant.parse("2026-09-10T10:00:00Z"),
            Instant.parse("2026-11-20T23:59:59Z"),
            Instant.parse("2026-09-25T15:30:00Z"),
            "INV-20260925-042"
        );

        PageResponseDTO<CustomerVoucherResponseDTO> pageResponse = PageResponseDTO.of(List.of(activeVoucher, usedVoucher), 1, 20, 2, 1);

        when(voucherService.getCustomerVouchers(null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/my/vouchers").param("page", "1").param("size", "20").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(55))
            .andExpect(jsonPath("$.data[0].code").value("a3b8f1d2-0000-0000-0000-000000000000"))
            .andExpect(jsonPath("$.data[0].rewardName").value("50K Off Next Purchase"))
            .andExpect(jsonPath("$.data[0].discountType").value("FIXED"))
            .andExpect(jsonPath("$.data[0].discountValue").value(50000))
            .andExpect(jsonPath("$.data[0].minInvoiceAmount").value(200000))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].issuedAt").value("2026-09-20T10:00:00Z"))
            .andExpect(jsonPath("$.data[0].expiryDate").value("2026-12-20T23:59:59Z"))
            .andExpect(jsonPath("$.data[0].usedAt").doesNotExist())
            .andExpect(jsonPath("$.data[0].invoiceNo").doesNotExist())
            .andExpect(jsonPath("$.data[1].id").value(50))
            .andExpect(jsonPath("$.data[1].code").value("c7e9a4b1-0000-0000-0000-000000000000"))
            .andExpect(jsonPath("$.data[1].rewardName").value("10% Discount"))
            .andExpect(jsonPath("$.data[1].discountType").value("PERCENT"))
            .andExpect(jsonPath("$.data[1].discountValue").value(10))
            .andExpect(jsonPath("$.data[1].minInvoiceAmount").value(500000))
            .andExpect(jsonPath("$.data[1].status").value("USED"))
            .andExpect(jsonPath("$.data[1].usedAt").value("2026-09-25T15:30:00Z"))
            .andExpect(jsonPath("$.data[1].invoiceNo").value("INV-20260925-042"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(2))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(voucherService).getCustomerVouchers(null, 1, 20);
    }

    @Test
    void getMyVouchers_withStatusFilter_success_returns200() throws Exception {
        PageResponseDTO<CustomerVoucherResponseDTO> pageResponse = PageResponseDTO.of(List.of(), 1, 20, 0, 0);

        when(voucherService.getCustomerVouchers("ACTIVE", 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/my/vouchers").param("status", "ACTIVE").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verify(voucherService).getCustomerVouchers("ACTIVE", 1, 20);
    }

    @Test
    void getMyVouchers_viaApiPrefix_success_returns200() throws Exception {
        PageResponseDTO<CustomerVoucherResponseDTO> pageResponse = PageResponseDTO.of(List.of(), 1, 20, 0, 0);

        when(voucherService.getCustomerVouchers(null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/my/vouchers").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verify(voucherService).getCustomerVouchers(null, 1, 20);
    }

    @Test
    void getMyVouchers_invalidStatus_returns400() throws Exception {
        when(voucherService.getCustomerVouchers("INVALID", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        mockMvc
            .perform(get("/api/v1/my/vouchers").param("status", "INVALID").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));
    }

    @Test
    void getMyVouchers_unauthorized_returns401() throws Exception {
        when(voucherService.getCustomerVouchers(null, 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/my/vouchers").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }

    @Test
    void getMyInvoices_success_returns200() throws Exception {
        CustomerInvoiceSummaryResponseDTO inv1 = new CustomerInvoiceSummaryResponseDTO(
            1001L,
            "INV-20261005-001",
            "Store ABC",
            BigDecimal.valueOf(450000),
            50,
            Instant.parse("2026-10-05T08:30:00Z")
        );
        CustomerInvoiceSummaryResponseDTO inv2 = new CustomerInvoiceSummaryResponseDTO(
            1002L,
            "INV-20261006-002",
            "Store XYZ",
            BigDecimal.valueOf(120000),
            0,
            Instant.parse("2026-10-06T14:15:00Z")
        );

        PageResponseDTO<CustomerInvoiceSummaryResponseDTO> pageResponse = PageResponseDTO.of(List.of(inv1, inv2), 1, 20, 2, 1);

        when(invoiceService.getCustomerInvoices(null, null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/my/invoices").param("page", "1").param("size", "20").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(1001))
            .andExpect(jsonPath("$.data[0].invoiceNo").value("INV-20261005-001"))
            .andExpect(jsonPath("$.data[0].storeName").value("Store ABC"))
            .andExpect(jsonPath("$.data[0].total").value(450000))
            .andExpect(jsonPath("$.data[0].pointsEarned").value(50))
            .andExpect(jsonPath("$.data[0].paidAt").value("2026-10-05T08:30:00Z"))
            .andExpect(jsonPath("$.data[1].id").value(1002))
            .andExpect(jsonPath("$.data[1].invoiceNo").value("INV-20261006-002"))
            .andExpect(jsonPath("$.data[1].storeName").value("Store XYZ"))
            .andExpect(jsonPath("$.data[1].total").value(120000))
            .andExpect(jsonPath("$.data[1].pointsEarned").value(0))
            .andExpect(jsonPath("$.data[1].paidAt").value("2026-10-06T14:15:00Z"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(2))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(invoiceService).getCustomerInvoices(null, null, 1, 20);
    }

    @Test
    void getMyInvoices_withDateRange_success_returns200() throws Exception {
        PageResponseDTO<CustomerInvoiceSummaryResponseDTO> pageResponse = PageResponseDTO.of(List.of(), 1, 20, 0, 0);

        when(invoiceService.getCustomerInvoices(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(
                get("/api/v1/my/invoices")
                    .param("from", "2026-10-01")
                    .param("to", "2026-10-31")
                    .param("page", "1")
                    .param("size", "20")
                    .accept(MediaType.APPLICATION_JSON)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verify(invoiceService).getCustomerInvoices(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 1, 20);
    }

    @Test
    void getMyInvoices_viaApiPrefix_success_returns200() throws Exception {
        PageResponseDTO<CustomerInvoiceSummaryResponseDTO> pageResponse = PageResponseDTO.of(List.of(), 1, 20, 0, 0);

        when(invoiceService.getCustomerInvoices(null, null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/my/invoices").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verify(invoiceService).getCustomerInvoices(null, null, 1, 20);
    }

    @Test
    void getMyInvoices_invalidDateRange_returns400() throws Exception {
        when(invoiceService.getCustomerInvoices(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 1), 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE)
        );

        mockMvc
            .perform(get("/api/v1/my/invoices").param("from", "2026-10-31").param("to", "2026-10-01").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_DATE_RANGE));
    }

    @Test
    void getMyInvoices_unauthorized_returns401() throws Exception {
        when(invoiceService.getCustomerInvoices(null, null, 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/my/invoices").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }

    @Test
    void getMyInvoiceDetail_withVoucher_success_returns200() throws Exception {
        CustomerInvoiceDetailResponseDTO detailDTO = new CustomerInvoiceDetailResponseDTO(
            1001L,
            "INV-20261005-001",
            "Store ABC",
            Instant.parse("2026-10-05T08:30:00Z"),
            List.of(
                new CustomerInvoiceDetailResponseDTO.ItemDTO(
                    "Premium Coffee",
                    "Beverages",
                    BigDecimal.valueOf(50000),
                    3,
                    BigDecimal.valueOf(150000)
                )
            ),
            BigDecimal.valueOf(500000),
            BigDecimal.valueOf(50000),
            new CustomerInvoiceDetailResponseDTO.VoucherDTO(
                "a3b8f1d2-0000-0000-0000-000000000000",
                DiscountType.FIXED,
                BigDecimal.valueOf(50000)
            ),
            BigDecimal.valueOf(450000),
            50
        );

        when(invoiceService.getCustomerInvoiceDetail(1001L)).thenReturn(detailDTO);

        mockMvc
            .perform(get("/api/v1/my/invoices/1001").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1001))
            .andExpect(jsonPath("$.invoiceNo").value("INV-20261005-001"))
            .andExpect(jsonPath("$.storeName").value("Store ABC"))
            .andExpect(jsonPath("$.paidAt").value("2026-10-05T08:30:00Z"))
            .andExpect(jsonPath("$.items[0].productName").value("Premium Coffee"))
            .andExpect(jsonPath("$.items[0].categoryName").value("Beverages"))
            .andExpect(jsonPath("$.items[0].unitPrice").value(50000))
            .andExpect(jsonPath("$.items[0].quantity").value(3))
            .andExpect(jsonPath("$.items[0].lineTotal").value(150000))
            .andExpect(jsonPath("$.grossTotal").value(500000))
            .andExpect(jsonPath("$.discountAmount").value(50000))
            .andExpect(jsonPath("$.voucher.code").value("a3b8f1d2-0000-0000-0000-000000000000"))
            .andExpect(jsonPath("$.voucher.discountType").value("FIXED"))
            .andExpect(jsonPath("$.voucher.discountValue").value(50000))
            .andExpect(jsonPath("$.total").value(450000))
            .andExpect(jsonPath("$.pointsEarned").value(50));

        verify(invoiceService).getCustomerInvoiceDetail(1001L);
    }

    @Test
    void getMyInvoiceDetail_withoutVoucher_viaApiPrefix_rendersNullVoucher_returns200() throws Exception {
        CustomerInvoiceDetailResponseDTO detailDTO = new CustomerInvoiceDetailResponseDTO(
            1002L,
            "INV-20261006-002",
            "Store XYZ",
            Instant.parse("2026-10-06T14:15:00Z"),
            List.of(),
            BigDecimal.valueOf(120000),
            BigDecimal.ZERO,
            null,
            BigDecimal.valueOf(120000),
            0
        );

        when(invoiceService.getCustomerInvoiceDetail(1002L)).thenReturn(detailDTO);

        mockMvc
            .perform(get("/api/my/invoices/1002").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1002))
            .andExpect(jsonPath("$.voucher").value(nullValue()))
            .andExpect(jsonPath("$.pointsEarned").value(0));

        verify(invoiceService).getCustomerInvoiceDetail(1002L);
    }

    @Test
    void getMyInvoiceDetail_forbidden_returns403() throws Exception {
        when(invoiceService.getCustomerInvoiceDetail(1001L)).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.FORBIDDEN)
        );

        mockMvc
            .perform(get("/api/v1/my/invoices/1001").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.FORBIDDEN));
    }

    @Test
    void getMyInvoiceDetail_notFound_returns404() throws Exception {
        when(invoiceService.getCustomerInvoiceDetail(9999L)).thenThrow(new ResourceNotFoundException("Invoice", 9999L));

        mockMvc
            .perform(get("/api/v1/my/invoices/9999").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void getMyInvoiceDetail_unauthorized_returns401() throws Exception {
        when(invoiceService.getCustomerInvoiceDetail(1001L)).thenThrow(
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        mockMvc
            .perform(get("/api/v1/my/invoices/1001").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.UNAUTHORIZED));
    }
}
