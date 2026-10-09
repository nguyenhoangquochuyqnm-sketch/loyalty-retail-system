package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.UserAccount} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class UserAccountDTO implements Serializable {

    private Long id;

    @NotNull
    private String email;

    @NotNull
    private String passwordHash;

    @NotNull
    private String name;

    @NotNull
    private Role role;

    @NotNull
    private AccountStatus status;

    @NotNull
    private Boolean emailVerified;

    @NotNull
    private Instant createdAt;

    private StoreDTO store;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserAccountDTO)) {
            return false;
        }

        UserAccountDTO userAccountDTO = (UserAccountDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, userAccountDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "UserAccountDTO{" +
            "id=" + getId() +
            ", email='" + getEmail() + "'" +
            ", passwordHash='" + getPasswordHash() + "'" +
            ", name='" + getName() + "'" +
            ", role='" + getRole() + "'" +
            ", status='" + getStatus() + "'" +
            ", emailVerified='" + getEmailVerified() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            ", store=" + getStore() +
            "}";
    }
}
