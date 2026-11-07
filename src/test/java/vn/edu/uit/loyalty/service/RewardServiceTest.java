package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.IdempotencyKey;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateRewardRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardStockRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RedeemResult;
import vn.edu.uit.loyalty.service.dto.response.RedeemRewardResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardStockResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class RewardServiceTest {

    @Mock
    private RewardRepository rewardRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Mock
    private VoucherRepository voucherRepository;

    @Mock
    private LedgerService ledgerService;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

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
            .description("50,000 VND off on orders from 200,000 VND")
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
        assertThat(item.description()).isEqualTo("50,000 VND off on orders from 200,000 VND");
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

    @Test
    void redeemReward_idempotencyHit_returnsDeserializedSnapshotAndReplayTrue() {
        Long memberId = 1L;
        Long rewardId = 10L;
        String idKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";
        String snapshotJson = """
        {"voucherId":55,"voucherCode":"a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b","expiryDate":"2027-01-03T23:59:59Z","pointsSpent":100}""";

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

        Wallet wallet = Wallet.builder().id(1L).balanceCache(500).build();
        when(walletRepository.findForUpdateByMemberId(memberId)).thenReturn(Optional.of(wallet));

        IdempotencyKey idempotencyKey = IdempotencyKey.builder().id(1L).idKey(idKey).responseSnapshot(snapshotJson).build();

        when(idempotencyKeyRepository.findByIdKeyAndMemberIdAndExpiresAtAfter(eq(idKey), eq(memberId), any(Instant.class))).thenReturn(
            Optional.of(idempotencyKey)
        );

        RedeemResult result = rewardService.redeemReward(rewardId, idKey);

        assertThat(result).isNotNull();
        assertThat(result.isReplay()).isTrue();
        RedeemRewardResponseDTO dto = result.response();
        assertThat(dto.voucherId()).isEqualTo(55L);
        assertThat(dto.voucherCode()).isEqualTo("a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b");
        assertThat(dto.expiryDate()).isEqualTo(Instant.parse("2027-01-03T23:59:59Z"));
        assertThat(dto.pointsSpent()).isEqualTo(100);
        verifyNoInteractions(rewardRepository);
    }

    @Test
    void redeemReward_firstAttempt_success() {
        Long memberId = 1L;
        Long rewardId = 10L;
        String idKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

        Member member = new Member();
        member.setId(memberId);

        Wallet wallet = Wallet.builder().id(1L).balanceCache(500).member(member).build();
        when(walletRepository.findForUpdateByMemberId(memberId)).thenReturn(Optional.of(wallet));

        when(idempotencyKeyRepository.findByIdKeyAndMemberIdAndExpiresAtAfter(eq(idKey), eq(memberId), any(Instant.class))).thenReturn(
            Optional.empty()
        );

        Reward reward = Reward.builder()
            .id(rewardId)
            .name("50K Discount Voucher")
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .minInvoiceAmount(BigDecimal.valueOf(200000))
            .pointsRequired(100)
            .stockQuantity(50)
            .validityDays(90)
            .status(RewardStatus.ACTIVE)
            .build();
        when(rewardRepository.findForUpdateByIdAndStatus(rewardId, RewardStatus.ACTIVE)).thenReturn(Optional.of(reward));

        UUID voucherCode = UUID.fromString("a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b");
        Instant expiryDate = Instant.now().plusSeconds(90 * 86400);
        Voucher savedVoucher = Voucher.builder().id(55L).code(voucherCode).expiryDate(expiryDate).build();
        when(voucherRepository.save(any(Voucher.class))).thenReturn(savedVoucher);

        RedeemResult result = rewardService.redeemReward(rewardId, idKey);

        assertThat(result).isNotNull();
        assertThat(result.isReplay()).isFalse();
        RedeemRewardResponseDTO dto = result.response();
        assertThat(dto.voucherId()).isEqualTo(55L);
        assertThat(dto.voucherCode()).isEqualTo("a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b");
        assertThat(dto.expiryDate()).isEqualTo(expiryDate);
        assertThat(dto.pointsSpent()).isEqualTo(100);

        // Verify balance and stock decremented
        assertThat(wallet.getBalanceCache()).isEqualTo(400);
        assertThat(reward.getStockQuantity()).isEqualTo(49);

        verify(walletRepository).save(wallet);
        verify(rewardRepository).save(reward);
        verify(voucherRepository).save(any(Voucher.class));
        verify(ledgerService).createRedeemEntryWithFifoAllocation(eq(wallet), eq(savedVoucher), eq(100), any(Instant.class));
        verify(idempotencyKeyRepository).save(any(IdempotencyKey.class));
    }

    @Test
    void redeemReward_insufficientPoints_throwsConflict() {
        Long memberId = 1L;
        Long rewardId = 10L;
        String idKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

        Wallet wallet = Wallet.builder().id(1L).balanceCache(50).build();
        when(walletRepository.findForUpdateByMemberId(memberId)).thenReturn(Optional.of(wallet));

        when(idempotencyKeyRepository.findByIdKeyAndMemberIdAndExpiresAtAfter(eq(idKey), eq(memberId), any(Instant.class))).thenReturn(
            Optional.empty()
        );

        Reward reward = Reward.builder().id(rewardId).pointsRequired(100).stockQuantity(50).status(RewardStatus.ACTIVE).build();
        when(rewardRepository.findForUpdateByIdAndStatus(rewardId, RewardStatus.ACTIVE)).thenReturn(Optional.of(reward));

        assertThatThrownBy(() -> rewardService.redeemReward(rewardId, idKey))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INSUFFICIENT_POINTS);
            });
    }

    @Test
    void redeemReward_outOfStock_throwsConflict() {
        Long memberId = 1L;
        Long rewardId = 10L;
        String idKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

        Wallet wallet = Wallet.builder().id(1L).balanceCache(500).build();
        when(walletRepository.findForUpdateByMemberId(memberId)).thenReturn(Optional.of(wallet));

        when(idempotencyKeyRepository.findByIdKeyAndMemberIdAndExpiresAtAfter(eq(idKey), eq(memberId), any(Instant.class))).thenReturn(
            Optional.empty()
        );

        Reward reward = Reward.builder().id(rewardId).pointsRequired(100).stockQuantity(0).status(RewardStatus.ACTIVE).build();
        when(rewardRepository.findForUpdateByIdAndStatus(rewardId, RewardStatus.ACTIVE)).thenReturn(Optional.of(reward));

        assertThatThrownBy(() -> rewardService.redeemReward(rewardId, idKey))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.OUT_OF_STOCK);
            });
    }

    @Test
    void redeemReward_rewardNotFoundOrInactive_throwsNotFound() {
        Long memberId = 1L;
        Long rewardId = 10L;
        String idKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

        Wallet wallet = Wallet.builder().id(1L).balanceCache(500).build();
        when(walletRepository.findForUpdateByMemberId(memberId)).thenReturn(Optional.of(wallet));

        when(idempotencyKeyRepository.findByIdKeyAndMemberIdAndExpiresAtAfter(eq(idKey), eq(memberId), any(Instant.class))).thenReturn(
            Optional.empty()
        );

        when(rewardRepository.findForUpdateByIdAndStatus(rewardId, RewardStatus.ACTIVE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rewardService.redeemReward(rewardId, idKey))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.REWARD_NOT_FOUND);
            });
    }

    @Test
    void redeemReward_unauthorized_throwsUnauthorized() {
        Long rewardId = 10L;
        String idKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rewardService.redeemReward(rewardId, idKey))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
            });
    }

    @Test
    void createReward_success_fixedDiscount() {
        CreateRewardRequestDTO request = new CreateRewardRequestDTO(
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90
        );

        when(rewardRepository.existsByNameIgnoreCase("50K Discount Voucher")).thenReturn(false);
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> {
            Reward reward = invocation.getArgument(0);
            reward.setId(11L);
            reward.setVersion(0L);
            return reward;
        });

        RewardResponseDTO result = rewardService.createReward(request);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(11L);
        assertThat(result.name()).isEqualTo("50K Discount Voucher");
        assertThat(result.description()).isEqualTo("50,000 VND off on orders from 200,000 VND");
        assertThat(result.discountType()).isEqualTo(DiscountType.FIXED);
        assertThat(result.discountValue()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(result.minInvoiceAmount()).isEqualByComparingTo(BigDecimal.valueOf(200000));
        assertThat(result.pointsRequired()).isEqualTo(100);
        assertThat(result.stockQuantity()).isEqualTo(50);
        assertThat(result.validityDays()).isEqualTo(90);
        assertThat(result.status()).isEqualTo(RewardStatus.ACTIVE);
        assertThat(result.version()).isEqualTo(0L);

        verify(rewardRepository).saveAndFlush(any(Reward.class));
    }

    @Test
    void createReward_success_percentDiscount_withDefaultMinInvoiceAmount() {
        CreateRewardRequestDTO request = new CreateRewardRequestDTO(
            "10% Discount",
            "10% off on all beverages",
            DiscountType.PERCENT,
            BigDecimal.valueOf(10),
            null, // Defaults to 0
            50,
            100,
            30
        );

        when(rewardRepository.existsByNameIgnoreCase("10% Discount")).thenReturn(false);
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> {
            Reward reward = invocation.getArgument(0);
            reward.setId(12L);
            reward.setVersion(0L);
            return reward;
        });

        RewardResponseDTO result = rewardService.createReward(request);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(12L);
        assertThat(result.name()).isEqualTo("10% Discount");
        assertThat(result.description()).isEqualTo("10% off on all beverages");
        assertThat(result.discountType()).isEqualTo(DiscountType.PERCENT);
        assertThat(result.discountValue()).isEqualByComparingTo(BigDecimal.valueOf(10));
        assertThat(result.minInvoiceAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.pointsRequired()).isEqualTo(50);
        assertThat(result.stockQuantity()).isEqualTo(100);
        assertThat(result.validityDays()).isEqualTo(30);
        assertThat(result.status()).isEqualTo(RewardStatus.ACTIVE);
        assertThat(result.version()).isEqualTo(0L);
    }

    @Test
    void createReward_duplicateName_throwsConflict() {
        CreateRewardRequestDTO request = new CreateRewardRequestDTO(
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90
        );

        when(rewardRepository.existsByNameIgnoreCase("50K Discount Voucher")).thenReturn(true);

        assertThatThrownBy(() -> rewardService.createReward(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });

        verify(rewardRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReward_dataIntegrityViolation_throwsConflict() {
        CreateRewardRequestDTO request = new CreateRewardRequestDTO(
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90
        );

        when(rewardRepository.existsByNameIgnoreCase("50K Discount Voucher")).thenReturn(false);
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenThrow(
            new org.springframework.dao.DataIntegrityViolationException("Unique constraint violation")
        );

        assertThatThrownBy(() -> rewardService.createReward(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }

    // â”€â”€ Update Reward (10.2 PUT /rewards/{id}) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Test
    void updateReward_success() {
        Reward existing = Reward.builder()
            .id(10L)
            .name("Old Name")
            .description("Old Desc")
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(20000))
            .minInvoiceAmount(BigDecimal.valueOf(100000))
            .pointsRequired(50)
            .stockQuantity(100)
            .validityDays(30)
            .status(RewardStatus.ACTIVE)
            .version(2L)
            .build();

        UpdateRewardRequestDTO request = new UpdateRewardRequestDTO(
            "New Name",
            "New Desc",
            DiscountType.PERCENT,
            BigDecimal.valueOf(15),
            BigDecimal.valueOf(150000),
            75,
            60,
            2L
        );

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(rewardRepository.existsByNameIgnoreCaseAndIdNot("New Name", 10L)).thenReturn(false);
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> {
            Reward r = invocation.getArgument(0);
            r.setVersion(3L);
            return r;
        });

        RewardResponseDTO result = rewardService.updateReward(10L, request);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.name()).isEqualTo("New Name");
        assertThat(result.description()).isEqualTo("New Desc");
        assertThat(result.discountType()).isEqualTo(DiscountType.PERCENT);
        assertThat(result.discountValue()).isEqualByComparingTo(BigDecimal.valueOf(15));
        assertThat(result.minInvoiceAmount()).isEqualByComparingTo(BigDecimal.valueOf(150000));
        assertThat(result.pointsRequired()).isEqualTo(75);
        assertThat(result.stockQuantity()).isEqualTo(100);
        assertThat(result.validityDays()).isEqualTo(60);
        assertThat(result.version()).isEqualTo(3L);

        verify(rewardRepository).saveAndFlush(existing);
    }

    @Test
    void updateReward_notFound_throwsException() {
        UpdateRewardRequestDTO request = new UpdateRewardRequestDTO(
            "New Name",
            "New Desc",
            DiscountType.PERCENT,
            BigDecimal.valueOf(15),
            BigDecimal.valueOf(150000),
            75,
            60,
            0L
        );

        when(rewardRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rewardService.updateReward(999L, request)).isInstanceOf(ResourceNotFoundException.class);

        verify(rewardRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateReward_versionConflict_throwsException() {
        Reward existing = Reward.builder().id(10L).name("Old Name").version(2L).build();

        UpdateRewardRequestDTO request = new UpdateRewardRequestDTO(
            "New Name",
            null,
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.ZERO,
            100,
            90,
            1L
        );

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> rewardService.updateReward(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });

        verify(rewardRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateReward_duplicateName_throwsConflict() {
        Reward existing = Reward.builder().id(10L).name("Old Name").version(1L).build();

        UpdateRewardRequestDTO request = new UpdateRewardRequestDTO(
            "Existing Duplicate Name",
            null,
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.ZERO,
            100,
            90,
            1L
        );

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(rewardRepository.existsByNameIgnoreCaseAndIdNot("Existing Duplicate Name", 10L)).thenReturn(true);

        assertThatThrownBy(() -> rewardService.updateReward(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });

        verify(rewardRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateReward_concurrencyFailure_throwsVersionConflict() {
        Reward existing = Reward.builder().id(10L).name("Old Name").version(1L).build();

        UpdateRewardRequestDTO request = new UpdateRewardRequestDTO(
            "New Name",
            null,
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.ZERO,
            100,
            90,
            1L
        );

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(rewardRepository.existsByNameIgnoreCaseAndIdNot("New Name", 10L)).thenReturn(false);
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenThrow(new ConcurrencyFailureException("Optimistic lock failed"));

        assertThatThrownBy(() -> rewardService.updateReward(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });
    }

    @Test
    void updateReward_dataIntegrityViolation_throwsDuplicateName() {
        Reward existing = Reward.builder().id(10L).name("Old Name").version(1L).build();

        UpdateRewardRequestDTO request = new UpdateRewardRequestDTO(
            "New Name",
            null,
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.ZERO,
            100,
            90,
            1L
        );

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(rewardRepository.existsByNameIgnoreCaseAndIdNot("New Name", 10L)).thenReturn(false);
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenThrow(
            new org.springframework.dao.DataIntegrityViolationException("Unique constraint")
        );

        assertThatThrownBy(() -> rewardService.updateReward(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }

    // â”€â”€ Update Reward Stock (10.3 PATCH /rewards/{id}/stock) â”€â”€â”€â”€â”€â”€â”€â”€

    @Test
    void updateRewardStock_positiveDelta_success_insertsAuditLog() {
        Reward reward = Reward.builder().id(10L).stockQuantity(50).version(7L).build();

        UpdateRewardStockRequestDTO request = new UpdateRewardStockRequestDTO(25, "Restock", 7L);

        UserAccount adminUser = new UserAccount();
        adminUser.setId(1L);

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> {
            Reward r = invocation.getArgument(0);
            r.setVersion(8L);
            return r;
        });

        RewardStockResponseDTO response = rewardService.updateRewardStock(10L, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.stockQuantity()).isEqualTo(75);
        assertThat(response.previousQuantity()).isEqualTo(50);
        assertThat(response.version()).isEqualTo(8L);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getAction()).isEqualTo("REWARD_STOCK_UPDATED");
        assertThat(savedLog.getEntityType()).isEqualTo("REWARD");
        assertThat(savedLog.getEntityId()).isEqualTo(10L);
        assertThat(savedLog.getOldValue()).isEqualTo("50");
        assertThat(savedLog.getNewValue()).isEqualTo("75");
        assertThat(savedLog.getReason()).isEqualTo("Restock");
        assertThat(savedLog.getActor()).isEqualTo(adminUser);
        assertThat(savedLog.getCreatedAt()).isNotNull();
    }

    @Test
    void updateRewardStock_negativeDelta_success() {
        Reward reward = Reward.builder().id(10L).stockQuantity(50).version(3L).build();

        UpdateRewardStockRequestDTO request = new UpdateRewardStockRequestDTO(-20, "Damaged stock", 3L);

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> {
            Reward r = invocation.getArgument(0);
            r.setVersion(4L);
            return r;
        });

        RewardStockResponseDTO response = rewardService.updateRewardStock(10L, request);

        assertThat(response.stockQuantity()).isEqualTo(30);
        assertThat(response.previousQuantity()).isEqualTo(50);
        assertThat(response.version()).isEqualTo(4L);

        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void updateRewardStock_notFound_throwsException() {
        UpdateRewardStockRequestDTO request = new UpdateRewardStockRequestDTO(10, "Restock", 1L);
        when(rewardRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rewardService.updateRewardStock(999L, request)).isInstanceOf(ResourceNotFoundException.class);

        verify(rewardRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateRewardStock_versionConflict_throwsException() {
        Reward reward = Reward.builder().id(10L).stockQuantity(50).version(7L).build();

        UpdateRewardStockRequestDTO request = new UpdateRewardStockRequestDTO(10, "Restock", 5L);
        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));

        assertThatThrownBy(() -> rewardService.updateRewardStock(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });

        verify(rewardRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateRewardStock_concurrencyFailure_throwsVersionConflict() {
        Reward reward = Reward.builder().id(10L).stockQuantity(50).version(7L).build();

        UpdateRewardStockRequestDTO request = new UpdateRewardStockRequestDTO(10, "Restock", 7L);
        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenThrow(new ConcurrencyFailureException("Concurrent update"));

        assertThatThrownBy(() -> rewardService.updateRewardStock(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateRewardStock_negativeStock_throwsConflict() {
        Reward reward = Reward.builder().id(10L).stockQuantity(50).version(7L).build();

        UpdateRewardStockRequestDTO request = new UpdateRewardStockRequestDTO(-60, "Write-off", 7L);
        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));

        assertThatThrownBy(() -> rewardService.updateRewardStock(10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.NEGATIVE_STOCK);
            });

        verify(rewardRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateRewardStatus_success_deactivatesRewardAndInsertsAuditLog() {
        Reward reward = Reward.builder().id(10L).name("50K Discount Voucher").status(RewardStatus.ACTIVE).build();
        UserAccount actor = UserAccount.builder().id(1L).email("admin@loyalty.com").build();

        UpdateRewardStatusRequestDTO request = new UpdateRewardStatusRequestDTO(RewardStatus.INACTIVE);

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(actor));

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));

        RewardStatusResponseDTO response = rewardService.updateRewardStatus(10L, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.status()).isEqualTo(RewardStatus.INACTIVE);

        ArgumentCaptor<Reward> rewardCaptor = ArgumentCaptor.forClass(Reward.class);
        verify(rewardRepository).saveAndFlush(rewardCaptor.capture());
        assertThat(rewardCaptor.getValue().getStatus()).isEqualTo(RewardStatus.INACTIVE);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getAction()).isEqualTo("REWARD_STATUS_UPDATED");
        assertThat(savedLog.getEntityType()).isEqualTo("REWARD");
        assertThat(savedLog.getEntityId()).isEqualTo(10L);
        assertThat(savedLog.getOldValue()).isEqualTo("ACTIVE");
        assertThat(savedLog.getNewValue()).isEqualTo("INACTIVE");
        assertThat(savedLog.getActor()).isEqualTo(actor);
        assertThat(savedLog.getCreatedAt()).isNotNull();
    }

    @Test
    void updateRewardStatus_success_activatesRewardAndInsertsAuditLog() {
        Reward reward = Reward.builder().id(10L).name("50K Discount Voucher").status(RewardStatus.INACTIVE).build();

        UpdateRewardStatusRequestDTO request = new UpdateRewardStatusRequestDTO(RewardStatus.ACTIVE);

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(rewardRepository.saveAndFlush(any(Reward.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());

        RewardStatusResponseDTO response = rewardService.updateRewardStatus(10L, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.status()).isEqualTo(RewardStatus.ACTIVE);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getAction()).isEqualTo("REWARD_STATUS_UPDATED");
        assertThat(savedLog.getEntityType()).isEqualTo("REWARD");
        assertThat(savedLog.getEntityId()).isEqualTo(10L);
        assertThat(savedLog.getOldValue()).isEqualTo("INACTIVE");
        assertThat(savedLog.getNewValue()).isEqualTo("ACTIVE");
        assertThat(savedLog.getActor()).isNull();
    }

    @Test
    void updateRewardStatus_notFound_throwsException() {
        UpdateRewardStatusRequestDTO request = new UpdateRewardStatusRequestDTO(RewardStatus.INACTIVE);
        when(rewardRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rewardService.updateRewardStatus(999L, request)).isInstanceOf(ResourceNotFoundException.class);

        verify(rewardRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void deleteReward_success_deletesAndInsertsAuditLog() {
        Reward reward = Reward.builder().id(10L).name("50K Discount Voucher").status(RewardStatus.ACTIVE).build();
        UserAccount actor = UserAccount.builder().id(1L).email("admin@loyalty.com").build();

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(voucherRepository.existsByRewardId(10L)).thenReturn(false);
        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(actor));
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));

        rewardService.deleteReward(10L);

        verify(rewardRepository).delete(reward);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getAction()).isEqualTo("REWARD_DELETED");
        assertThat(savedLog.getEntityType()).isEqualTo("REWARD");
        assertThat(savedLog.getEntityId()).isEqualTo(10L);
        assertThat(savedLog.getOldValue()).isEqualTo("50K Discount Voucher");
        assertThat(savedLog.getActor()).isEqualTo(actor);
        assertThat(savedLog.getCreatedAt()).isNotNull();
    }

    @Test
    void deleteReward_hasRedemptionHistory_throwsConflict() {
        Reward reward = Reward.builder().id(10L).name("50K Discount Voucher").status(RewardStatus.ACTIVE).build();

        when(rewardRepository.findById(10L)).thenReturn(Optional.of(reward));
        when(voucherRepository.existsByRewardId(10L)).thenReturn(true);

        assertThatThrownBy(() -> rewardService.deleteReward(10L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_REDEMPTION_HISTORY);
            });

        verify(rewardRepository, never()).delete(any(Reward.class));
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void deleteReward_notFound_throwsException() {
        when(rewardRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rewardService.deleteReward(999L)).isInstanceOf(ResourceNotFoundException.class);

        verify(voucherRepository, never()).existsByRewardId(any());
        verify(rewardRepository, never()).delete(any(Reward.class));
        verifyNoInteractions(auditLogRepository);
    }
}
