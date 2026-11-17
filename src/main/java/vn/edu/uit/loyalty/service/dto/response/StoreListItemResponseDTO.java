package vn.edu.uit.loyalty.service.dto.response;

import jakarta.annotation.Nullable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;

public record StoreListItemResponseDTO(
    Long id,
    String name,
    @Nullable String address,
    @Nullable String phone,
    StoreStatus status,
    @Nullable ManagerSummaryDTO manager,
    long cashierCount,
    Instant createdAt
) {
    public record ManagerSummaryDTO(Long id, String name, String email) {
        public static ManagerSummaryDTO fromEntity(UserAccount userAccount) {
            return new ManagerSummaryDTO(userAccount.getId(), userAccount.getName(), userAccount.getEmail());
        }
    }

    public static StoreListItemResponseDTO fromEntity(Store store, @Nullable ManagerSummaryDTO manager, long cashierCount) {
        return new StoreListItemResponseDTO(
            store.getId(),
            store.getName(),
            store.getAddress(),
            store.getPhone(),
            store.getStatus(),
            manager,
            cashierCount,
            store.getCreatedAt()
        );
    }
}
