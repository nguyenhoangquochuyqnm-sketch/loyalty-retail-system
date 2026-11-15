package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointEvaluationResult;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class EarningRuleService {

    private static final Logger LOG = LoggerFactory.getLogger(EarningRuleService.class);
    // use business time zone (Vietnamese time zone) to determine date and time
    private static final ZoneId BUSINESS_ZONE_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private EarningRuleRepository earningRuleRepository;

    @Autowired
    private InvoiceRuleHitRepository invoiceRuleHitRepository;

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public PageResponseDTO<EarningRuleResponseDTO> getEarningRules(@Nullable String status, int page, int size) {
        LOG.debug("Request to get EarningRules - status: {}, page: {}, size: {}", status, page, size);

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));

        Page<EarningRule> rulePage;
        if (status != null && !status.isBlank()) {
            RuleStatus ruleStatus;
            try {
                ruleStatus = RuleStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS);
            }
            rulePage = this.earningRuleRepository.findByStatus(ruleStatus, pageable);
        } else {
            rulePage = this.earningRuleRepository.findAllWithEagerRelationshipsBy(pageable);
        }

        List<EarningRuleResponseDTO> dtoList = rulePage.getContent().stream().map(EarningRuleResponseDTO::fromEntity).toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, rulePage.getTotalElements(), rulePage.getTotalPages());
    }

    public EarningRuleResponseDTO createEarningRule(CreateEarningRuleRequestDTO request) {
        LOG.debug("Request to create EarningRule : {}", request);

        validateSchedule(request.validFrom(), request.validTo(), request.timeFrom(), request.timeTo());

        ProductCategory category = resolveOptionalActiveCategory(request.categoryId());

        validateNoOverlappingActiveRule(
            request.categoryId(),
            request.validFrom(),
            request.validTo(),
            request.timeFrom(),
            request.timeTo(),
            null
        );

        EarningRule rule = EarningRule.builder()
            .name(request.name())
            .amountPerPoint(request.amountPerPoint())
            .category(category)
            .timeFrom(request.timeFrom())
            .timeTo(request.timeTo())
            .validFrom(request.validFrom())
            .validTo(request.validTo())
            .status(RuleStatus.ACTIVE)
            .build();

        EarningRule saved = this.earningRuleRepository.saveAndFlush(rule);
        return EarningRuleResponseDTO.fromEntity(saved);
    }

    public EarningRuleResponseDTO updateEarningRule(Long id, UpdateEarningRuleRequestDTO request) {
        LOG.debug("Request to update EarningRule : {}, {}", id, request);

        EarningRule rule = this.earningRuleRepository
            .findOneWithEagerRelationshipsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("EarningRule", id));

        long currentVersion = rule.getVersion() != null ? rule.getVersion() : 0L;
        if (currentVersion != request.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        validateSchedule(request.validFrom(), request.validTo(), request.timeFrom(), request.timeTo());

        ProductCategory category = resolveOptionalActiveCategory(request.categoryId());

        if (rule.isActive()) {
            validateNoOverlappingActiveRule(
                request.categoryId(),
                request.validFrom(),
                request.validTo(),
                request.timeFrom(),
                request.timeTo(),
                id
            );
        }

        String oldSnapshot = captureASnapshot(rule);

        rule.setName(request.name());
        rule.setAmountPerPoint(request.amountPerPoint());
        rule.setCategory(category);
        rule.setTimeFrom(request.timeFrom());
        rule.setTimeTo(request.timeTo());
        rule.setValidFrom(request.validFrom());
        rule.setValidTo(request.validTo());

        EarningRule savedRule;
        try {
            savedRule = this.earningRuleRepository.saveAndFlush(rule);
        } catch (ConcurrencyFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        saveAuditLog("EARNING_RULE_UPDATED", savedRule.getId(), oldSnapshot, captureASnapshot(savedRule));

        return EarningRuleResponseDTO.fromEntity(savedRule);
    }

    public EarningRuleStatusResponseDTO updateEarningRuleStatus(Long id, UpdateEarningRuleStatusRequestDTO request) {
        LOG.debug("Request to update EarningRule status : {}, {}", id, request);

        EarningRule rule = this.earningRuleRepository
            .findOneWithEagerRelationshipsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("EarningRule", id));

        if (request.status() == RuleStatus.ACTIVE) {
            ProductCategory category = rule.getCategory();
            Long categoryId = category != null ? category.getId() : null;
            validateNoOverlappingActiveRule(categoryId, rule.getValidFrom(), rule.getValidTo(), rule.getTimeFrom(), rule.getTimeTo(), id);
        }

        RuleStatus previousStatus = rule.getStatus();
        rule.setStatus(request.status());
        EarningRule savedRule = this.earningRuleRepository.saveAndFlush(rule);

        saveAuditLog("EARNING_RULE_STATUS_UPDATED", savedRule.getId(), previousStatus.name(), savedRule.getStatus().name());

        return new EarningRuleStatusResponseDTO(savedRule.getId(), savedRule.getStatus());
    }

    public void deleteEarningRule(Long id) {
        LOG.debug("Request to delete EarningRule : {}", id);

        EarningRule rule = this.earningRuleRepository
            .findOneWithEagerRelationshipsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("EarningRule", id));

        if (this.invoiceRuleHitRepository.existsByRuleId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_HISTORY);
        }

        Long ruleId = rule.getId();
        String oldSnapshot = captureASnapshot(rule);

        try {
            this.earningRuleRepository.delete(rule);
            this.earningRuleRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_HISTORY);
        }

        saveAuditLog("EARNING_RULE_DELETED", ruleId, oldSnapshot, null);
    }

    @Transactional
    public PointEvaluationResult calculatePoints(Invoice invoice, List<InvoiceItem> items, MembershipTier tier, Instant transactionTime) {
        ZonedDateTime zdt = transactionTime.atZone(BUSINESS_ZONE_VN);
        LocalDate today = zdt.toLocalDate();
        LocalTime timeNow = zdt.toLocalTime();

        List<EarningRule> activeRules = earningRuleRepository
            .findActiveRulesByDate(today)
            .stream()
            .filter(r -> isRuleApplicable(r, timeNow))
            .toList();

        List<InvoiceRuleHit> ruleHits = new ArrayList<>();
        BigDecimal totalRawPoints = BigDecimal.ZERO;

        // CALCULATE RAW POINTS FOR EACH RULE
        for (EarningRule r : activeRules) {
            BigDecimal matchedAmount;

            if (r.getCategory() == null) {
                matchedAmount = invoice.getGrossTotal();
            } else {
                matchedAmount = items
                    .stream()
                    .filter(
                        item ->
                            item.getCategoryId() != null && r.getCategory() != null && item.getCategoryId().equals(r.getCategory().getId())
                    )
                    .map(InvoiceItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            }

            if (matchedAmount.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal rawPoints = matchedAmount.divide(r.getAmountPerPoint(), 4, RoundingMode.HALF_UP);
                totalRawPoints = totalRawPoints.add(rawPoints);

                InvoiceRuleHit hit = InvoiceRuleHit.builder()
                    .rule(r)
                    .matchedAmount(matchedAmount)
                    .rawPoints(rawPoints)
                    .invoice(invoice)
                    .build();
                ruleHits.add(hit);
            }
        }

        this.invoiceRuleHitRepository.saveAll(ruleHits);

        // CACULATE FINAL POINTS
        BigDecimal multiplier = tier != null && tier.getPointMultiplier() != null ? tier.getPointMultiplier() : BigDecimal.ONE;

        int points = totalRawPoints.multiply(multiplier).setScale(0, RoundingMode.FLOOR).intValue();

        return new PointEvaluationResult(points, multiplier);
    }

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

    private boolean isRuleApplicable(EarningRule rule, LocalTime timeNow) {
        return isAllDay(rule.getTimeFrom(), rule.getTimeTo()) || isWithinWindow(timeNow, rule.getTimeFrom(), rule.getTimeTo());
    }

    private void validateSchedule(LocalDate validFrom, LocalDate validTo, @Nullable LocalTime timeFrom, @Nullable LocalTime timeTo) {
        if (validTo.isBefore(validFrom)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }
        if ((timeFrom == null) != (timeTo == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }
        if (timeFrom != null && timeFrom.equals(timeTo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }
    }

    @Nullable
    private ProductCategory resolveOptionalActiveCategory(@Nullable Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return this.productCategoryRepository
            .findById(categoryId)
            .filter(category -> category.getStatus() == CategoryStatus.ACTIVE)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR));
    }

    private void validateNoOverlappingActiveRule(
        @Nullable Long categoryId,
        LocalDate validFrom,
        LocalDate validTo,
        @Nullable LocalTime timeFrom,
        @Nullable LocalTime timeTo,
        @Nullable Long excludeRuleId
    ) {
        boolean hasOverlap = this.earningRuleRepository
            .findByStatus(RuleStatus.ACTIVE)
            .stream()
            .filter(existing -> !existing.getId().equals(excludeRuleId))
            .filter(existing -> Objects.equals(existing.getCategory() != null ? existing.getCategory().getId() : null, categoryId))
            .filter(existing -> !validFrom.isAfter(existing.getValidTo()) && !existing.getValidFrom().isAfter(validTo))
            .anyMatch(existing -> hasOverlappingTimeWindow(timeFrom, timeTo, existing.getTimeFrom(), existing.getTimeTo()));

        if (hasOverlap) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.OVERLAPPING_RULE);
        }
    }

    private static boolean hasOverlappingTimeWindow(
        @Nullable LocalTime fromA,
        @Nullable LocalTime toA,
        @Nullable LocalTime fromB,
        @Nullable LocalTime toB
    ) {
        if (isAllDay(fromA, toA) || isAllDay(fromB, toB)) {
            return true;
        }
        return isWithinWindow(fromA, fromB, toB) || isWithinWindow(fromB, fromA, toA);
    }

    private static boolean isAllDay(@Nullable LocalTime from, @Nullable LocalTime to) {
        return from == null || to == null;
    }

    private static boolean isWithinWindow(LocalTime time, LocalTime from, LocalTime to) {
        boolean afterOrAtStart = !time.isBefore(from);
        boolean beforeEnd = time.isBefore(to);
        return from.isBefore(to) ? afterOrAtStart && beforeEnd : afterOrAtStart || beforeEnd;
    }

    private void saveAuditLog(String action, Long entityId, @Nullable String oldValue, @Nullable String newValue) {
        AuditLog auditLog = AuditLog.builder()
            .action(action)
            .entityType("EARNING_RULE")
            .entityId(entityId)
            .oldValue(oldValue)
            .newValue(newValue)
            .createdAt(Instant.now())
            .actor(resolveCurrentActor())
            .build();

        this.auditLogRepository.save(auditLog);
    }

    @Nullable
    private UserAccount resolveCurrentActor() {
        return SecurityUtils.getCurrentUserId()
            .flatMap(this.userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(this.userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);
    }

    private static String captureASnapshot(EarningRule rule) {
        ProductCategory category = rule.getCategory();
        Long categoryId = category != null ? category.getId() : null;
        return "name=%s, amountPerPoint=%s, categoryId=%s, timeFrom=%s, timeTo=%s, validFrom=%s, validTo=%s".formatted(
            rule.getName(),
            rule.getAmountPerPoint(),
            categoryId,
            rule.getTimeFrom(),
            rule.getTimeTo(),
            rule.getValidFrom(),
            rule.getValidTo()
        );
    }
}
