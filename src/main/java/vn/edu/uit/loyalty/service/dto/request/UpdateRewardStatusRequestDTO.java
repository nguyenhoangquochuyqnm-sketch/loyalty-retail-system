package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;

public record UpdateRewardStatusRequestDTO(@NotNull(message = "status is required") RewardStatus status) implements Serializable {}
