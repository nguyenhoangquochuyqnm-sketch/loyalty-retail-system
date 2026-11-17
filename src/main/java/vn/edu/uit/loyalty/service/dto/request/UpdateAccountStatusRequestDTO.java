package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;

public record UpdateAccountStatusRequestDTO(@NotNull(message = "status is required") AccountStatus status) implements Serializable {}
