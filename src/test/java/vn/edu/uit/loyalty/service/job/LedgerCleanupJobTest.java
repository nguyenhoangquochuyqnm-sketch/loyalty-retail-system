package vn.edu.uit.loyalty.service.job;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.service.LedgerService;

@ExtendWith(MockitoExtension.class)
class LedgerCleanupJobTest {

    @Mock
    private LedgerRepository ledgerRepository;

    @Mock
    private LedgerService ledgerService;

    @InjectMocks
    private LedgerCleanupJob ledgerCleanupJob;

    @Test
    void processExpiredPoints_emptyLots_doesNothing() {
        when(ledgerRepository.findExpiredEarnLotIds(any(Instant.class), eq(0L), any(PageRequest.class))).thenReturn(List.of());

        ledgerCleanupJob.processExpiredPoints();

        verify(ledgerService, never()).expireEarnLot(anyLong(), any(Instant.class));
    }

    @Test
    void processExpiredPoints_singleBatch_expiresAll() {
        when(ledgerRepository.findExpiredEarnLotIds(any(Instant.class), eq(0L), any(PageRequest.class))).thenReturn(List.of(101L, 102L));
        when(ledgerService.expireEarnLot(eq(101L), any(Instant.class))).thenReturn(50);
        when(ledgerService.expireEarnLot(eq(102L), any(Instant.class))).thenReturn(30);

        ledgerCleanupJob.processExpiredPoints();

        verify(ledgerService).expireEarnLot(eq(101L), any(Instant.class));
        verify(ledgerService).expireEarnLot(eq(102L), any(Instant.class));
    }

    @Test
    void processExpiredPoints_multiBatch_continuesUntilLessThanBatchSize() {
        List<Long> batch1 = new ArrayList<>();
        for (long i = 1; i <= 100; i++) {
            batch1.add(i);
        }
        List<Long> batch2 = List.of(101L, 102L);

        when(ledgerRepository.findExpiredEarnLotIds(any(Instant.class), eq(0L), any(PageRequest.class))).thenReturn(batch1);
        when(ledgerRepository.findExpiredEarnLotIds(any(Instant.class), eq(100L), any(PageRequest.class))).thenReturn(batch2);
        when(ledgerService.expireEarnLot(anyLong(), any(Instant.class))).thenReturn(10);

        ledgerCleanupJob.processExpiredPoints();

        verify(ledgerService, times(102)).expireEarnLot(anyLong(), any(Instant.class));
        verify(ledgerRepository).findExpiredEarnLotIds(any(Instant.class), eq(0L), any(PageRequest.class));
        verify(ledgerRepository).findExpiredEarnLotIds(any(Instant.class), eq(100L), any(PageRequest.class));
    }

    @Test
    void processExpiredPoints_oneFails_continuesProcessingRest() {
        when(ledgerRepository.findExpiredEarnLotIds(any(Instant.class), eq(0L), any(PageRequest.class))).thenReturn(List.of(101L, 102L));
        when(ledgerService.expireEarnLot(eq(101L), any(Instant.class))).thenThrow(new RuntimeException("Database lock error"));
        when(ledgerService.expireEarnLot(eq(102L), any(Instant.class))).thenReturn(25);

        ledgerCleanupJob.processExpiredPoints();

        verify(ledgerService).expireEarnLot(eq(101L), any(Instant.class));
        verify(ledgerService).expireEarnLot(eq(102L), any(Instant.class));
    }
}
