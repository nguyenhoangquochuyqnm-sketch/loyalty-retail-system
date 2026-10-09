package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class IdempotencyKeyCriteriaTest {

    @Test
    void newIdempotencyKeyCriteriaHasAllFiltersNullTest() {
        var idempotencyKeyCriteria = new IdempotencyKeyCriteria();
        assertThat(idempotencyKeyCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void idempotencyKeyCriteriaFluentMethodsCreatesFiltersTest() {
        var idempotencyKeyCriteria = new IdempotencyKeyCriteria();

        setAllFilters(idempotencyKeyCriteria);

        assertThat(idempotencyKeyCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void idempotencyKeyCriteriaCopyCreatesNullFilterTest() {
        var idempotencyKeyCriteria = new IdempotencyKeyCriteria();
        var copy = idempotencyKeyCriteria.copy();

        assertThat(idempotencyKeyCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(idempotencyKeyCriteria)
        );
    }

    @Test
    void idempotencyKeyCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var idempotencyKeyCriteria = new IdempotencyKeyCriteria();
        setAllFilters(idempotencyKeyCriteria);

        var copy = idempotencyKeyCriteria.copy();

        assertThat(idempotencyKeyCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(idempotencyKeyCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var idempotencyKeyCriteria = new IdempotencyKeyCriteria();

        assertThat(idempotencyKeyCriteria).hasToString("IdempotencyKeyCriteria{}");
    }

    private static void setAllFilters(IdempotencyKeyCriteria idempotencyKeyCriteria) {
        idempotencyKeyCriteria.id();
        idempotencyKeyCriteria.idKey();
        idempotencyKeyCriteria.createdAt();
        idempotencyKeyCriteria.expiresAt();
        idempotencyKeyCriteria.memberId();
        idempotencyKeyCriteria.distinct();
    }

    private static Condition<IdempotencyKeyCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getIdKey()) &&
                condition.apply(criteria.getCreatedAt()) &&
                condition.apply(criteria.getExpiresAt()) &&
                condition.apply(criteria.getMemberId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<IdempotencyKeyCriteria> copyFiltersAre(
        IdempotencyKeyCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getIdKey(), copy.getIdKey()) &&
                condition.apply(criteria.getCreatedAt(), copy.getCreatedAt()) &&
                condition.apply(criteria.getExpiresAt(), copy.getExpiresAt()) &&
                condition.apply(criteria.getMemberId(), copy.getMemberId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
