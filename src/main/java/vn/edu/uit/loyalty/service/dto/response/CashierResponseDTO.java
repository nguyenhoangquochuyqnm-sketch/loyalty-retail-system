package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.annotation.Nullable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;

public record CashierResponseDTO(
    Long id,
    String name,
    String email,
    AccountStatus status,
    @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable Instant createdAt
) {
    public static CashierResponseDTO fromEntity(UserAccount userAccount) {
        return new CashierResponseDTO(
            userAccount.getId(),
            userAccount.getName(),
            userAccount.getEmail(),
            userAccount.getStatus(),
            userAccount.getCreatedAt()
        );
    }

    public static CashierResponseDTO fromCreatedEntity(UserAccount userAccount) {
        return new CashierResponseDTO(userAccount.getId(), userAccount.getName(), userAccount.getEmail(), userAccount.getStatus(), null);
    }
}
