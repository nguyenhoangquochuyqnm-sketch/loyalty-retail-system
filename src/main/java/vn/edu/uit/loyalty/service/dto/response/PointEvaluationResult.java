package vn.edu.uit.loyalty.service.dto.response;

import java.math.BigDecimal;

public record PointEvaluationResult(int pointsEarned, BigDecimal multiplierSnapshot) {}
