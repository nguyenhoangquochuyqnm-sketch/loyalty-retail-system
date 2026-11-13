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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointEvaluationResult;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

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

    private boolean isRuleApplicable(EarningRule rule, LocalTime timeNow) {
        if (rule.getTimeFrom() == null || rule.getTimeTo() == null) {
            return true;
        }
        boolean afterOrAtStart = !timeNow.isBefore(rule.getTimeFrom()); // now>=from
        boolean beforeOrAtEnd = timeNow.isBefore(rule.getTimeTo()); // now<to

        return rule.getTimeFrom().isBefore(rule.getTimeTo()) ? afterOrAtStart && beforeOrAtEnd : afterOrAtStart || beforeOrAtEnd;
    }
}
