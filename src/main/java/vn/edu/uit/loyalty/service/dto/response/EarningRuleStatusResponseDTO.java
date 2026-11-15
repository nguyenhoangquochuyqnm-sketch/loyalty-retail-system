package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

public record EarningRuleStatusResponseDTO(Long id, RuleStatus status) implements Serializable {}
