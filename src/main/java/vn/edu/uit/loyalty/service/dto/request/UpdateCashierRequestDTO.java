package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

public record UpdateCashierRequestDTO(
    @NotBlank(message = "name is required") @Size(min = 2, max = 100, message = "name must be between 2 and 100 characters") String name
) implements Serializable {
    public UpdateCashierRequestDTO {
        if (name != null) {
            name = name.trim();
        }
    }
}
