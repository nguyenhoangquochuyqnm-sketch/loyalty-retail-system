package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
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
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierStatusResponseDTO;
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

    // ──────────────────────────────────────────────────────────────
    // GET ALL MEMBERSHIP TIERS
    // ──────────────────────────────────────────────────────────────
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

    // ──────────────────────────────────────────────────────────────
    // CREATE MEMBERSHIP TIER
    // ──────────────────────────────────────────────────────────────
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

        validateTierInvariants(simulatedTiers);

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

    // ──────────────────────────────────────────────────────────────
    // UPDATE MEMBERSHIP TIER
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public MembershipTierResponseDTO updateMembershipTier(Long id, UpdateMembershipTierRequestDTO request) {
        LOG.debug("Request to update MembershipTier : {}, {}", id, request);

        MembershipTier targetTier = this.membershipTierRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("MembershipTier", id));

        long currentVersion = targetTier.getVersion() != null ? targetTier.getVersion() : 0L;
        if (currentVersion != request.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        List<MembershipTier> allTiers = this.membershipTierRepository.findAllByOrderByRankOrderAsc();

        List<MembershipTier> simulatedTiers = new ArrayList<>();
        for (MembershipTier tier : allTiers) {
            if (tier.getId().equals(id)) {
                simulatedTiers.add(
                    MembershipTier.builder()
                        .id(tier.getId())
                        .name(tier.getName())
                        .rankOrder(tier.getRankOrder())
                        .threshold(request.threshold())
                        .pointMultiplier(request.pointMultiplier())
                        .evaluationMonths(tier.getEvaluationMonths())
                        .benefits(request.benefits())
                        .isActive(tier.getIsActive())
                        .version(tier.getVersion())
                        .build()
                );
            } else {
                simulatedTiers.add(tier);
            }
        }

        validateTierInvariants(simulatedTiers);

        boolean confirmed = Boolean.TRUE.equals(request.confirm());
        boolean thresholdChanged = targetTier.getThreshold().compareTo(request.threshold()) != 0;

        if (thresholdChanged) {
            long affectedCount = calculateAffectedMemberCount(simulatedTiers);
            if (affectedCount > 0 && !confirmed) {
                ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.CONFIRMATION_REQUIRED);
                ex.getBody().setProperty("affectedCount", affectedCount);
                throw ex;
            }
        }

        String oldSnapshot = captureTierSnapshot(targetTier);

        targetTier.setThreshold(request.threshold());
        targetTier.setPointMultiplier(request.pointMultiplier());
        targetTier.setBenefits(request.benefits());

        MembershipTier savedTier;
        try {
            savedTier = this.membershipTierRepository.saveAndFlush(targetTier);
        } catch (ConcurrencyFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        UserAccount actor = SecurityUtils.getCurrentUserId()
            .flatMap(this.userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(this.userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("TIER_UPDATED")
            .entityType("MEMBERSHIP_TIER")
            .entityId(savedTier.getId())
            .oldValue(oldSnapshot)
            .newValue(captureTierSnapshot(savedTier))
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        long memberCount = this.memberRepository.countByTierId(savedTier.getId());
        return MembershipTierResponseDTO.fromEntity(savedTier, memberCount);
    }

    // ──────────────────────────────────────────────────────────────
    // UPDATE MEMBERSHIP TIER STATUS
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public MembershipTierStatusResponseDTO updateMembershipTierStatus(Long id, UpdateMembershipTierStatusRequestDTO request) {
        LOG.debug("Request to update MembershipTier status : {}, {}", id, request);

        MembershipTier targetTier = this.membershipTierRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("MembershipTier", id));

        if (!Boolean.TRUE.equals(request.isActive()) && isBaseTier(targetTier)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.IS_BASE_TIER);
        }

        Boolean previousActive = targetTier.getIsActive();
        targetTier.setIsActive(request.isActive());

        MembershipTier savedTier = this.membershipTierRepository.saveAndFlush(targetTier);

        UserAccount actor = SecurityUtils.getCurrentUserId()
            .flatMap(this.userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(this.userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("TIER_STATUS_UPDATED")
            .entityType("MEMBERSHIP_TIER")
            .entityId(savedTier.getId())
            .oldValue(String.valueOf(previousActive))
            .newValue(String.valueOf(savedTier.getIsActive()))
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        return new MembershipTierStatusResponseDTO(savedTier.getId(), savedTier.getIsActive());
    }

    // ──────────────────────────────────────────────────────────────
    // DELETE MEMBERSHIP TIER
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public void deleteMembershipTier(Long id) {
        LOG.debug("Request to delete MembershipTier : {}", id);

        MembershipTier targetTier = this.membershipTierRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("MembershipTier", id));

        if (isBaseTier(targetTier)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.IS_BASE_TIER);
        }

        if (this.memberRepository.existsByTierId(id) || this.tierHistoryRepository.existsByFromTierIdOrToTierId(id, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_MEMBERS);
        }

        UserAccount actor = SecurityUtils.getCurrentUserId()
            .flatMap(this.userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(this.userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("TIER_DELETED")
            .entityType("MEMBERSHIP_TIER")
            .entityId(targetTier.getId())
            .oldValue(targetTier.getName())
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        int deletedRankOrder = targetTier.getRankOrder();
        this.membershipTierRepository.delete(targetTier);
        this.membershipTierRepository.flush();

        List<MembershipTier> tiersToShift = this.membershipTierRepository
            .findAllByOrderByRankOrderAsc()
            .stream()
            .filter(t -> t.getRankOrder() > deletedRankOrder)
            .toList();

        for (MembershipTier tierToShift : tiersToShift) {
            tierToShift.setRankOrder(tierToShift.getRankOrder() - 1);
            this.membershipTierRepository.saveAndFlush(tierToShift);
        }
    }

    // ──────────────────────────────────────────────────────────────
    // GET CUSTOMER TIER PROGRESS
    // ──────────────────────────────────────────────────────────────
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
        int evaluationMonths = currentTier.getEvaluationMonths();
        Instant start = now.atZone(BUSINESS_ZONE).minusMonths(evaluationMonths).toInstant();

        BigDecimal currentSpending = this.invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(memberId, start);
        if (currentSpending == null) {
            currentSpending = BigDecimal.ZERO;
        }

        boolean downgradeWarning = currentSpending.compareTo(currentTier.getThreshold()) < 0;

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

    // ─────────────────────────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ─────────────────────────────────────────────────────────────────────────────────

    private boolean isBaseTier(MembershipTier tier) {
        if (tier == null) {
            return false;
        }
        return tier.getRankOrder() == 1 || "Silver".equalsIgnoreCase(tier.getName()) || BigDecimal.ZERO.compareTo(tier.getThreshold()) == 0;
    }

    private void validateTierInvariants(List<MembershipTier> tiers) {
        if (tiers.isEmpty()) {
            return;
        }

        MembershipTier baseTier = tiers.get(0);
        if (baseTier.getRankOrder() == 1 || "Silver".equalsIgnoreCase(baseTier.getName())) {
            if (baseTier.getThreshold().compareTo(BigDecimal.ZERO) != 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
        }

        for (int i = 0; i < tiers.size(); i++) {
            MembershipTier current = tiers.get(i);
            if (current.getThreshold().compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
            if (current.getPointMultiplier().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
            if (i > 0) {
                MembershipTier prev = tiers.get(i - 1);
                if (current.getThreshold().compareTo(prev.getThreshold()) <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
                }
                if (current.getPointMultiplier().compareTo(prev.getPointMultiplier()) < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
                }
            }
        }
    }

    private long calculateAffectedMemberCount(List<MembershipTier> simulatedTiers) {
        List<MembershipTier> activeSimulatedDesc = simulatedTiers
            .stream()
            .filter(MembershipTier::getIsActive)
            .sorted(Comparator.comparing(MembershipTier::getRankOrder).reversed())
            .toList();

        if (activeSimulatedDesc.isEmpty()) {
            return 0L;
        }

        Instant now = Instant.now();
        List<Member> members = this.memberRepository.findAllWithRelationshipsBy();
        long affectedCount = 0L;

        for (Member member : members) {
            MembershipTier currentMemberTier = member.getTier();
            if (currentMemberTier == null) {
                continue;
            }

            int evaluationMonths = currentMemberTier.getEvaluationMonths();
            Instant start = now.atZone(BUSINESS_ZONE).minusMonths(evaluationMonths).toInstant();
            BigDecimal spending = this.invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(member.getId(), start);
            if (spending == null) {
                spending = BigDecimal.ZERO;
            }

            final BigDecimal memberSpending = spending;
            Optional<MembershipTier> qualifiedTierOpt = activeSimulatedDesc
                .stream()
                .filter(t -> t.getThreshold().compareTo(memberSpending) <= 0)
                .findFirst();

            if (qualifiedTierOpt.isPresent()) {
                MembershipTier qualifiedTier = qualifiedTierOpt.orElseThrow();
                if (!Objects.equals(qualifiedTier.getId(), currentMemberTier.getId())) {
                    affectedCount++;
                }
            }
        }
        return affectedCount;
    }

    private String captureTierSnapshot(MembershipTier tier) {
        return "threshold=%s, pointMultiplier=%s, benefits=%s".formatted(
            tier.getThreshold(),
            tier.getPointMultiplier(),
            tier.getBenefits()
        );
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

    // ──────────────────────────────────────────────────────────────
    // END-OF-DAY TIER EVALUATION:
    // - DOWNGRADE : SPENDING FELL BELOW CURRENT (ACTIVE) TIER'S THRESHOLD
    // - REEVALUATION : CURRENT TIER DEACTIVATED,
    // THRESHOLD LOWERED SO REACH HIGHER TIER WITHOUT NEW INVOICE
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public @Nullable TierChangeReason evaluateMemberTier(Long memberId, Instant now) {
        // LOCK MEMBER
        Member member = this.memberRepository.findForUpdateById(memberId).orElse(null);
        if (member == null) {
            // may have been deleted
            return null;
        }

        MembershipTier currentTier = member.getTier();
        int evaluationMonths = currentTier.getEvaluationMonths();
        Instant start = now.atZone(BUSINESS_ZONE).minusMonths(evaluationMonths).toInstant();

        BigDecimal totalPeriodMoney = this.invoiceRepository.sumTotalByMemberIdAndPaidAtAfter(memberId, start);
        if (totalPeriodMoney == null) {
            totalPeriodMoney = BigDecimal.ZERO;
        }

        MembershipTier qualifiedTier = this.membershipTierRepository.findMostQualifiedTier(totalPeriodMoney).orElse(null);
        if (qualifiedTier == null) {
            // base tier (threshold = 0), so this indicate misconfiguration
            LOG.warn("No active qualified tier for memberId={}, periodSpending={}; keeping current tier", memberId, totalPeriodMoney);
            return null;
        }

        if (Objects.equals(qualifiedTier.getId(), currentTier.getId())) {
            return null;
        }

        TierChangeReason reason =
            currentTier.getIsActive() && qualifiedTier.getRankOrder() < currentTier.getRankOrder()
                ? TierChangeReason.DOWNGRADE
                : TierChangeReason.REEVALUATION;

        member.setTier(qualifiedTier);
        member.setTierChangedAt(now);
        this.memberRepository.save(member);

        TierHistory history = new TierHistory()
            .reason(reason)
            .periodSpending(totalPeriodMoney)
            .changedAt(now)
            .member(member)
            .fromTier(currentTier)
            .toTier(qualifiedTier);
        this.tierHistoryRepository.save(history);

        LOG.info(
            "Tier {}: memberId={}, {} -> {}, periodSpending={}, windowMonths={}",
            reason,
            memberId,
            currentTier.getName(),
            qualifiedTier.getName(),
            totalPeriodMoney,
            evaluationMonths
        );

        return reason;
    }
}
