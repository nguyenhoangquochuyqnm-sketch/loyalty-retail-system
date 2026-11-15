package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;

public record CategoryStatusResponseDTO(Long id, CategoryStatus status) implements Serializable {}
