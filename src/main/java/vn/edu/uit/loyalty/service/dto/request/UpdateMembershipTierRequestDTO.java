package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

public record UpdateMembershipTierRequestDTO(
    @NotNull(message = "threshold is required") @DecimalMin(value = "0.00", message = "threshold must be at least 0") BigDecimal threshold,

    @NotNull(message = "pointMultiplier is required")
    @DecimalMin(value = "0.00", inclusive = false, message = "pointMultiplier must be greater than 0")
    BigDecimal pointMultiplier,

    @NotBlank(message = "benefits is required") String benefits,

    @NotNull(message = "version is required") Long version,

    Boolean confirm
) implements Serializable {}
