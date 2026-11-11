package vn.edu.uit.loyalty.service.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.service.MembershipTierService;

@ExtendWith(MockitoExtension.class)
class TierEvaluationJobTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MembershipTierService membershipTierService;

    @InjectMocks
    private TierEvaluationJob tierEvaluationJob;

    @Test
    void evaluateTiers_noMembers_doesNothing() {
        when(memberRepository.findIdsAfterId(eq(0L), any(PageRequest.class))).thenReturn(List.of());

        tierEvaluationJob.evaluateTiers();

        verify(membershipTierService, never()).evaluateMemberTier(anyLong(), any(Instant.class));
    }

    @Test
    void evaluateTiers_singleBatch_evaluatesAllWithMixedOutcomes() {
        when(memberRepository.findIdsAfterId(eq(0L), any(PageRequest.class))).thenReturn(List.of(1L, 2L, 3L));
        when(membershipTierService.evaluateMemberTier(eq(1L), any(Instant.class))).thenReturn(TierChangeReason.DOWNGRADE);
        when(membershipTierService.evaluateMemberTier(eq(2L), any(Instant.class))).thenReturn(TierChangeReason.REEVALUATION);
        when(membershipTierService.evaluateMemberTier(eq(3L), any(Instant.class))).thenReturn(null);

        tierEvaluationJob.evaluateTiers();

        verify(membershipTierService).evaluateMemberTier(eq(1L), any(Instant.class));
        verify(membershipTierService).evaluateMemberTier(eq(2L), any(Instant.class));
        verify(membershipTierService).evaluateMemberTier(eq(3L), any(Instant.class));
        verify(memberRepository, times(1)).findIdsAfterId(anyLong(), any(PageRequest.class));
    }

    @Test
    void evaluateTiers_multiBatch_continuesUntilLessThanBatchSize() {
        List<Long> batch1 = new ArrayList<>();
        for (long i = 1; i <= 100; i++) {
            batch1.add(i);
        }
        List<Long> batch2 = List.of(101L, 102L);

        when(memberRepository.findIdsAfterId(eq(0L), any(PageRequest.class))).thenReturn(batch1);
        when(memberRepository.findIdsAfterId(eq(100L), any(PageRequest.class))).thenReturn(batch2);

        tierEvaluationJob.evaluateTiers();

        verify(membershipTierService, times(102)).evaluateMemberTier(anyLong(), any(Instant.class));
        verify(memberRepository).findIdsAfterId(eq(0L), any(PageRequest.class));
        verify(memberRepository).findIdsAfterId(eq(100L), any(PageRequest.class));
    }

    @Test
    void evaluateTiers_usesSameEvaluationInstantForAllMembers() {
        when(memberRepository.findIdsAfterId(eq(0L), any(PageRequest.class))).thenReturn(List.of(1L, 2L));

        tierEvaluationJob.evaluateTiers();

        ArgumentCaptor<Instant> nowCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(membershipTierService, times(2)).evaluateMemberTier(anyLong(), nowCaptor.capture());
        List<Instant> instants = nowCaptor.getAllValues();
        assertThat(instants.get(0)).isEqualTo(instants.get(1));
    }

    @Test
    void evaluateTiers_oneFails_continuesProcessingRest() {
        when(memberRepository.findIdsAfterId(eq(0L), any(PageRequest.class))).thenReturn(List.of(1L, 2L));
        when(membershipTierService.evaluateMemberTier(eq(1L), any(Instant.class))).thenThrow(new RuntimeException("Lock timeout"));
        when(membershipTierService.evaluateMemberTier(eq(2L), any(Instant.class))).thenReturn(TierChangeReason.DOWNGRADE);

        tierEvaluationJob.evaluateTiers();

        verify(membershipTierService).evaluateMemberTier(eq(1L), any(Instant.class));
        verify(membershipTierService).evaluateMemberTier(eq(2L), any(Instant.class));
    }

    @Test
    void evaluateTiers_batchQueryFails_doesNotPropagate() {
        when(memberRepository.findIdsAfterId(eq(0L), any(PageRequest.class))).thenThrow(new RuntimeException("DB down"));

        tierEvaluationJob.evaluateTiers();

        verify(membershipTierService, never()).evaluateMemberTier(anyLong(), any(Instant.class));
    }
}
