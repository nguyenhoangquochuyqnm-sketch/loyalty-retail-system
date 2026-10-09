package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.OtpVerification} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.OtpVerificationResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /otp-verifications?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class OtpVerificationCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter email;

    private StringFilter name;

    private StringFilter passwordHash;

    private StringFilter otpHash;

    private IntegerFilter attempts;

    private InstantFilter expiresAt;

    private InstantFilter consumedAt;

    private Boolean distinct;

    public OtpVerificationCriteria() {}

    public OtpVerificationCriteria(OtpVerificationCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.email = other.optionalEmail().map(StringFilter::copy).orElse(null);
        this.name = other.optionalName().map(StringFilter::copy).orElse(null);
        this.passwordHash = other.optionalPasswordHash().map(StringFilter::copy).orElse(null);
        this.otpHash = other.optionalOtpHash().map(StringFilter::copy).orElse(null);
        this.attempts = other.optionalAttempts().map(IntegerFilter::copy).orElse(null);
        this.expiresAt = other.optionalExpiresAt().map(InstantFilter::copy).orElse(null);
        this.consumedAt = other.optionalConsumedAt().map(InstantFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public OtpVerificationCriteria copy() {
        return new OtpVerificationCriteria(this);
    }

    public LongFilter getId() {
        return id;
    }

    public Optional<LongFilter> optionalId() {
        return Optional.ofNullable(id);
    }

    public LongFilter id() {
        if (id == null) {
            setId(new LongFilter());
        }
        return id;
    }

    public void setId(LongFilter id) {
        this.id = id;
    }

    public StringFilter getEmail() {
        return email;
    }

    public Optional<StringFilter> optionalEmail() {
        return Optional.ofNullable(email);
    }

    public StringFilter email() {
        if (email == null) {
            setEmail(new StringFilter());
        }
        return email;
    }

    public void setEmail(StringFilter email) {
        this.email = email;
    }

    public StringFilter getName() {
        return name;
    }

    public Optional<StringFilter> optionalName() {
        return Optional.ofNullable(name);
    }

    public StringFilter name() {
        if (name == null) {
            setName(new StringFilter());
        }
        return name;
    }

    public void setName(StringFilter name) {
        this.name = name;
    }

    public StringFilter getPasswordHash() {
        return passwordHash;
    }

    public Optional<StringFilter> optionalPasswordHash() {
        return Optional.ofNullable(passwordHash);
    }

    public StringFilter passwordHash() {
        if (passwordHash == null) {
            setPasswordHash(new StringFilter());
        }
        return passwordHash;
    }

    public void setPasswordHash(StringFilter passwordHash) {
        this.passwordHash = passwordHash;
    }

    public StringFilter getOtpHash() {
        return otpHash;
    }

    public Optional<StringFilter> optionalOtpHash() {
        return Optional.ofNullable(otpHash);
    }

    public StringFilter otpHash() {
        if (otpHash == null) {
            setOtpHash(new StringFilter());
        }
        return otpHash;
    }

    public void setOtpHash(StringFilter otpHash) {
        this.otpHash = otpHash;
    }

    public IntegerFilter getAttempts() {
        return attempts;
    }

    public Optional<IntegerFilter> optionalAttempts() {
        return Optional.ofNullable(attempts);
    }

    public IntegerFilter attempts() {
        if (attempts == null) {
            setAttempts(new IntegerFilter());
        }
        return attempts;
    }

    public void setAttempts(IntegerFilter attempts) {
        this.attempts = attempts;
    }

    public InstantFilter getExpiresAt() {
        return expiresAt;
    }

    public Optional<InstantFilter> optionalExpiresAt() {
        return Optional.ofNullable(expiresAt);
    }

    public InstantFilter expiresAt() {
        if (expiresAt == null) {
            setExpiresAt(new InstantFilter());
        }
        return expiresAt;
    }

    public void setExpiresAt(InstantFilter expiresAt) {
        this.expiresAt = expiresAt;
    }

    public InstantFilter getConsumedAt() {
        return consumedAt;
    }

    public Optional<InstantFilter> optionalConsumedAt() {
        return Optional.ofNullable(consumedAt);
    }

    public InstantFilter consumedAt() {
        if (consumedAt == null) {
            setConsumedAt(new InstantFilter());
        }
        return consumedAt;
    }

    public void setConsumedAt(InstantFilter consumedAt) {
        this.consumedAt = consumedAt;
    }

    public Boolean getDistinct() {
        return distinct;
    }

    public Optional<Boolean> optionalDistinct() {
        return Optional.ofNullable(distinct);
    }

    public Boolean distinct() {
        if (distinct == null) {
            setDistinct(true);
        }
        return distinct;
    }

    public void setDistinct(Boolean distinct) {
        this.distinct = distinct;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final OtpVerificationCriteria that = (OtpVerificationCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(email, that.email) &&
            Objects.equals(name, that.name) &&
            Objects.equals(passwordHash, that.passwordHash) &&
            Objects.equals(otpHash, that.otpHash) &&
            Objects.equals(attempts, that.attempts) &&
            Objects.equals(expiresAt, that.expiresAt) &&
            Objects.equals(consumedAt, that.consumedAt) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email, name, passwordHash, otpHash, attempts, expiresAt, consumedAt, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "OtpVerificationCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalEmail().map(f -> "email=" + f + ", ").orElse("") +
            optionalName().map(f -> "name=" + f + ", ").orElse("") +
            optionalPasswordHash().map(f -> "passwordHash=" + f + ", ").orElse("") +
            optionalOtpHash().map(f -> "otpHash=" + f + ", ").orElse("") +
            optionalAttempts().map(f -> "attempts=" + f + ", ").orElse("") +
            optionalExpiresAt().map(f -> "expiresAt=" + f + ", ").orElse("") +
            optionalConsumedAt().map(f -> "consumedAt=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
