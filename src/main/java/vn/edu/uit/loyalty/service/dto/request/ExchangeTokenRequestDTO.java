package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ExchangeTokenRequestDTO(@NotBlank String refreshToken) {}
