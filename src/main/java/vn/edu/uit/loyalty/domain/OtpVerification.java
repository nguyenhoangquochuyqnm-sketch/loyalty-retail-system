package vn.edu.uit.loyalty.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A OtpVerification.
 */
@Entity
@Table(name = "otp_verification")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class OtpVerification implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "email", nullable = false)
    private String email;

    @NotNull
    @Column(name = "name", nullable = false)
    private String name;

    @NotNull
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @NotNull
    @Column(name = "otp_hash", nullable = false)
    private String otpHash;

    @NotNull
    @Column(name = "attempts", nullable = false)
    private Integer attempts;

    @NotNull
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public OtpVerification id(Long id) {
        this.setId(id);
        return this;
    }

    public OtpVerification email(String email) {
        this.setEmail(email);
        return this;
    }

    public OtpVerification name(String name) {
        this.setName(name);
        return this;
    }

    public OtpVerification passwordHash(String passwordHash) {
        this.setPasswordHash(passwordHash);
        return this;
    }

    public OtpVerification otpHash(String otpHash) {
        this.setOtpHash(otpHash);
        return this;
    }

    public OtpVerification attempts(Integer attempts) {
        this.setAttempts(attempts);
        return this;
    }

    public OtpVerification expiresAt(Instant expiresAt) {
        this.setExpiresAt(expiresAt);
        return this;
    }

    public OtpVerification consumedAt(Instant consumedAt) {
        this.setConsumedAt(consumedAt);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OtpVerification)) {
            return false;
        }
        return getId() != null && getId().equals(((OtpVerification) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "OtpVerification{" +
            "id=" + getId() +
            ", email='" + getEmail() + "'" +
            ", name='" + getName() + "'" +
            ", passwordHash='" + getPasswordHash() + "'" +
            ", otpHash='" + getOtpHash() + "'" +
            ", attempts=" + getAttempts() +
            ", expiresAt='" + getExpiresAt() + "'" +
            ", consumedAt='" + getConsumedAt() + "'" +
            "}";
    }
}
