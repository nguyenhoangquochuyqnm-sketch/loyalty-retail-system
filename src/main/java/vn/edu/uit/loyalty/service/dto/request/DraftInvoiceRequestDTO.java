package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;

public record DraftInvoiceRequestDTO(@NotNull(message = "memberId is required") Long memberId) {}
