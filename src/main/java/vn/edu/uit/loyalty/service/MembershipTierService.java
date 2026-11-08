package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    @Transactional(readOnly = true)
    public DataResponseDTO<MembershipTierResponseDTO> getAllMembershipTiers() {
        LOG.debug("Request to get all MembershipTiers for admin");

        List<MembershipTier> tiers = this.membershipTierRepository.findAllByOrderByRankOrderAsc();

        List<MembershipTierResponseDTO> dtoList = tiers
            .stream()
            .map(tier -> {
                long memberCount = this.memberRepository.countByTierId(tier.getId());
                return MembershipTierResponseDTO.fromEntity(tier, memberCount);
            })
            .toList();

        return DataResponseDTO.of(dtoList);
    }

    @Transactional(readOnly = true)
    public CustomerTierResponseDTO getCustomerTierProgress() {
        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        Member member = this.memberRepository
            .findWithRelationshipsById(memberId)
            .orElseThrow(() -> new ResourceNotFoundException("Member", memberId));

        MembershipTier currentTier = member.getTier();
        if (currentTier == null) {
            throw new ResourceNotFoundException("MembershipTier for member", memberId);
        }

        Instant now = Instant.now();
        int evaluationMonths = currentTier.getEvaluationMonths() != null ? currentTier.getEvaluationMonths() : 12;
        Instant start = now.atZone(BUSINESS_ZONE).minusMonths(evaluationMonths).toInstant();

        BigDecimal currentSpending = this.invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(memberId, start);
        if (currentSpending == null) {
            currentSpending = BigDecimal.ZERO;
        }

        boolean downgradeWarning = currentTier.getThreshold() != null && currentSpending.compareTo(currentTier.getThreshold()) < 0;

        Optional<MembershipTier> nextTierOpt = this.membershipTierRepository.findNextActiveTier(currentTier.getRankOrder());

        String nextTierName = nextTierOpt.map(MembershipTier::getName).orElse(null);
        BigDecimal nextTierThreshold = nextTierOpt.map(MembershipTier::getThreshold).orElse(null);

        CustomerTierResponseDTO.TierInfo tierInfo = new CustomerTierResponseDTO.TierInfo(
            currentTier.getId(),
            currentTier.getName(),
            currentTier.getRankOrder(),
            currentTier.getPointMultiplier(),
            currentTier.getBenefits()
        );

        CustomerTierResponseDTO.ProgressInfo progressInfo = new CustomerTierResponseDTO.ProgressInfo(
            currentSpending,
            nextTierName,
            nextTierThreshold,
            evaluationMonths
        );

        return new CustomerTierResponseDTO(tierInfo, progressInfo, downgradeWarning);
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

            LOG.info(
                "Tier upgraded: memberId={}, {} -> {}, periodSpending={}, windowMonths={}",
                member.getId(),
                previousTier.getName(),
                higherTier.getName(),
                totalPeriodMoney,
                evaluationMonths
            );

            return higherTier.getName();
        }
        return null;
    }
}
