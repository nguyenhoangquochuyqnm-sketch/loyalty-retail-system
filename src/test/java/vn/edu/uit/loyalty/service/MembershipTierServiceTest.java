package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;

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
        currentTier.setEvaluationMonths(12);

        member = new Member();
        member.setId(10L);
        member.setTier(currentTier);

        now = Instant.parse("2026-11-08T10:00:00Z");
    }

    @Test
    void delete_shouldCallRepositoryDeleteById() {
        Long tierId = 5L;

        membershipTierService.delete(tierId);

        verify(membershipTierRepository).deleteById(tierId);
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
