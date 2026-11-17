package vn.edu.uit.loyalty.service.dto.response;

import jakarta.annotation.Nullable;
import java.io.Serializable;

public record AssignStoreManagerResponseDTO(Long id, @Nullable Long storeId, String message) implements Serializable {}
