package vn.edu.uit.loyalty.service;

import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.service.dto.response.PointEvaluationResult;
import vn.edu.uit.loyalty.service.mapper.EarningRuleMapper;

@Service
public class EarningRuleService {

    private static final Logger LOG = LoggerFactory.getLogger(EarningRuleService.class);
    // use business time zone (Vietnamese time zone) to determine date and time
    private static final ZoneId BUSINESS_ZONE_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private EarningRuleRepository earningRuleRepository;

    @Autowired
    private EarningRuleMapper earningRuleMapper;

    @Transactional
    public PointEvaluationResult calculatePoints(Invoice invoice, List<InvoiceItem> items, MembershipTier tier, Instant transactionTime) {
        ZonedDateTime zdt = transactionTime.atZone(BUSINESS_ZONE_VN);
        LocalDate today = zdt.toLocalDate();
        LocalTime timeNow = zdt.toLocalTime();

        List<EarningRule> activeRules = earningRuleRepository
            .findAllWithEagerRelationshipsBy()
            .stream()
            .filter(r -> isRuleApplicable(r, today, timeNow))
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
                    .filter(item -> {
                        if (item.getCategoryId() != null && r.getCategory() != null && r.getCategory().getId() != null) {
                            return item.getCategoryId().equals(r.getCategory().getId());
                        }
                        return false;
                    })
                    .map(InvoiceItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            }

            if (matchedAmount.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal rawPoints = matchedAmount.divide(r.getAmountPerPoint(), 4, RoundingMode.HALF_UP);
                totalRawPoints = totalRawPoints.add(rawPoints);
                InvoiceRuleHit hit = InvoiceRuleHit.builder().rule(r).matchedAmount(matchedAmount).rawPoints(rawPoints).build();
                ruleHits.add(hit);
            }
        }

        // CACULATE FINAL POINTS
        BigDecimal multiplier = tier != null && tier.getPointMultiplier() != null ? tier.getPointMultiplier() : BigDecimal.ONE;

        int points = totalRawPoints.multiply(multiplier).setScale(0, RoundingMode.FLOOR).intValue();

        return new PointEvaluationResult(points, multiplier, ruleHits);
    }

    private boolean isRuleApplicable(EarningRule rule, LocalDate today, LocalTime timeNow) {
        if (!rule.isActive()) {
            return false;
        }

        if (today.isBefore(rule.getValidFrom()) || today.isAfter(rule.getValidTo())) {
            return false;
        }

        if (rule.getTimeFrom() == null || rule.getTimeTo() == null) {
            return true;
        }

        boolean afterOrAtStart = !timeNow.isBefore(rule.getTimeFrom()); // now>=from
        boolean beforeOrAtEnd = !timeNow.isAfter(rule.getTimeTo()); // now<=to

        if (!rule.getTimeFrom().isAfter(rule.getTimeTo())) {
            return afterOrAtStart && beforeOrAtEnd;
        }
        return afterOrAtStart || beforeOrAtEnd;
    }

    public EarningRuleDTO save(EarningRuleDTO earningRuleDTO) {
        LOG.debug("Request to save EarningRule : {}", earningRuleDTO);
        EarningRule earningRule = earningRuleMapper.toEntity(earningRuleDTO);
        earningRule = earningRuleRepository.save(earningRule);
        return earningRuleMapper.toDto(earningRule);
    }

    public EarningRuleDTO update(EarningRuleDTO earningRuleDTO) {
        LOG.debug("Request to update EarningRule : {}", earningRuleDTO);
        EarningRule earningRule = earningRuleMapper.toEntity(earningRuleDTO);
        earningRule = earningRuleRepository.save(earningRule);
        return earningRuleMapper.toDto(earningRule);
    }

    public Optional<EarningRuleDTO> partialUpdate(EarningRuleDTO earningRuleDTO) {
        LOG.debug("Request to partially update EarningRule : {}", earningRuleDTO);

        return earningRuleRepository
            .findById(earningRuleDTO.getId())
            .map(existingEarningRule -> {
                earningRuleMapper.partialUpdate(existingEarningRule, earningRuleDTO);

                return existingEarningRule;
            })
            .map(earningRuleRepository::save)
            .map(earningRuleMapper::toDto);
    }

    public Optional<EarningRuleDTO> findOne(Long id) {
        LOG.debug("Request to get EarningRule : {}", id);
        return earningRuleRepository.findOneWithEagerRelationshipsById(id).map(earningRuleMapper::toDto);
    }

    public void delete(Long id) {
        LOG.debug("Request to delete EarningRule : {}", id);
        earningRuleRepository.deleteById(id);
    }
}
