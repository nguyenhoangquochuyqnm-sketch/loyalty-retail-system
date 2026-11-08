package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.CustomerTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierResponseDTO;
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
}
