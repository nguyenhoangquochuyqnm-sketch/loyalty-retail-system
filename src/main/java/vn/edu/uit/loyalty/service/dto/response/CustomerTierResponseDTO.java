package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record CustomerTierResponseDTO(TierInfo tier, ProgressInfo progress, boolean downgradeWarning) implements Serializable {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record TierInfo(Long id, String name, Integer rankOrder, BigDecimal pointMultiplier, String benefits) implements Serializable {}

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record ProgressInfo(
        BigDecimal currentSpending,
        String nextTierName,
        BigDecimal nextTierThreshold,
        Integer evaluationPeriodMonths
    ) implements Serializable {}
}
