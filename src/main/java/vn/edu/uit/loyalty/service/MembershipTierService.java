package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;

@Service
@Transactional
public class MembershipTierService {

    private static final Logger LOG = LoggerFactory.getLogger(MembershipTierService.class);

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MembershipTierRepository membershipTierRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TierHistoryRepository tierHistoryRepository;

    public void delete(Long id) {
        LOG.debug("Request to delete MembershipTier : {}", id);
        membershipTierRepository.deleteById(id);
    }

    public @Nullable String evaluateTierUpgrade(Member member, MembershipTier currentTier, Instant now) {
        int evaluationMonths = currentTier.getEvaluationMonths();

        Instant start = now.atZone(BUSINESS_ZONE).minusMonths(evaluationMonths).toInstant();

        BigDecimal totalPeriodMoney = this.invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(member.getId(), start);
        if (totalPeriodMoney == null) {
            totalPeriodMoney = BigDecimal.ZERO;
        }

        MembershipTier higherTier = this.membershipTierRepository.findMostQualifiedTier(totalPeriodMoney).orElse(null);

        if (higherTier != null && higherTier.getRankOrder() > currentTier.getRankOrder()) {
            // UPGRADE TIER
            MembershipTier previousTier = currentTier;
            member.setTier(higherTier);
            member.setTierChangedAt(now);
            this.memberRepository.save(member);

            // RECORD
            TierHistory history = new TierHistory()
                .reason(TierChangeReason.UPGRADE)
                .periodSpending(totalPeriodMoney)
                .changedAt(now)
                .member(member)
                .fromTier(previousTier)
                .toTier(higherTier);
            this.tierHistoryRepository.save(history);

            return higherTier.getName();
        }
        return null;
    }
}
