package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

public record CreateMembershipTierRequestDTO(
    @NotBlank(message = "name is required") @Size(max = 255, message = "name must not exceed 255 characters") String name,

    @NotNull(message = "threshold is required") @DecimalMin(value = "0.00", message = "threshold must be at least 0") BigDecimal threshold,

    @NotNull(message = "pointMultiplier is required")
    @DecimalMin(value = "0.00", inclusive = false, message = "pointMultiplier must be greater than 0")
    BigDecimal pointMultiplier,

    @NotNull(message = "evaluationMonths is required") @Positive(message = "evaluationMonths must be positive") Integer evaluationMonths,

    @NotBlank(message = "benefits is required") String benefits,

    @Positive(message = "rankOrder must be positive") Integer rankOrder
) implements Serializable {
    public CreateMembershipTierRequestDTO {
        if (name != null) {
            name = name.trim();
        }
    }
}
