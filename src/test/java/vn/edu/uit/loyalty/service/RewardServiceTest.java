package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;

@ExtendWith(MockitoExtension.class)
class RewardServiceTest {

    @Mock
    private RewardRepository rewardRepository;

    @InjectMocks
    private RewardService rewardService;

    private MockedStatic<SecurityUtils> mockedSecurityUtils;

    @BeforeEach
    void setUp() {
        mockedSecurityUtils = mockStatic(SecurityUtils.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtils.close();
    }

    @Test
    void getRewards_defaultStatusActive_customerOmitsVersion() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

        Reward reward = Reward.builder()
            .id(10L)
            .name("50K Discount Voucher")
            .discountType(DiscountType.FIXED)
            .discountValue(new BigDecimal("50000.00"))
            .minInvoiceAmount(new BigDecimal("200000.00"))
            .pointsRequired(100)
            .stockQuantity(50)
            .validityDays(90)
            .status(RewardStatus.ACTIVE)
            .version(7L)
            .build();

        Page<Reward> page = new PageImpl<>(List.of(reward), Pageable.ofSize(20), 1);
        when(rewardRepository.findByStatus(eq(RewardStatus.ACTIVE), any(Pageable.class))).thenReturn(page);

        PageResponseDTO<RewardResponseDTO> response = rewardService.getRewards(null, 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).hasSize(1);
        RewardResponseDTO item = response.data().get(0);
        assertThat(item.id()).isEqualTo(10L);
        assertThat(item.name()).isEqualTo("50K Discount Voucher");
        assertThat(item.discountType()).isEqualTo(DiscountType.FIXED);
        assertThat(item.discountValue()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(item.minInvoiceAmount()).isEqualByComparingTo(BigDecimal.valueOf(200000));
        assertThat(item.pointsRequired()).isEqualTo(100);
        assertThat(item.stockQuantity()).isEqualTo(50);
        assertThat(item.validityDays()).isEqualTo(90);
        assertThat(item.status()).isEqualTo(RewardStatus.ACTIVE);
        assertThat(item.version()).isNull(); // Customer does not see version

        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(20);
        assertThat(response.pagination().totalElements()).isEqualTo(1);
        assertThat(response.pagination().totalPages()).isEqualTo(1);
    }

    @Test
    void getRewards_adminIncludesVersion() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(true);

        Reward reward = Reward.builder()
            .id(10L)
            .name("50K Discount Voucher")
            .discountType(DiscountType.FIXED)
            .discountValue(new BigDecimal("50000.00"))
            .minInvoiceAmount(new BigDecimal("200000.00"))
            .pointsRequired(100)
            .stockQuantity(50)
            .validityDays(90)
            .status(RewardStatus.ACTIVE)
            .version(7L)
            .build();

        Page<Reward> page = new PageImpl<>(List.of(reward), Pageable.ofSize(20), 1);
        when(rewardRepository.findByStatus(eq(RewardStatus.ACTIVE), any(Pageable.class))).thenReturn(page);

        PageResponseDTO<RewardResponseDTO> response = rewardService.getRewards("ACTIVE", 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).hasSize(1);
        RewardResponseDTO item = response.data().get(0);
        assertThat(item.id()).isEqualTo(10L);
        assertThat(item.version()).isEqualTo(7L); // Admin sees version
    }

    @Test
    void getRewards_adminRequestsInactive_success() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(true);

        Reward inactiveReward = Reward.builder()
            .id(12L)
            .name("100K VIP Discount")
            .discountType(DiscountType.FIXED)
            .discountValue(new BigDecimal("100000.00"))
            .minInvoiceAmount(new BigDecimal("500000.00"))
            .pointsRequired(200)
            .stockQuantity(10)
            .validityDays(60)
            .status(RewardStatus.INACTIVE)
            .version(2L)
            .build();

        Page<Reward> page = new PageImpl<>(List.of(inactiveReward), Pageable.ofSize(20), 1);
        when(rewardRepository.findByStatus(eq(RewardStatus.INACTIVE), any(Pageable.class))).thenReturn(page);

        PageResponseDTO<RewardResponseDTO> response = rewardService.getRewards("INACTIVE", 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).hasSize(1);
        assertThat(response.data().get(0).status()).isEqualTo(RewardStatus.INACTIVE);
        assertThat(response.data().get(0).version()).isEqualTo(2L);
    }

    @Test
    void getRewards_customerRequestsInactive_throwsForbidden() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> rewardService.getRewards("INACTIVE", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo("FORBIDDEN");
            });
    }

    @Test
    void getRewards_invalidStatus_throwsBadRequest() {
        assertThatThrownBy(() -> rewardService.getRewards("INVALID_STATUS", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo("INVALID_STATUS");
            });
    }

    @Test
    void getRewards_paginationClamping_success() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

        Page<Reward> emptyPage = new PageImpl<>(List.of(), Pageable.ofSize(100), 0);
        when(rewardRepository.findByStatus(eq(RewardStatus.ACTIVE), any(Pageable.class))).thenReturn(emptyPage);

        PageResponseDTO<RewardResponseDTO> response = rewardService.getRewards("ACTIVE", -5, 200);

        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(100);
    }
}
