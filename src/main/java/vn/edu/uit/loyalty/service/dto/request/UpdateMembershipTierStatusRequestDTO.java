package vn.edu.uit.loyalty.service.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

public record UpdateMembershipTierStatusRequestDTO(
    @NotNull(message = "isActive is required") @JsonProperty("isActive") Boolean isActive
) implements Serializable {}
