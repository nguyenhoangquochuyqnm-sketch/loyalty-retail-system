package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

public record EarningRuleResponseDTO(
    Long id,
    String name,
    BigDecimal amountPerPoint,
    Long categoryId,
    String categoryName,
    @JsonFormat(pattern = "HH:mm") LocalTime timeFrom,
    @JsonFormat(pattern = "HH:mm") LocalTime timeTo,
    LocalDate validFrom,
    LocalDate validTo,
    RuleStatus status,
    Long version
) implements Serializable {
    public static EarningRuleResponseDTO fromEntity(EarningRule rule) {
        ProductCategory category = rule.getCategory();
        Long catId = category != null ? category.getId() : null;
        String catName = category != null ? category.getName() : null;
        return new EarningRuleResponseDTO(
            rule.getId(),
            rule.getName(),
            rule.getAmountPerPoint().setScale(0, RoundingMode.HALF_UP),
            catId,
            catName,
            rule.getTimeFrom(),
            rule.getTimeTo(),
            rule.getValidFrom(),
            rule.getValidTo(),
            rule.getStatus(),
            rule.getVersion() != null ? rule.getVersion() : 0L
        );
    }
}
