package vn.edu.uit.loyalty.service.job;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.service.MembershipTierService;

@Component
public class TierEvaluationJob {

    private static final Logger LOG = LoggerFactory.getLogger(TierEvaluationJob.class);

    public static final String BUSINESS_TIMEZONE = "Asia/Ho_Chi_Minh";

    private static final int BATCH_SIZE = 100;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MembershipTierService membershipTierService;

    // Cron: every day at 00:00 in Asia/Ho_Chi_Minh (UTC+07:00)
    @Scheduled(cron = "0 0 0 * * ?", zone = BUSINESS_TIMEZONE)
    public void evaluateTiers() {
        Instant now = Instant.now();
        LOG.info("Starting scheduled tier evaluation job at {}", now);

        int evaluated = 0;
        int downgraded = 0;
        int reevaluated = 0;
        int failed = 0;
        long lastId = 0L;
        List<Long> ids;

        try {
            do {
                ids = memberRepository.findIdsAfterId(lastId, PageRequest.of(0, BATCH_SIZE));
                for (Long id : ids) {
                    lastId = id;
                    try {
                        // EACH MEMBER IN ITS OWN TRANSACTION -> ONE FAULT DOES NOT AFFECT THE REST
                        TierChangeReason reason = membershipTierService.evaluateMemberTier(id, now);
                        evaluated++;
                        if (reason == TierChangeReason.DOWNGRADE) {
                            downgraded++;
                        } else if (reason == TierChangeReason.REEVALUATION) {
                            reevaluated++;
                        }
                    } catch (Exception e) {
                        failed++;
                        LOG.error("Failed to evaluate tier for member {}", id, e);
                    }
                }
            } while (ids.size() == BATCH_SIZE);
        } catch (Exception e) {
            LOG.error("Error occurred while evaluating member tiers", e);
        }

        LOG.info(
            "Finished scheduled tier evaluation job: {} member(s) evaluated, {} downgrade(s), {} reevaluation(s), {} failure(s)",
            evaluated,
            downgraded,
            reevaluated,
            failed
        );
    }
}
