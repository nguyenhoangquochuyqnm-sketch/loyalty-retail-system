package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;

public record RewardStockResponseDTO(Long id, Integer stockQuantity, Integer previousQuantity, Long version) implements Serializable {}
