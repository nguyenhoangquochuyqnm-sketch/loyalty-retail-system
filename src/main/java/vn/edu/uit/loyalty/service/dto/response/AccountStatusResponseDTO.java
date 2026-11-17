package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;

public record AccountStatusResponseDTO(Long id, AccountStatus status) implements Serializable {}
