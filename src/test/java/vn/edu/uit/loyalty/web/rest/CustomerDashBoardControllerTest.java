package vn.edu.uit.loyalty.web.rest;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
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
import vn.edu.uit.loyalty.service.MemberService;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.WalletService;
import vn.edu.uit.loyalty.service.dto.response.CustomerProfileResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerTierResponseDTO;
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
}
