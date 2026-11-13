package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

public record CategoryRequestDTO(
    @NotBlank(message = "name is required") @Size(max = 255, message = "name must not exceed 255 characters") String name
) implements Serializable {
    public CategoryRequestDTO {
        if (name != null) {
            name = name.trim();
        }
    }
}
