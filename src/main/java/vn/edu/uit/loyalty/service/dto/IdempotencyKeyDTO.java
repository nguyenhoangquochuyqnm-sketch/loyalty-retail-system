package vn.edu.uit.loyalty.service.dto;

import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.IdempotencyKey} entity.
 */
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIdKey() {
        return idKey;
    }

    public void setIdKey(String idKey) {
        this.idKey = idKey;
    }

    public String getResponseSnapshot() {
        return responseSnapshot;
    }

    public void setResponseSnapshot(String responseSnapshot) {
        this.responseSnapshot = responseSnapshot;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public MemberDTO getMember() {
        return member;
    }

    public void setMember(MemberDTO member) {
        this.member = member;
    }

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
