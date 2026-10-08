package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.OtpVerification} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class OtpVerificationDTO implements Serializable {

    private Long id;

    @NotNull
    private String email;

    @NotNull
    private String name;

    @NotNull
    private String passwordHash;

    @NotNull
    private String otpHash;

    @NotNull
    private Integer attempts;

    @NotNull
    private Instant expiresAt;

    private Instant consumedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public void setOtpHash(String otpHash) {
        this.otpHash = otpHash;
    }

    public Integer getAttempts() {
        return attempts;
    }

    public void setAttempts(Integer attempts) {
        this.attempts = attempts;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }

    public void setConsumedAt(Instant consumedAt) {
        this.consumedAt = consumedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OtpVerificationDTO)) {
            return false;
        }

        OtpVerificationDTO otpVerificationDTO = (OtpVerificationDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, otpVerificationDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "OtpVerificationDTO{" +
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
