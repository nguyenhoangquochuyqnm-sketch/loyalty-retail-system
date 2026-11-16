package vn.edu.uit.loyalty.service.dto.request;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.util.Locale;

public record CreateStoreManagerRequestDTO(
    @NotBlank(message = "name is required") @Size(min = 2, max = 100, message = "name must be between 2 and 100 characters") String name,
    @NotBlank(message = "email is required")
    @Email(message = "Invalid email format")
    @Size(max = 255, message = "email must not exceed 255 characters")
    String email,
    @NotBlank(message = "password is required")
    @Size(min = 8, max = 100, message = "password must be between 8 and 100 characters")
    String password,
    @Nullable Long storeId
) implements Serializable {
    public CreateStoreManagerRequestDTO {
        if (name != null) {
            name = name.trim();
        }
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }
}
