package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateRewardStockRequestDTO(
    @NotNull(message = "delta is required") Integer delta,

    @NotBlank(message = "reason is required") @Size(max = 255, message = "reason must not exceed 255 characters") String reason,

    @NotNull(message = "version is required") Long version
) {
    public UpdateRewardStockRequestDTO {
        if (reason != null) {
            reason = reason.trim();
        }
    }
}
