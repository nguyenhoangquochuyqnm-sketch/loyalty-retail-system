package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;

public record InvoiceItemUpdateRequestDTO(@NotNull Integer quantity) {}
