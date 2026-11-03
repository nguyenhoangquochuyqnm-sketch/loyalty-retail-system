package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ApplyVoucherRequestDTO(@NotNull(message = "voucherCode is required") UUID voucherCode, Boolean replace) {
    public ApplyVoucherRequestDTO {
        if (replace == null) {
            replace = false;
        }
    }
}
