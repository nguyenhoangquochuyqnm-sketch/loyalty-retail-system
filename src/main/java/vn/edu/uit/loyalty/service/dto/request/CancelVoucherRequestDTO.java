package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

public record CancelVoucherRequestDTO(
    @NotBlank(message = "reason is required") @Size(max = 255, message = "reason must not exceed 255 characters") String reason
) implements Serializable {
    public CancelVoucherRequestDTO {
        if (reason != null) {
            reason = reason.trim();
        }
    }
}
