package vn.edu.uit.loyalty.service.dto.response;

import jakarta.annotation.Nullable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;

public record StoreManagerResponseDTO(
    Long id,
    String name,
    String email,
    AccountStatus status,
    Instant createdAt,
    @Nullable StoreSummaryDTO store
) {
    public record StoreSummaryDTO(Long id, String name) {
        public static StoreSummaryDTO fromEntity(Store store) {
            return new StoreSummaryDTO(store.getId(), store.getName());
        }
    }

    public static StoreManagerResponseDTO fromEntity(UserAccount userAccount) {
        Store store = userAccount.getStore();
        StoreSummaryDTO storeSummary = store != null ? StoreSummaryDTO.fromEntity(store) : null;
        return new StoreManagerResponseDTO(
            userAccount.getId(),
            userAccount.getName(),
            userAccount.getEmail(),
            userAccount.getStatus(),
            userAccount.getCreatedAt(),
            storeSummary
        );
    }
}
