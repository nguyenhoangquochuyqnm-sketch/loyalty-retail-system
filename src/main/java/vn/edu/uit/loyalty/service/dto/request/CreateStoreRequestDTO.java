package vn.edu.uit.loyalty.service.dto.request;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

public record CreateStoreRequestDTO(
    @NotBlank(message = "name is required") @Size(max = 255, message = "name must not exceed 255 characters") String name,
    @NotBlank(message = "address is required") @Size(max = 255, message = "address must not exceed 255 characters") String address,
    @NotBlank(message = "phone is required") @Size(max = 50, message = "phone must not exceed 50 characters") String phone,
    @Nullable Long managerId
) implements Serializable {
    public CreateStoreRequestDTO {
        if (name != null) {
            name = name.trim();
        }
        if (address != null) {
            address = address.trim();
        }
        if (phone != null) {
            phone = phone.trim();
        }
    }
}
