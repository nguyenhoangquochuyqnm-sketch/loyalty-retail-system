package vn.edu.uit.loyalty.service.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record UpdateEarningRuleRequestDTO(
    @NotBlank(message = "name is required") @Size(max = 255, message = "name must not exceed 255 characters") String name,
    @NotNull(message = "amountPerPoint is required") @Positive(message = "amountPerPoint must be greater than 0") BigDecimal amountPerPoint,
    Long categoryId,
    @JsonFormat(pattern = "HH:mm") LocalTime timeFrom,
    @JsonFormat(pattern = "HH:mm") LocalTime timeTo,
    @NotNull(message = "validFrom is required") LocalDate validFrom,
    @NotNull(message = "validTo is required") LocalDate validTo,
    @NotNull(message = "version is required") Long version
) implements Serializable {
    public UpdateEarningRuleRequestDTO {
        if (name != null) {
            name = name.trim();
        }
    }
}
