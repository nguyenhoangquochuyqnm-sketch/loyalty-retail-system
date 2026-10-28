package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;

public record InvoiceItemRequestDTO(
    @NotNull(message = "productId is required") Long productId,
    @NotNull(message = "quantity is required") Integer quantity
) {}
