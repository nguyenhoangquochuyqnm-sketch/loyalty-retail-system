package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.OtpVerification} entity.
 */
@Getter
@Setter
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
