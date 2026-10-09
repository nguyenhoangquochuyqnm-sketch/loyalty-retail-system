package vn.edu.uit.loyalty.service.dto;

import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.IdempotencyKey} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class IdempotencyKeyDTO implements Serializable {

    private Long id;

    @NotNull
    private String idKey;

    @Lob
    private String responseSnapshot;

    @NotNull
    private Instant createdAt;

    @NotNull
    private Instant expiresAt;

    @NotNull
    private MemberDTO member;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof IdempotencyKeyDTO)) {
            return false;
        }

        IdempotencyKeyDTO idempotencyKeyDTO = (IdempotencyKeyDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, idempotencyKeyDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "IdempotencyKeyDTO{" +
            "id=" + getId() +
            ", idKey='" + getIdKey() + "'" +
            ", responseSnapshot='" + getResponseSnapshot() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            ", expiresAt='" + getExpiresAt() + "'" +
            ", member=" + getMember() +
            "}";
    }
}
