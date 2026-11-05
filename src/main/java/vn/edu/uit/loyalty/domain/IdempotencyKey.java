package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A IdempotencyKey.
 */
@Entity
@Table(
    name = "idempotency_key",
    uniqueConstraints = { @UniqueConstraint(name = "ux_idempotency_key__id_key_member_id", columnNames = { "id_key", "member_id" }) }
)
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@SuppressWarnings("common-java:DuplicatedBlocks")
public class IdempotencyKey implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "id_key", nullable = false)
    private String idKey;

    @Lob
    @Column(name = "response_snapshot")
    private String responseSnapshot;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @NotNull
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "user", "tier", "wallet" }, allowSetters = true)
    private Member member;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public IdempotencyKey id(Long id) {
        this.setId(id);
        return this;
    }

    public IdempotencyKey idKey(String idKey) {
        this.setIdKey(idKey);
        return this;
    }

    public IdempotencyKey responseSnapshot(String responseSnapshot) {
        this.setResponseSnapshot(responseSnapshot);
        return this;
    }

    public IdempotencyKey createdAt(Instant createdAt) {
        this.setCreatedAt(createdAt);
        return this;
    }

    public IdempotencyKey expiresAt(Instant expiresAt) {
        this.setExpiresAt(expiresAt);
        return this;
    }

    public IdempotencyKey member(Member member) {
        this.setMember(member);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof IdempotencyKey)) {
            return false;
        }
        return getId() != null && getId().equals(((IdempotencyKey) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "IdempotencyKey{" +
            "id=" + getId() +
            ", idKey='" + getIdKey() + "'" +
            ", responseSnapshot='" + getResponseSnapshot() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            ", expiresAt='" + getExpiresAt() + "'" +
            "}";
    }
}
