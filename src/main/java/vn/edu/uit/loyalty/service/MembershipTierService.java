package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateMembershipTierRequestDTO;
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

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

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

    @Transactional
    public MembershipTierResponseDTO createMembershipTier(CreateMembershipTierRequestDTO request) {
        LOG.debug("Request to create MembershipTier : {}", request);

        if (this.membershipTierRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        List<MembershipTier> existingTiers = this.membershipTierRepository.findAllByOrderByRankOrderAsc();

        boolean duplicateThreshold = existingTiers.stream().anyMatch(t -> t.getThreshold().compareTo(request.threshold()) == 0);
        if (duplicateThreshold) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }

        int targetRankOrder;
        if (request.rankOrder() != null) {
            targetRankOrder = request.rankOrder();
            if (targetRankOrder < 2 || targetRankOrder > existingTiers.size() + 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
        } else {
            Optional<MembershipTier> higherTierOpt = existingTiers
                .stream()
                .filter(t -> t.getThreshold().compareTo(request.threshold()) > 0)
                .findFirst();

            if (higherTierOpt.isPresent()) {
                targetRankOrder = higherTierOpt.get().getRankOrder();
            } else {
                targetRankOrder = existingTiers.size() + 1;
            }
        }

        MembershipTier candidateTier = MembershipTier.builder()
            .name(request.name())
            .threshold(request.threshold())
            .pointMultiplier(request.pointMultiplier())
            .evaluationMonths(request.evaluationMonths())
            .benefits(request.benefits())
            .rankOrder(targetRankOrder)
            .isActive(true)
            .build();

        List<MembershipTier> simulatedTiers = new ArrayList<>(existingTiers);
        simulatedTiers.add(targetRankOrder - 1, candidateTier);

        if (simulatedTiers.get(0).getThreshold().compareTo(BigDecimal.ZERO) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }

        for (int i = 0; i < simulatedTiers.size(); i++) {
            MembershipTier current = simulatedTiers.get(i);
            if (current.getPointMultiplier().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
            if (i > 0) {
                MembershipTier prev = simulatedTiers.get(i - 1);
                if (current.getThreshold().compareTo(prev.getThreshold()) <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
                }
                if (current.getPointMultiplier().compareTo(prev.getPointMultiplier()) < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
                }
            }
        }

        List<MembershipTier> toShift = existingTiers
            .reversed()
            .stream()
            .filter(t -> t.getRankOrder() >= targetRankOrder)
            .toList();

        for (MembershipTier tierToShift : toShift) {
            tierToShift.setRankOrder(tierToShift.getRankOrder() + 1);
            this.membershipTierRepository.saveAndFlush(tierToShift);
        }

        MembershipTier savedTier = this.membershipTierRepository.saveAndFlush(candidateTier);

        UserAccount actor = SecurityUtils.getCurrentUserId()
            .flatMap(this.userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(this.userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("TIER_CREATED")
            .entityType("MEMBERSHIP_TIER")
            .entityId(savedTier.getId())
            .newValue(savedTier.getName())
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        return MembershipTierResponseDTO.fromEntity(savedTier, 0L);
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
