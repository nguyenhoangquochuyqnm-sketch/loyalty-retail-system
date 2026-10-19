package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResendOtpRequestDTO(@NotBlank @Email String email) {}
