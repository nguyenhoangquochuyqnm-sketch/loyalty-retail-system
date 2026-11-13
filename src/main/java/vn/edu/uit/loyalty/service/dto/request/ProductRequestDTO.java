package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

public record ProductRequestDTO(
    @NotBlank(message = "code is required") @Size(max = 255, message = "code must not exceed 255 characters") String code,
    @NotBlank(message = "name is required") @Size(max = 255, message = "name must not exceed 255 characters") String name,
    @NotNull(message = "price is required") @Positive(message = "price must be greater than 0") BigDecimal price,
    @NotNull(message = "categoryId is required") Long categoryId
) implements Serializable {
    public ProductRequestDTO {
        if (code != null) {
            code = code.trim();
        }
        if (name != null) {
            name = name.trim();
        }
    }
}
