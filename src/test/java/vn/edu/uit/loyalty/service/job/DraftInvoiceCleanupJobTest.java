package vn.edu.uit.loyalty.service.job;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.service.InvoiceService;

@ExtendWith(MockitoExtension.class)
class DraftInvoiceCleanupJobTest {

    @Mock
    private InvoiceService invoiceService;

    @Mock
    private InvoiceRepository invoiceRepository;

    @InjectMocks
    private DraftInvoiceCleanupJob draftInvoiceCleanupJob;

    @Test
    void cancelExpiredDraftInvoices_emptyIds_doesNothing() {
        when(invoiceService.getDraftTtlMinutes()).thenReturn(30);
        when(
            invoiceRepository.findIdsByStatusAndCreatedAtBefore(eq(InvoiceStatus.DRAFT), any(Instant.class), any(PageRequest.class))
        ).thenReturn(List.of());

        draftInvoiceCleanupJob.cancelExpiredDraftInvoices();

        verify(invoiceService, never()).cancelExpiredDraft(anyLong());
    }

    @Test
    void cancelExpiredDraftInvoices_success_cancelsAll() {
        when(invoiceService.getDraftTtlMinutes()).thenReturn(15);
        when(
            invoiceRepository.findIdsByStatusAndCreatedAtBefore(eq(InvoiceStatus.DRAFT), any(Instant.class), eq(PageRequest.of(0, 100)))
        ).thenReturn(List.of(101L, 102L));
        when(invoiceService.cancelExpiredDraft(101L)).thenReturn(true);
        when(invoiceService.cancelExpiredDraft(102L)).thenReturn(true);

        draftInvoiceCleanupJob.cancelExpiredDraftInvoices();

        verify(invoiceService).cancelExpiredDraft(101L);
        verify(invoiceService).cancelExpiredDraft(102L);
    }

    @Test
    void cancelExpiredDraftInvoices_oneFails_continuesProcessingRest() {
        when(invoiceService.getDraftTtlMinutes()).thenReturn(30);
        when(
            invoiceRepository.findIdsByStatusAndCreatedAtBefore(eq(InvoiceStatus.DRAFT), any(Instant.class), eq(PageRequest.of(0, 100)))
        ).thenReturn(List.of(101L, 102L));
        when(invoiceService.cancelExpiredDraft(101L)).thenThrow(new RuntimeException("Lock acquisition failure"));
        when(invoiceService.cancelExpiredDraft(102L)).thenReturn(true);

        draftInvoiceCleanupJob.cancelExpiredDraftInvoices();

        verify(invoiceService).cancelExpiredDraft(101L);
        verify(invoiceService).cancelExpiredDraft(102L);
    }
}
