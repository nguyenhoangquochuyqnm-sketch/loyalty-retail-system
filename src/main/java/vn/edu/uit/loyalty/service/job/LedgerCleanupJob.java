package vn.edu.uit.loyalty.service.job;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.service.LedgerService;

@Component
public class LedgerCleanupJob {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerCleanupJob.class);

    public static final String BUSINESS_TIMEZONE = "Asia/Ho_Chi_Minh";

    private static final int BATCH_SIZE = 100;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private LedgerService ledgerService;

    // Cron: every hour in Asia/Ho_Chi_Minh (UTC+07:00)
    @Scheduled(cron = "0 0 * * * ?", zone = BUSINESS_TIMEZONE)
    public void processExpiredPoints() {
        Instant now = Instant.now();
        LOG.info("Starting scheduled points expiry job at {}", now);

        int lotsExpired = 0;
        int lotsFailed = 0;
        long pointsExpired = 0;
        long lastId = 0L;
        List<Long> ids;

        try {
            do {
                ids = ledgerRepository.findExpiredEarnLotIds(now, lastId, PageRequest.of(0, BATCH_SIZE));
                for (Long id : ids) {
                    lastId = id;
                    try {
                        // EACH LOT IN ITS OWN TRANSACTION -> ONE FAULT DOES NOT AFFECT THE REST
                        int expired = ledgerService.expireEarnLot(id, now);
                        if (expired > 0) {
                            lotsExpired++;
                            pointsExpired += expired;
                        }
                    } catch (Exception e) {
                        lotsFailed++;
                        LOG.error("Failed to expire earn ledger {}", id, e);
                    }
                }
            } while (ids.size() == BATCH_SIZE);
        } catch (Exception e) {
            LOG.error("Error occurred while processing expired points", e);
        }

        LOG.info(
            "Finished scheduled points expiry job: {} lot(s) expired, {} point(s) expired, {} failure(s)",
            lotsExpired,
            pointsExpired,
            lotsFailed
        );
    }
}
