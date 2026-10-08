package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class OtpVerificationCriteriaTest {

    @Test
    void newOtpVerificationCriteriaHasAllFiltersNullTest() {
        var otpVerificationCriteria = new OtpVerificationCriteria();
        assertThat(otpVerificationCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void otpVerificationCriteriaFluentMethodsCreatesFiltersTest() {
        var otpVerificationCriteria = new OtpVerificationCriteria();

        setAllFilters(otpVerificationCriteria);

        assertThat(otpVerificationCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void otpVerificationCriteriaCopyCreatesNullFilterTest() {
        var otpVerificationCriteria = new OtpVerificationCriteria();
        var copy = otpVerificationCriteria.copy();

        assertThat(otpVerificationCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(otpVerificationCriteria)
        );
    }

    @Test
    void otpVerificationCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var otpVerificationCriteria = new OtpVerificationCriteria();
        setAllFilters(otpVerificationCriteria);

        var copy = otpVerificationCriteria.copy();

        assertThat(otpVerificationCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(otpVerificationCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var otpVerificationCriteria = new OtpVerificationCriteria();

        assertThat(otpVerificationCriteria).hasToString("OtpVerificationCriteria{}");
    }

    private static void setAllFilters(OtpVerificationCriteria otpVerificationCriteria) {
        otpVerificationCriteria.id();
        otpVerificationCriteria.email();
        otpVerificationCriteria.name();
        otpVerificationCriteria.passwordHash();
        otpVerificationCriteria.otpHash();
        otpVerificationCriteria.attempts();
        otpVerificationCriteria.expiresAt();
        otpVerificationCriteria.consumedAt();
        otpVerificationCriteria.distinct();
    }

    private static Condition<OtpVerificationCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getEmail()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getPasswordHash()) &&
                condition.apply(criteria.getOtpHash()) &&
                condition.apply(criteria.getAttempts()) &&
                condition.apply(criteria.getExpiresAt()) &&
                condition.apply(criteria.getConsumedAt()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<OtpVerificationCriteria> copyFiltersAre(
        OtpVerificationCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getEmail(), copy.getEmail()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getPasswordHash(), copy.getPasswordHash()) &&
                condition.apply(criteria.getOtpHash(), copy.getOtpHash()) &&
                condition.apply(criteria.getAttempts(), copy.getAttempts()) &&
                condition.apply(criteria.getExpiresAt(), copy.getExpiresAt()) &&
                condition.apply(criteria.getConsumedAt(), copy.getConsumedAt()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
