package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;

public record IdentifyMemberRequestDTO(@NotBlank(message = "qrCode is required") String qrCode) {}
