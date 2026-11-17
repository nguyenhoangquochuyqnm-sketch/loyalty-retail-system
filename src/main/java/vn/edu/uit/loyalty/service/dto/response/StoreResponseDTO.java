package vn.edu.uit.loyalty.service.dto.response;

import jakarta.annotation.Nullable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;

public record StoreResponseDTO(
    Long id,
    String name,
    @Nullable String address,
    @Nullable String phone,
    StoreStatus status,
    Instant createdAt
) {
    public static StoreResponseDTO fromEntity(Store store) {
        return new StoreResponseDTO(
            store.getId(),
            store.getName(),
            store.getAddress(),
            store.getPhone(),
            store.getStatus(),
            store.getCreatedAt()
        );
    }
}
