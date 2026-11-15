package vn.edu.uit.loyalty.service.dto.request;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

public record UpdateEarningRuleStatusRequestDTO(@NotNull(message = "status is required") RuleStatus status) implements Serializable {}
