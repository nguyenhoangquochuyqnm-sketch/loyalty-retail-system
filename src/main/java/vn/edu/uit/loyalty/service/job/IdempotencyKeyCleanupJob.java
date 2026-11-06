package vn.edu.uit.loyalty.service.job;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;

@Component
public class IdempotencyKeyCleanupJob {

    private static final Logger LOG = LoggerFactory.getLogger(IdempotencyKeyCleanupJob.class);

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Scheduled(cron = "0 0 * * * ?") // EVERY HOUR
    @Transactional
    public void cleanupExpiredIdempotencyKeys() {
        Instant now = Instant.now();
        int deleted = idempotencyKeyRepository.deleteExpiredKeys(now);
        LOG.debug("Deleted {} expired idempotency key(s) (expires_at <= {})", deleted, now);
    }
}
