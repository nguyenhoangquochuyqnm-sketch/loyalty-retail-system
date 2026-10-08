package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.RefreshToken} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class RefreshTokenDTO implements Serializable {

    private Long id;

    @NotNull
    private String tokenHash;

    @NotNull
    private Instant expiresAt;

    private Instant revokedAt;

    @NotNull
    private UserAccountDTO user;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }

    public UserAccountDTO getUser() {
        return user;
    }

    public void setUser(UserAccountDTO user) {
        this.user = user;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RefreshTokenDTO)) {
            return false;
        }

        RefreshTokenDTO refreshTokenDTO = (RefreshTokenDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, refreshTokenDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "RefreshTokenDTO{" +
            "id=" + getId() +
            ", tokenHash='" + getTokenHash() + "'" +
            ", expiresAt='" + getExpiresAt() + "'" +
            ", revokedAt='" + getRevokedAt() + "'" +
            ", user=" + getUser() +
            "}";
    }
}
