package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;

public record StoreStatusResponseDTO(Long id, StoreStatus status) implements Serializable {}
