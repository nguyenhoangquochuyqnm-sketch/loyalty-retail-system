package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;

public record UpdateProductStatusRequestDTO(@NotNull(message = "status is required") ProductStatus status) implements Serializable {}
