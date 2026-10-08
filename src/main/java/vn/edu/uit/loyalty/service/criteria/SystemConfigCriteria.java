package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.SystemConfig} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.SystemConfigResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /system-configs?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class SystemConfigCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter configKey;

    private StringFilter configValue;

    private InstantFilter updatedAt;

    private LongFilter updatedById;

    private Boolean distinct;

    public SystemConfigCriteria() {}

    public SystemConfigCriteria(SystemConfigCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.configKey = other.optionalConfigKey().map(StringFilter::copy).orElse(null);
        this.configValue = other.optionalConfigValue().map(StringFilter::copy).orElse(null);
        this.updatedAt = other.optionalUpdatedAt().map(InstantFilter::copy).orElse(null);
        this.updatedById = other.optionalUpdatedById().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public SystemConfigCriteria copy() {
        return new SystemConfigCriteria(this);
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

    public StringFilter getConfigKey() {
        return configKey;
    }

    public Optional<StringFilter> optionalConfigKey() {
        return Optional.ofNullable(configKey);
    }

    public StringFilter configKey() {
        if (configKey == null) {
            setConfigKey(new StringFilter());
        }
        return configKey;
    }

    public void setConfigKey(StringFilter configKey) {
        this.configKey = configKey;
    }

    public StringFilter getConfigValue() {
        return configValue;
    }

    public Optional<StringFilter> optionalConfigValue() {
        return Optional.ofNullable(configValue);
    }

    public StringFilter configValue() {
        if (configValue == null) {
            setConfigValue(new StringFilter());
        }
        return configValue;
    }

    public void setConfigValue(StringFilter configValue) {
        this.configValue = configValue;
    }

    public InstantFilter getUpdatedAt() {
        return updatedAt;
    }

    public Optional<InstantFilter> optionalUpdatedAt() {
        return Optional.ofNullable(updatedAt);
    }

    public InstantFilter updatedAt() {
        if (updatedAt == null) {
            setUpdatedAt(new InstantFilter());
        }
        return updatedAt;
    }

    public void setUpdatedAt(InstantFilter updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LongFilter getUpdatedById() {
        return updatedById;
    }

    public Optional<LongFilter> optionalUpdatedById() {
        return Optional.ofNullable(updatedById);
    }

    public LongFilter updatedById() {
        if (updatedById == null) {
            setUpdatedById(new LongFilter());
        }
        return updatedById;
    }

    public void setUpdatedById(LongFilter updatedById) {
        this.updatedById = updatedById;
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
        final SystemConfigCriteria that = (SystemConfigCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(configKey, that.configKey) &&
            Objects.equals(configValue, that.configValue) &&
            Objects.equals(updatedAt, that.updatedAt) &&
            Objects.equals(updatedById, that.updatedById) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, configKey, configValue, updatedAt, updatedById, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "SystemConfigCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalConfigKey().map(f -> "configKey=" + f + ", ").orElse("") +
            optionalConfigValue().map(f -> "configValue=" + f + ", ").orElse("") +
            optionalUpdatedAt().map(f -> "updatedAt=" + f + ", ").orElse("") +
            optionalUpdatedById().map(f -> "updatedById=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
