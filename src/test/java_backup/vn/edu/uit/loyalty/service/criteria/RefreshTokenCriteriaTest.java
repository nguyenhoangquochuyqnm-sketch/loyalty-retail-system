package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class RefreshTokenCriteriaTest {

    @Test
    void newRefreshTokenCriteriaHasAllFiltersNullTest() {
        var refreshTokenCriteria = new RefreshTokenCriteria();
        assertThat(refreshTokenCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void refreshTokenCriteriaFluentMethodsCreatesFiltersTest() {
        var refreshTokenCriteria = new RefreshTokenCriteria();

        setAllFilters(refreshTokenCriteria);

        assertThat(refreshTokenCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void refreshTokenCriteriaCopyCreatesNullFilterTest() {
        var refreshTokenCriteria = new RefreshTokenCriteria();
        var copy = refreshTokenCriteria.copy();

        assertThat(refreshTokenCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(refreshTokenCriteria)
        );
    }

    @Test
    void refreshTokenCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var refreshTokenCriteria = new RefreshTokenCriteria();
        setAllFilters(refreshTokenCriteria);

        var copy = refreshTokenCriteria.copy();

        assertThat(refreshTokenCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(refreshTokenCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var refreshTokenCriteria = new RefreshTokenCriteria();

        assertThat(refreshTokenCriteria).hasToString("RefreshTokenCriteria{}");
    }

    private static void setAllFilters(RefreshTokenCriteria refreshTokenCriteria) {
        refreshTokenCriteria.id();
        refreshTokenCriteria.tokenHash();
        refreshTokenCriteria.expiresAt();
        refreshTokenCriteria.revokedAt();
        refreshTokenCriteria.userId();
        refreshTokenCriteria.distinct();
    }

    private static Condition<RefreshTokenCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getTokenHash()) &&
                condition.apply(criteria.getExpiresAt()) &&
                condition.apply(criteria.getRevokedAt()) &&
                condition.apply(criteria.getUserId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<RefreshTokenCriteria> copyFiltersAre(
        RefreshTokenCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getTokenHash(), copy.getTokenHash()) &&
                condition.apply(criteria.getExpiresAt(), copy.getExpiresAt()) &&
                condition.apply(criteria.getRevokedAt(), copy.getRevokedAt()) &&
                condition.apply(criteria.getUserId(), copy.getUserId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
