package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.persistence.LockModeType;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierStatusResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class MembershipTierServiceTest {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    private MembershipTierRepository membershipTierRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TierHistoryRepository tierHistoryRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private MembershipTierService membershipTierService;

    private Member member;
    private MembershipTier currentTier;
    private Instant now;

    @BeforeEach
    void setUp() {
        currentTier = new MembershipTier();
        currentTier.setId(1L);
        currentTier.setName("Bronze");
        currentTier.setRankOrder(1);
        currentTier.setThreshold(BigDecimal.ZERO);
        currentTier.setPointMultiplier(BigDecimal.valueOf(1.0));
        currentTier.setBenefits("Bronze benefits");
        currentTier.setEvaluationMonths(12);

        member = new Member();
        member.setId(10L);
        member.setTier(currentTier);

        now = Instant.parse("2026-11-08T10:00:00Z");
    }

    @Test
    void getAllMembershipTiers_success_returnsOrderedTiersWithMemberCount() {
        MembershipTier silver = new MembershipTier();
        silver.setId(1L);
        silver.setName("Silver");
        silver.setRankOrder(1);
        silver.setThreshold(BigDecimal.ZERO);
        silver.setPointMultiplier(BigDecimal.valueOf(1.0));
        silver.setEvaluationMonths(12);
        silver.setBenefits("Basic rewards access");
        silver.setIsActive(true);
        silver.setVersion(2L);

        MembershipTier gold = new MembershipTier();
        gold.setId(2L);
        gold.setName("Gold");
        gold.setRankOrder(2);
        gold.setThreshold(BigDecimal.valueOf(5000000));
        gold.setPointMultiplier(BigDecimal.valueOf(1.5));
        gold.setEvaluationMonths(12);
        gold.setBenefits("Free shipping, priority support, 1.5x points");
        gold.setIsActive(true);
        gold.setVersion(4L);

        when(membershipTierRepository.findAllByOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));
        when(memberRepository.countByTierId(1L)).thenReturn(1250L);
        when(memberRepository.countByTierId(2L)).thenReturn(340L);

        DataResponseDTO<MembershipTierResponseDTO> response = membershipTierService.getAllMembershipTiers();

        assertThat(response).isNotNull();
        assertThat(response.data()).hasSize(2);

        MembershipTierResponseDTO silverDto = response.data().get(0);
        assertThat(silverDto.id()).isEqualTo(1L);
        assertThat(silverDto.name()).isEqualTo("Silver");
        assertThat(silverDto.rankOrder()).isEqualTo(1);
        assertThat(silverDto.threshold()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(silverDto.pointMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.0));
        assertThat(silverDto.evaluationMonths()).isEqualTo(12);
        assertThat(silverDto.benefits()).isEqualTo("Basic rewards access");
        assertThat(silverDto.isActive()).isTrue();
        assertThat(silverDto.memberCount()).isEqualTo(1250L);
        assertThat(silverDto.version()).isEqualTo(2L);

        MembershipTierResponseDTO goldDto = response.data().get(1);
        assertThat(goldDto.id()).isEqualTo(2L);
        assertThat(goldDto.name()).isEqualTo("Gold");
        assertThat(goldDto.rankOrder()).isEqualTo(2);
        assertThat(goldDto.threshold()).isEqualByComparingTo(BigDecimal.valueOf(5000000));
        assertThat(goldDto.pointMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.5));
        assertThat(goldDto.evaluationMonths()).isEqualTo(12);
        assertThat(goldDto.benefits()).isEqualTo("Free shipping, priority support, 1.5x points");
        assertThat(goldDto.isActive()).isTrue();
        assertThat(goldDto.memberCount()).isEqualTo(340L);
        assertThat(goldDto.version()).isEqualTo(4L);

        verify(membershipTierRepository).findAllByOrderByRankOrderAsc();
        verify(memberRepository).countByTierId(1L);
        verify(memberRepository).countByTierId(2L);
    }

    @Test
    void getAllMembershipTiers_empty_returnsEmptyDataList() {
        when(membershipTierRepository.findAllByOrderByRankOrderAsc()).thenReturn(List.of());

        DataResponseDTO<MembershipTierResponseDTO> response = membershipTierService.getAllMembershipTiers();

        assertThat(response).isNotNull();
        assertThat(response.data()).isEmpty();

        verify(membershipTierRepository).findAllByOrderByRankOrderAsc();
        verifyNoInteractions(memberRepository);
    }

    @Test
    void createMembershipTier_withOmittedRankOrder_derivesRankOrderAndInsertsTier() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .build();

        MembershipTier diamond = MembershipTier.builder()
            .id(3L)
            .name("Diamond")
            .rankOrder(3)
            .threshold(BigDecimal.valueOf(50000000))
            .pointMultiplier(BigDecimal.valueOf(2.0))
            .evaluationMonths(12)
            .benefits("Diamond benefits")
            .isActive(true)
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Platinum")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold, diamond));

        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(invocation -> {
            MembershipTier tier = invocation.getArgument(0);
            if (tier.getId() == null) {
                tier.setId(4L);
                tier.setVersion(0L);
            }
            return tier;
        });

        UserAccount adminAccount = new UserAccount();
        adminAccount.setId(99L);
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(adminAccount));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
                "Platinum",
                BigDecimal.valueOf(25000000),
                BigDecimal.valueOf(1.8),
                12,
                "Platinum exclusive access",
                null
            );

            MembershipTierResponseDTO result = membershipTierService.createMembershipTier(request);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(4L);
            assertThat(result.name()).isEqualTo("Platinum");
            assertThat(result.rankOrder()).isEqualTo(3);
            assertThat(result.threshold()).isEqualByComparingTo(BigDecimal.valueOf(25000000));
            assertThat(result.pointMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.8));
            assertThat(result.memberCount()).isEqualTo(0L);
            assertThat(result.isActive()).isTrue();

            assertThat(diamond.getRankOrder()).isEqualTo(4);
            verify(membershipTierRepository).saveAndFlush(diamond);

            ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(auditCaptor.capture());
            AuditLog auditLog = auditCaptor.getValue();
            assertThat(auditLog.getAction()).isEqualTo("TIER_CREATED");
            assertThat(auditLog.getEntityType()).isEqualTo("MEMBERSHIP_TIER");
            assertThat(auditLog.getEntityId()).isEqualTo(4L);
            assertThat(auditLog.getNewValue()).isEqualTo("Platinum");
            assertThat(auditLog.getActor()).isEqualTo(adminAccount);
        }
    }

    @Test
    void createMembershipTier_withHighestThreshold_appendsToEnd() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Diamond")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));

        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(invocation -> {
            MembershipTier tier = invocation.getArgument(0);
            if (tier.getId() == null) {
                tier.setId(5L);
            }
            return tier;
        });

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Diamond",
            BigDecimal.valueOf(50000000),
            BigDecimal.valueOf(2.0),
            12,
            "Diamond perks",
            null
        );

        MembershipTierResponseDTO result = membershipTierService.createMembershipTier(request);

        assertThat(result.rankOrder()).isEqualTo(3);
        assertThat(result.name()).isEqualTo("Diamond");
        verify(membershipTierRepository, times(1)).saveAndFlush(any(MembershipTier.class));
    }

    @Test
    void createMembershipTier_withExplicitRankOrder_shiftsDescending() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .build();

        MembershipTier diamond = MembershipTier.builder()
            .id(3L)
            .name("Diamond")
            .rankOrder(3)
            .threshold(BigDecimal.valueOf(50000000))
            .pointMultiplier(BigDecimal.valueOf(2.0))
            .evaluationMonths(12)
            .benefits("Diamond benefits")
            .isActive(true)
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Bronze Plus")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold, diamond));

        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(invocation -> {
            MembershipTier tier = invocation.getArgument(0);
            if (tier.getId() == null) {
                tier.setId(6L);
            }
            return tier;
        });

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Bronze Plus",
            BigDecimal.valueOf(5000000),
            BigDecimal.valueOf(1.2),
            12,
            "Bronze Plus benefits",
            2
        );

        MembershipTierResponseDTO result = membershipTierService.createMembershipTier(request);

        assertThat(result.rankOrder()).isEqualTo(2);

        InOrder inOrder = inOrder(membershipTierRepository);
        inOrder.verify(membershipTierRepository).saveAndFlush(diamond);
        inOrder.verify(membershipTierRepository).saveAndFlush(gold);
        inOrder.verify(membershipTierRepository).saveAndFlush(argThat(t -> t.getName().equals("Bronze Plus")));

        assertThat(diamond.getRankOrder()).isEqualTo(4);
        assertThat(gold.getRankOrder()).isEqualTo(3);
    }

    @Test
    void createMembershipTier_duplicateName_throwsConflict() {
        when(membershipTierRepository.existsByNameIgnoreCase("Gold")).thenReturn(true);

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Gold",
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            12,
            "Perks",
            null
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }

    @Test
    void createMembershipTier_thresholdZero_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Free")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver));

        CreateMembershipTierRequestDTO zeroThreshold = new CreateMembershipTierRequestDTO(
            "Free",
            BigDecimal.ZERO,
            BigDecimal.valueOf(1.0),
            12,
            "Perks",
            null
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(zeroThreshold))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void createMembershipTier_duplicateThreshold_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Special")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Special",
            BigDecimal.valueOf(10000000),
            BigDecimal.valueOf(1.6),
            12,
            "Perks",
            null
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void createMembershipTier_thresholdNotStrictlyIncreasing_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Invalid Order")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Invalid Order",
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.2),
            12,
            "Perks",
            2
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void createMembershipTier_multiplierDecreasing_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Invalid Multiplier")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Invalid Multiplier",
            BigDecimal.valueOf(20000000),
            BigDecimal.valueOf(1.2),
            12,
            "Perks",
            null
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void createMembershipTier_rankOrderOne_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Displace Silver")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver));

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Displace Silver",
            BigDecimal.valueOf(5000000),
            BigDecimal.valueOf(1.2),
            12,
            "Perks",
            1
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void createMembershipTier_rankOrderTooLarge_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .build();

        when(membershipTierRepository.existsByNameIgnoreCase("Too Far")).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver));

        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Too Far",
            BigDecimal.valueOf(5000000),
            BigDecimal.valueOf(1.2),
            12,
            "Perks",
            5
        );

        assertThatThrownBy(() -> membershipTierService.createMembershipTier(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void getCustomerTierProgress_success_onTrack() {
        Long memberId = 10L;

        MembershipTier goldTier = new MembershipTier();
        goldTier.setId(2L);
        goldTier.setName("Gold");
        goldTier.setRankOrder(2);
        goldTier.setThreshold(BigDecimal.valueOf(5000000));
        goldTier.setPointMultiplier(BigDecimal.valueOf(1.5));
        goldTier.setBenefits("Free shipping, priority support, 1.5x points");
        goldTier.setEvaluationMonths(12);

        member.setTier(goldTier);

        MembershipTier diamondTier = new MembershipTier();
        diamondTier.setId(3L);
        diamondTier.setName("Diamond");
        diamondTier.setRankOrder(3);
        diamondTier.setThreshold(BigDecimal.valueOf(15000000));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            when(memberRepository.findWithRelationshipsById(memberId)).thenReturn(Optional.of(member));
            when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(memberId), any(Instant.class))).thenReturn(
                BigDecimal.valueOf(7500000)
            );
            when(membershipTierRepository.findNextActiveTier(2)).thenReturn(Optional.of(diamondTier));

            CustomerTierResponseDTO result = membershipTierService.getCustomerTierProgress();

            assertThat(result).isNotNull();
            assertThat(result.downgradeWarning()).isFalse();

            assertThat(result.tier().id()).isEqualTo(2L);
            assertThat(result.tier().name()).isEqualTo("Gold");
            assertThat(result.tier().rankOrder()).isEqualTo(2);
            assertThat(result.tier().pointMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.5));
            assertThat(result.tier().benefits()).isEqualTo("Free shipping, priority support, 1.5x points");

            assertThat(result.progress().currentSpending()).isEqualByComparingTo(BigDecimal.valueOf(7500000));
            assertThat(result.progress().nextTierName()).isEqualTo("Diamond");
            assertThat(result.progress().nextTierThreshold()).isEqualByComparingTo(BigDecimal.valueOf(15000000));
            assertThat(result.progress().evaluationPeriodMonths()).isEqualTo(12);
        }
    }

    @Test
    void getCustomerTierProgress_success_downgradeWarning() {
        Long memberId = 10L;

        MembershipTier goldTier = new MembershipTier();
        goldTier.setId(2L);
        goldTier.setName("Gold");
        goldTier.setRankOrder(2);
        goldTier.setThreshold(BigDecimal.valueOf(5000000));
        goldTier.setPointMultiplier(BigDecimal.valueOf(1.5));
        goldTier.setBenefits("Free shipping, priority support, 1.5x points");
        goldTier.setEvaluationMonths(12);

        member.setTier(goldTier);

        MembershipTier diamondTier = new MembershipTier();
        diamondTier.setId(3L);
        diamondTier.setName("Diamond");
        diamondTier.setRankOrder(3);
        diamondTier.setThreshold(BigDecimal.valueOf(15000000));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            when(memberRepository.findWithRelationshipsById(memberId)).thenReturn(Optional.of(member));
            when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(memberId), any(Instant.class))).thenReturn(
                BigDecimal.valueOf(3000000)
            );
            when(membershipTierRepository.findNextActiveTier(2)).thenReturn(Optional.of(diamondTier));

            CustomerTierResponseDTO result = membershipTierService.getCustomerTierProgress();

            assertThat(result).isNotNull();
            assertThat(result.downgradeWarning()).isTrue();
            assertThat(result.progress().currentSpending()).isEqualByComparingTo(BigDecimal.valueOf(3000000));
        }
    }

    @Test
    void getCustomerTierProgress_success_topTier_nullNextTier() {
        Long memberId = 10L;

        MembershipTier diamondTier = new MembershipTier();
        diamondTier.setId(3L);
        diamondTier.setName("Diamond");
        diamondTier.setRankOrder(3);
        diamondTier.setThreshold(BigDecimal.valueOf(15000000));
        diamondTier.setPointMultiplier(BigDecimal.valueOf(2.0));
        diamondTier.setBenefits("VIP exclusive");
        diamondTier.setEvaluationMonths(12);

        member.setTier(diamondTier);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            when(memberRepository.findWithRelationshipsById(memberId)).thenReturn(Optional.of(member));
            when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(memberId), any(Instant.class))).thenReturn(
                BigDecimal.valueOf(25000000)
            );
            when(membershipTierRepository.findNextActiveTier(3)).thenReturn(Optional.empty());

            CustomerTierResponseDTO result = membershipTierService.getCustomerTierProgress();

            assertThat(result).isNotNull();
            assertThat(result.downgradeWarning()).isFalse();
            assertThat(result.tier().name()).isEqualTo("Diamond");
            assertThat(result.progress().nextTierName()).isNull();
            assertThat(result.progress().nextTierThreshold()).isNull();
        }
    }

    @Test
    void getCustomerTierProgress_unauthorized_whenNoMemberClaim() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> membershipTierService.getCustomerTierProgress())
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
                });
        }
    }

    @Test
    void getCustomerTierProgress_memberNotFound() {
        Long memberId = 999L;
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));
            when(memberRepository.findWithRelationshipsById(memberId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> membershipTierService.getCustomerTierProgress()).isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Test
    void evaluateTierUpgrade_whenEligibleForHigherTier_shouldUpgradeAndRecordHistory() {
        BigDecimal totalSpent = BigDecimal.valueOf(5000000);
        Instant expectedStart = now.atZone(BUSINESS_ZONE).minusMonths(12).toInstant();

        MembershipTier goldTier = new MembershipTier();
        goldTier.setId(2L);
        goldTier.setName("Gold");
        goldTier.setRankOrder(2);
        goldTier.setEvaluationMonths(12);

        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(member.getId(), expectedStart)).thenReturn(totalSpent);
        when(membershipTierRepository.findMostQualifiedTier(totalSpent)).thenReturn(Optional.of(goldTier));

        String newTierName = membershipTierService.evaluateTierUpgrade(member, currentTier, now);

        assertThat(newTierName).isEqualTo("Gold");
        assertThat(member.getTier()).isEqualTo(goldTier);
        assertThat(member.getTierChangedAt()).isEqualTo(now);

        verify(memberRepository).save(member);

        ArgumentCaptor<TierHistory> historyCaptor = ArgumentCaptor.forClass(TierHistory.class);
        verify(tierHistoryRepository).save(historyCaptor.capture());

        TierHistory history = historyCaptor.getValue();
        assertThat(history.getReason()).isEqualTo(TierChangeReason.UPGRADE);
        assertThat(history.getPeriodSpending()).isEqualTo(totalSpent);
        assertThat(history.getChangedAt()).isEqualTo(now);
        assertThat(history.getMember()).isEqualTo(member);
        assertThat(history.getFromTier()).isEqualTo(currentTier);
        assertThat(history.getToTier()).isEqualTo(goldTier);
    }

    @Test
    void evaluateTierUpgrade_whenNoQualifiedTierFound_shouldReturnNull() {
        BigDecimal totalSpent = BigDecimal.valueOf(100000);
        Instant expectedStart = now.atZone(BUSINESS_ZONE).minusMonths(12).toInstant();

        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(member.getId(), expectedStart)).thenReturn(totalSpent);
        when(membershipTierRepository.findMostQualifiedTier(totalSpent)).thenReturn(Optional.empty());

        String newTierName = membershipTierService.evaluateTierUpgrade(member, currentTier, now);

        assertThat(newTierName).isNull();
        assertThat(member.getTier()).isEqualTo(currentTier);
        verify(memberRepository, never()).save(any());
        verify(tierHistoryRepository, never()).save(any());
    }

    @Test
    void evaluateTierUpgrade_whenQualifiedTierHasSameOrLowerRank_shouldReturnNull() {
        BigDecimal totalSpent = BigDecimal.valueOf(100000);
        Instant expectedStart = now.atZone(BUSINESS_ZONE).minusMonths(12).toInstant();

        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(member.getId(), expectedStart)).thenReturn(totalSpent);
        when(membershipTierRepository.findMostQualifiedTier(totalSpent)).thenReturn(Optional.of(currentTier));

        String newTierName = membershipTierService.evaluateTierUpgrade(member, currentTier, now);

        assertThat(newTierName).isNull();
        assertThat(member.getTier()).isEqualTo(currentTier);
        verify(memberRepository, never()).save(any());
        verify(tierHistoryRepository, never()).save(any());
    }

    @Test
    void evaluateTierUpgrade_whenTotalPeriodMoneyIsNull_shouldUseZero() {
        Instant expectedStart = now.atZone(BUSINESS_ZONE).minusMonths(12).toInstant();

        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(member.getId(), expectedStart)).thenReturn(null);
        when(membershipTierRepository.findMostQualifiedTier(BigDecimal.ZERO)).thenReturn(Optional.empty());

        String newTierName = membershipTierService.evaluateTierUpgrade(member, currentTier, now);

        assertThat(newTierName).isNull();
        verify(membershipTierRepository).findMostQualifiedTier(BigDecimal.ZERO);
        verify(memberRepository, never()).save(any());
        verify(tierHistoryRepository, never()).save(any());
    }

    // ──────────────────────────────────────────────────────────────
    // END-OF-DAY TIER EVALUATION TESTS
    // ──────────────────────────────────────────────────────────────

    private MembershipTier buildTier(Long id, String name, int rankOrder, long threshold, boolean isActive) {
        return MembershipTier.builder()
            .id(id)
            .name(name)
            .rankOrder(rankOrder)
            .threshold(BigDecimal.valueOf(threshold))
            .pointMultiplier(BigDecimal.ONE)
            .evaluationMonths(12)
            .isActive(isActive)
            .version(1L)
            .build();
    }

    @Test
    void evaluateMemberTier_spendingBelowCurrentThreshold_downgradesAndRecordsHistory() {
        MembershipTier silver = buildTier(1L, "Silver", 1, 0, true);
        MembershipTier gold = buildTier(2L, "Gold", 2, 5000000, true);
        Member goldMember = Member.builder().id(10L).tier(gold).build();
        BigDecimal spending = BigDecimal.valueOf(1000000);
        Instant expectedStart = now.atZone(BUSINESS_ZONE).minusMonths(12).toInstant();

        when(memberRepository.findForUpdateById(10L)).thenReturn(Optional.of(goldMember));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(10L, expectedStart)).thenReturn(spending);
        when(membershipTierRepository.findMostQualifiedTier(spending)).thenReturn(Optional.of(silver));

        TierChangeReason reason = membershipTierService.evaluateMemberTier(10L, now);

        assertThat(reason).isEqualTo(TierChangeReason.DOWNGRADE);
        assertThat(goldMember.getTier()).isEqualTo(silver);
        assertThat(goldMember.getTierChangedAt()).isEqualTo(now);
        verify(memberRepository).save(goldMember);

        ArgumentCaptor<TierHistory> historyCaptor = ArgumentCaptor.forClass(TierHistory.class);
        verify(tierHistoryRepository).save(historyCaptor.capture());
        TierHistory history = historyCaptor.getValue();
        assertThat(history.getReason()).isEqualTo(TierChangeReason.DOWNGRADE);
        assertThat(history.getPeriodSpending()).isEqualTo(spending);
        assertThat(history.getChangedAt()).isEqualTo(now);
        assertThat(history.getMember()).isEqualTo(goldMember);
        assertThat(history.getFromTier()).isEqualTo(gold);
        assertThat(history.getToTier()).isEqualTo(silver);
    }

    @Test
    void evaluateMemberTier_thresholdLoweredQualifiesHigherTier_recordsReevaluation() {
        MembershipTier silver = buildTier(1L, "Silver", 1, 0, true);
        MembershipTier gold = buildTier(2L, "Gold", 2, 3000000, true);
        Member silverMember = Member.builder().id(10L).tier(silver).build();
        BigDecimal spending = BigDecimal.valueOf(4000000);

        when(memberRepository.findForUpdateById(10L)).thenReturn(Optional.of(silverMember));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(10L), any(Instant.class))).thenReturn(spending);
        when(membershipTierRepository.findMostQualifiedTier(spending)).thenReturn(Optional.of(gold));

        TierChangeReason reason = membershipTierService.evaluateMemberTier(10L, now);

        assertThat(reason).isEqualTo(TierChangeReason.REEVALUATION);
        assertThat(silverMember.getTier()).isEqualTo(gold);

        ArgumentCaptor<TierHistory> historyCaptor = ArgumentCaptor.forClass(TierHistory.class);
        verify(tierHistoryRepository).save(historyCaptor.capture());
        assertThat(historyCaptor.getValue().getReason()).isEqualTo(TierChangeReason.REEVALUATION);
        assertThat(historyCaptor.getValue().getFromTier()).isEqualTo(silver);
        assertThat(historyCaptor.getValue().getToTier()).isEqualTo(gold);
    }

    @Test
    void evaluateMemberTier_currentTierDeactivated_movesToLowerTierAsReevaluation() {
        MembershipTier silver = buildTier(1L, "Silver", 1, 0, true);
        MembershipTier gold = buildTier(2L, "Gold", 2, 5000000, false);
        Member goldMember = Member.builder().id(10L).tier(gold).build();
        BigDecimal spending = BigDecimal.valueOf(6000000);

        when(memberRepository.findForUpdateById(10L)).thenReturn(Optional.of(goldMember));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(10L), any(Instant.class))).thenReturn(spending);
        when(membershipTierRepository.findMostQualifiedTier(spending)).thenReturn(Optional.of(silver));

        TierChangeReason reason = membershipTierService.evaluateMemberTier(10L, now);

        assertThat(reason).isEqualTo(TierChangeReason.REEVALUATION);
        assertThat(goldMember.getTier()).isEqualTo(silver);
        verify(tierHistoryRepository).save(any(TierHistory.class));
    }

    @Test
    void evaluateMemberTier_qualifiedTierUnchanged_isNoOp() {
        MembershipTier gold = buildTier(2L, "Gold", 2, 5000000, true);
        Member goldMember = Member.builder().id(10L).tier(gold).build();
        BigDecimal spending = BigDecimal.valueOf(7000000);

        when(memberRepository.findForUpdateById(10L)).thenReturn(Optional.of(goldMember));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(10L), any(Instant.class))).thenReturn(spending);
        when(membershipTierRepository.findMostQualifiedTier(spending)).thenReturn(Optional.of(gold));

        TierChangeReason reason = membershipTierService.evaluateMemberTier(10L, now);

        assertThat(reason).isNull();
        assertThat(goldMember.getTier()).isEqualTo(gold);
        assertThat(goldMember.getTierChangedAt()).isNull();
        verify(memberRepository, never()).save(any());
        verify(tierHistoryRepository, never()).save(any());
    }

    @Test
    void evaluateMemberTier_nullSpending_treatedAsZero() {
        MembershipTier silver = buildTier(1L, "Silver", 1, 0, true);
        MembershipTier gold = buildTier(2L, "Gold", 2, 5000000, true);
        Member goldMember = Member.builder().id(10L).tier(gold).build();

        when(memberRepository.findForUpdateById(10L)).thenReturn(Optional.of(goldMember));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(10L), any(Instant.class))).thenReturn(null);
        when(membershipTierRepository.findMostQualifiedTier(BigDecimal.ZERO)).thenReturn(Optional.of(silver));

        TierChangeReason reason = membershipTierService.evaluateMemberTier(10L, now);

        assertThat(reason).isEqualTo(TierChangeReason.DOWNGRADE);
        verify(membershipTierRepository).findMostQualifiedTier(BigDecimal.ZERO);
    }

    @Test
    void evaluateMemberTier_noQualifiedTier_keepsCurrentTier() {
        MembershipTier gold = buildTier(2L, "Gold", 2, 5000000, true);
        Member goldMember = Member.builder().id(10L).tier(gold).build();

        when(memberRepository.findForUpdateById(10L)).thenReturn(Optional.of(goldMember));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(10L), any(Instant.class))).thenReturn(BigDecimal.ZERO);
        when(membershipTierRepository.findMostQualifiedTier(BigDecimal.ZERO)).thenReturn(Optional.empty());

        TierChangeReason reason = membershipTierService.evaluateMemberTier(10L, now);

        assertThat(reason).isNull();
        assertThat(goldMember.getTier()).isEqualTo(gold);
        verify(memberRepository, never()).save(any());
        verify(tierHistoryRepository, never()).save(any());
    }

    @Test
    void evaluateMemberTier_memberNotFound_returnsNull() {
        when(memberRepository.findForUpdateById(999L)).thenReturn(Optional.empty());

        TierChangeReason reason = membershipTierService.evaluateMemberTier(999L, now);

        assertThat(reason).isNull();
        verifyNoInteractions(invoiceRepository, tierHistoryRepository);
    }

    @Test
    void updateMembershipTier_notFound_throwsResourceNotFound() {
        when(membershipTierRepository.findById(999L)).thenReturn(Optional.empty());

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(10000000),
            BigDecimal.valueOf(1.5),
            "Updated benefits",
            1L,
            false
        );

        assertThatThrownBy(() -> membershipTierService.updateMembershipTier(999L, request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateMembershipTier_versionConflict_throwsConflict() {
        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .version(5L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(12000000),
            BigDecimal.valueOf(1.6),
            "Updated Gold benefits",
            4L,
            true
        );

        assertThatThrownBy(() -> membershipTierService.updateMembershipTier(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });
    }

    @Test
    void updateMembershipTier_baseTierNonZeroThreshold_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(1L)).thenReturn(Optional.of(silver));
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver));

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(1000000),
            BigDecimal.valueOf(1.0),
            "Silver benefits",
            1L,
            true
        );

        assertThatThrownBy(() -> membershipTierService.updateMembershipTier(1L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void updateMembershipTier_invalidThresholdOrder_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier diamond = MembershipTier.builder()
            .id(3L)
            .name("Diamond")
            .rankOrder(3)
            .threshold(BigDecimal.valueOf(30000000))
            .pointMultiplier(BigDecimal.valueOf(2.0))
            .evaluationMonths(12)
            .benefits("Diamond")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold, diamond));

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(35000000),
            BigDecimal.valueOf(1.5),
            "Gold",
            1L,
            true
        );

        assertThatThrownBy(() -> membershipTierService.updateMembershipTier(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void updateMembershipTier_invalidMultiplierOrder_throwsBadRequest() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.2))
            .evaluationMonths(12)
            .benefits("Silver")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(10000000),
            BigDecimal.valueOf(1.0),
            "Gold",
            1L,
            true
        );

        assertThatThrownBy(() -> membershipTierService.updateMembershipTier(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void updateMembershipTier_affectedMembersWithoutConfirm_throws409ConfirmationRequiredWithCount() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .isActive(true)
            .version(2L)
            .build();

        Member m1 = Member.builder().id(101L).tier(gold).build();
        Member m2 = Member.builder().id(102L).tier(gold).build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));
        when(memberRepository.findAllWithRelationshipsBy()).thenReturn(List.of(m1, m2));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(101L), any(Instant.class))).thenReturn(BigDecimal.valueOf(12000000));
        when(invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(eq(102L), any(Instant.class))).thenReturn(BigDecimal.valueOf(20000000));

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.5),
            "Gold updated",
            2L,
            false
        );

        assertThatThrownBy(() -> membershipTierService.updateMembershipTier(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.CONFIRMATION_REQUIRED);
                assertThat(rse.getBody().getProperties()).containsEntry("affectedCount", 1L);
            });

        verify(membershipTierRepository, never()).saveAndFlush(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void updateMembershipTier_affectedMembersWithBodyConfirmTrue_savesAndLogsAudit() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold old benefits")
            .isActive(true)
            .version(2L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));
        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(invocation -> {
            MembershipTier saved = invocation.getArgument(0);
            saved.setVersion(3L);
            return saved;
        });
        when(memberRepository.countByTierId(2L)).thenReturn(45L);

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.8),
            "Gold new benefits",
            2L,
            true
        );

        MembershipTierResponseDTO result = membershipTierService.updateMembershipTier(2L, request);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(2L);
        assertThat(result.threshold()).isEqualByComparingTo(BigDecimal.valueOf(15000000));
        assertThat(result.pointMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.8));
        assertThat(result.benefits()).isEqualTo("Gold new benefits");
        assertThat(result.memberCount()).isEqualTo(45L);
        assertThat(result.version()).isEqualTo(3L);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog audit = auditCaptor.getValue();
        assertThat(audit.getAction()).isEqualTo("TIER_UPDATED");
        assertThat(audit.getEntityType()).isEqualTo("MEMBERSHIP_TIER");
        assertThat(audit.getEntityId()).isEqualTo(2L);
        assertThat(audit.getOldValue()).contains("Gold old benefits");
        assertThat(audit.getNewValue()).contains("Gold new benefits");
    }

    @Test
    void updateMembershipTier_zeroAffectedMembersWithoutConfirm_succeeds() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(10000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(silver, gold));
        when(memberRepository.findAllWithRelationshipsBy()).thenReturn(List.of());
        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.countByTierId(2L)).thenReturn(0L);

        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(12000000),
            BigDecimal.valueOf(1.6),
            "Gold updated",
            1L,
            null
        );

        MembershipTierResponseDTO result = membershipTierService.updateMembershipTier(2L, request);

        assertThat(result).isNotNull();
        assertThat(result.threshold()).isEqualByComparingTo(BigDecimal.valueOf(12000000));
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    // ──────────────────────────────────────────────────────────────
    // UPDATE MEMBERSHIP TIER STATUS TESTS
    // ──────────────────────────────────────────────────────────────

    @Test
    void updateMembershipTierStatus_success_deactivateTier() {
        MembershipTier gold = MembershipTier.builder()
            .id(3L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(5000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(3L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(false);
        MembershipTierStatusResponseDTO response = membershipTierService.updateMembershipTierStatus(3L, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.isActive()).isFalse();

        ArgumentCaptor<MembershipTier> tierCaptor = ArgumentCaptor.forClass(MembershipTier.class);
        verify(membershipTierRepository).saveAndFlush(tierCaptor.capture());
        assertThat(tierCaptor.getValue().getIsActive()).isFalse();

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog audit = auditCaptor.getValue();
        assertThat(audit.getAction()).isEqualTo("TIER_STATUS_UPDATED");
        assertThat(audit.getEntityType()).isEqualTo("MEMBERSHIP_TIER");
        assertThat(audit.getEntityId()).isEqualTo(3L);
        assertThat(audit.getOldValue()).isEqualTo("true");
        assertThat(audit.getNewValue()).isEqualTo("false");
    }

    @Test
    void updateMembershipTierStatus_success_activateTier() {
        MembershipTier gold = MembershipTier.builder()
            .id(3L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(5000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(false)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(3L)).thenReturn(Optional.of(gold));
        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(true);
        MembershipTierStatusResponseDTO response = membershipTierService.updateMembershipTierStatus(3L, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.isActive()).isTrue();

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog audit = auditCaptor.getValue();
        assertThat(audit.getAction()).isEqualTo("TIER_STATUS_UPDATED");
        assertThat(audit.getOldValue()).isEqualTo("false");
        assertThat(audit.getNewValue()).isEqualTo("true");
    }

    @Test
    void updateMembershipTierStatus_baseTierDeactivation_throwsConflict() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(1L)).thenReturn(Optional.of(silver));

        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(false);

        assertThatThrownBy(() -> membershipTierService.updateMembershipTierStatus(1L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.IS_BASE_TIER);
            });

        verify(membershipTierRepository, never()).saveAndFlush(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void updateMembershipTierStatus_baseTierActivation_success() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(1L)).thenReturn(Optional.of(silver));
        when(membershipTierRepository.saveAndFlush(any(MembershipTier.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(true);
        MembershipTierStatusResponseDTO response = membershipTierService.updateMembershipTierStatus(1L, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.isActive()).isTrue();
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void updateMembershipTierStatus_notFound_throwsException() {
        when(membershipTierRepository.findById(999L)).thenReturn(Optional.empty());

        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(false);

        assertThatThrownBy(() -> membershipTierService.updateMembershipTierStatus(999L, request)).isInstanceOf(
            ResourceNotFoundException.class
        );

        verify(membershipTierRepository, never()).saveAndFlush(any());
        verify(auditLogRepository, never()).save(any());
    }

    // ──────────────────────────────────────────────────────────────
    // DELETE MEMBERSHIP TIER TESTS
    // ──────────────────────────────────────────────────────────────

    @Test
    void deleteMembershipTier_success_withSubsequentTiersRenumbered() {
        MembershipTier platinum = MembershipTier.builder()
            .id(3L)
            .name("Platinum")
            .rankOrder(3)
            .threshold(BigDecimal.valueOf(15000000))
            .pointMultiplier(BigDecimal.valueOf(2.0))
            .evaluationMonths(12)
            .benefits("Platinum benefits")
            .isActive(true)
            .version(1L)
            .build();

        MembershipTier diamond = MembershipTier.builder()
            .id(4L)
            .name("Diamond")
            .rankOrder(4)
            .threshold(BigDecimal.valueOf(30000000))
            .pointMultiplier(BigDecimal.valueOf(2.5))
            .evaluationMonths(12)
            .benefits("Diamond benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(3L)).thenReturn(Optional.of(platinum));
        when(memberRepository.existsByTierId(3L)).thenReturn(false);
        when(tierHistoryRepository.existsByFromTierIdOrToTierId(3L, 3L)).thenReturn(false);
        when(membershipTierRepository.findAllForUpdateOrderByRankOrderAsc()).thenReturn(List.of(diamond));

        membershipTierService.deleteMembershipTier(3L);

        verify(membershipTierRepository).delete(platinum);
        verify(membershipTierRepository).flush();
        verify(membershipTierRepository).saveAndFlush(diamond);
        assertThat(diamond.getRankOrder()).isEqualTo(3);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog audit = auditCaptor.getValue();
        assertThat(audit.getAction()).isEqualTo("TIER_DELETED");
        assertThat(audit.getEntityType()).isEqualTo("MEMBERSHIP_TIER");
        assertThat(audit.getEntityId()).isEqualTo(3L);
        assertThat(audit.getOldValue()).isEqualTo("Platinum");
    }

    @Test
    void deleteMembershipTier_baseTier_throwsConflict() {
        MembershipTier silver = MembershipTier.builder()
            .id(1L)
            .name("Silver")
            .rankOrder(1)
            .threshold(BigDecimal.ZERO)
            .pointMultiplier(BigDecimal.valueOf(1.0))
            .evaluationMonths(12)
            .benefits("Silver benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(1L)).thenReturn(Optional.of(silver));

        assertThatThrownBy(() -> membershipTierService.deleteMembershipTier(1L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.IS_BASE_TIER);
            });

        verify(membershipTierRepository, never()).delete(any(MembershipTier.class));
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void deleteMembershipTier_hasAssignedMembers_throwsConflict() {
        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(5000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(memberRepository.existsByTierId(2L)).thenReturn(true);

        assertThatThrownBy(() -> membershipTierService.deleteMembershipTier(2L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_MEMBERS);
            });

        verify(membershipTierRepository, never()).delete(any(MembershipTier.class));
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void deleteMembershipTier_hasTierHistory_throwsConflict() {
        MembershipTier gold = MembershipTier.builder()
            .id(2L)
            .name("Gold")
            .rankOrder(2)
            .threshold(BigDecimal.valueOf(5000000))
            .pointMultiplier(BigDecimal.valueOf(1.5))
            .evaluationMonths(12)
            .benefits("Gold benefits")
            .isActive(true)
            .version(1L)
            .build();

        when(membershipTierRepository.findById(2L)).thenReturn(Optional.of(gold));
        when(memberRepository.existsByTierId(2L)).thenReturn(false);
        when(tierHistoryRepository.existsByFromTierIdOrToTierId(2L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> membershipTierService.deleteMembershipTier(2L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_MEMBERS);
            });

        verify(membershipTierRepository, never()).delete(any(MembershipTier.class));
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void deleteMembershipTier_notFound_throwsException() {
        when(membershipTierRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> membershipTierService.deleteMembershipTier(999L)).isInstanceOf(ResourceNotFoundException.class);

        verify(membershipTierRepository, never()).delete(any(MembershipTier.class));
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void membershipTierRepository_readQueryHasNoLockAndForUpdateQueryUsesPessimisticWrite() throws NoSuchMethodException {
        Method readQuery = MembershipTierRepository.class.getMethod("findAllByOrderByRankOrderAsc");
        Method writeLockQuery = MembershipTierRepository.class.getMethod("findAllForUpdateOrderByRankOrderAsc");

        assertThat(readQuery.getAnnotation(Lock.class)).isNull();
        Lock writeLock = writeLockQuery.getAnnotation(Lock.class);
        assertThat(writeLock).isNotNull();
        assertThat(writeLock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }
}
