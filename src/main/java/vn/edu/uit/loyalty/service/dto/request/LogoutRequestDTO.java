package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequestDTO(@NotBlank(message = "refreshToken is required") String refreshToken, Boolean allDevices) {
    public boolean isAllDevices() {
        return Boolean.TRUE.equals(allDevices);
    }
}
