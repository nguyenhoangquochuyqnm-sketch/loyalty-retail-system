package vn.edu.uit.loyalty.service.dto.response;

import java.math.BigDecimal;
import java.util.List;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;

public record PointEvaluationResult(int pointsEarned, BigDecimal multiplierSnapshot, List<InvoiceRuleHit> ruleHits) {}
