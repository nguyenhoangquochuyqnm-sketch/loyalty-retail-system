package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RewardResponseDTO(
    Long id,
    String name,
    String description,
    DiscountType discountType,
    BigDecimal discountValue,
    BigDecimal minInvoiceAmount,
    Integer pointsRequired,
    Integer stockQuantity,
    Integer validityDays,
    RewardStatus status,
    Long version
) implements Serializable {
    public static RewardResponseDTO fromEntity(Reward reward, boolean isAdmin) {
        if (reward == null) {
            return null;
        }
        return new RewardResponseDTO(
            reward.getId(),
            reward.getName(),
            reward.getDescription(),
            reward.getDiscountType(),
            reward.getDiscountValue() != null ? reward.getDiscountValue() : BigDecimal.ZERO,
            reward.getMinInvoiceAmount() != null ? reward.getMinInvoiceAmount() : BigDecimal.ZERO,
            reward.getPointsRequired(),
            reward.getStockQuantity(),
            reward.getValidityDays(),
            reward.getStatus(),
            isAdmin ? (reward.getVersion() != null ? reward.getVersion() : 0L) : null
        );
    }
}
