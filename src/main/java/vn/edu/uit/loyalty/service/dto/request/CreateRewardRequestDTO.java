package vn.edu.uit.loyalty.service.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;

public record CreateRewardRequestDTO(
    @NotBlank(message = "name is required") @Size(max = 255, message = "name must not exceed 255 characters") String name,

    String description,

    @NotNull(message = "discountType is required") DiscountType discountType,

    @NotNull(message = "discountValue is required")
    @DecimalMin(value = "0.00", inclusive = false, message = "discountValue must be greater than 0")
    BigDecimal discountValue,

    @DecimalMin(value = "0.00", message = "minInvoiceAmount must be at least 0") BigDecimal minInvoiceAmount,

    @NotNull(message = "pointsRequired is required") @Positive(message = "pointsRequired must be positive") Integer pointsRequired,

    @NotNull(message = "stockQuantity is required") @Min(value = 0, message = "stockQuantity must be at least 0") Integer stockQuantity,

    @NotNull(message = "validityDays is required") @Positive(message = "validityDays must be positive") Integer validityDays
) {
    public CreateRewardRequestDTO {
        if (name != null) name = name.trim();
        if (minInvoiceAmount == null) minInvoiceAmount = BigDecimal.ZERO;
    }

    @JsonIgnore
    @AssertTrue(message = "discountValue must be at most 100 for PERCENT discount type")
    public boolean isDiscountValueValidForPercent() {
        return discountType != DiscountType.PERCENT || discountValue == null || discountValue.compareTo(BigDecimal.valueOf(100)) <= 0;
    }
}
