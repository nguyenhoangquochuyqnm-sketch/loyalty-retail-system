package vn.edu.uit.loyalty.service.dto.request;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;

public record UpdateStoreStatusRequestDTO(
    @NotNull(message = "status is required") StoreStatus status,
    @Nullable Boolean confirm
) implements Serializable {}
