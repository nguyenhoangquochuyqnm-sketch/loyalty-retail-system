package vn.edu.uit.loyalty.service.job;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.service.InvoiceService;

@Component
public class DraftInvoiceCleanupJob {

    private static final Logger LOG = LoggerFactory.getLogger(DraftInvoiceCleanupJob.class);
    private static final int BATCH_SIZE = 100;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private InvoiceRepository invoiceRepository;

    // BATCH CANCELLATION
    @Scheduled(cron = "0 * * * * ?") // every minute
    public void cancelExpiredDraftInvoices() {
        Instant cutoff = Instant.now().minus(invoiceService.getDraftTtlMinutes(), ChronoUnit.MINUTES);

        List<Long> ids = invoiceRepository.findIdsByStatusAndCreatedAtBefore(InvoiceStatus.DRAFT, cutoff, PageRequest.of(0, BATCH_SIZE));
        if (ids.isEmpty()) return;

        int cancelled = 0;
        for (Long id : ids) {
            try {
                if (invoiceService.cancelExpiredDraft(id)) cancelled++;
            } catch (Exception e) {
                // ONE FAULT DOES NOT AFFECT THE REST
                LOG.error("Failed to cancel expired draft invoice {}", id, e);
            }
        }
        LOG.debug("Cancelled {}/{} expired drafts (cutoff: {})", cancelled, ids.size(), cutoff);
    }
}
