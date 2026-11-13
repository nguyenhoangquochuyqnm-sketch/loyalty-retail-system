package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;

public record UpdateCategoryStatusRequestDTO(
    @NotNull(message = "status is required") CategoryStatus status,
    Boolean confirm
) implements Serializable {}
