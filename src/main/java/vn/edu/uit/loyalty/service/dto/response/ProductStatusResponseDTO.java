package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;

public record ProductStatusResponseDTO(Long id, ProductStatus status) implements Serializable {}
