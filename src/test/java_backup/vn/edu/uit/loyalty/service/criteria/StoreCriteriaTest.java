package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class StoreCriteriaTest {

    @Test
    void newStoreCriteriaHasAllFiltersNullTest() {
        var storeCriteria = new StoreCriteria();
        assertThat(storeCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void storeCriteriaFluentMethodsCreatesFiltersTest() {
        var storeCriteria = new StoreCriteria();

        setAllFilters(storeCriteria);

        assertThat(storeCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void storeCriteriaCopyCreatesNullFilterTest() {
        var storeCriteria = new StoreCriteria();
        var copy = storeCriteria.copy();

        assertThat(storeCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(storeCriteria)
        );
    }

    @Test
    void storeCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var storeCriteria = new StoreCriteria();
        setAllFilters(storeCriteria);

        var copy = storeCriteria.copy();

        assertThat(storeCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(storeCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var storeCriteria = new StoreCriteria();

        assertThat(storeCriteria).hasToString("StoreCriteria{}");
    }

    private static void setAllFilters(StoreCriteria storeCriteria) {
        storeCriteria.id();
        storeCriteria.name();
        storeCriteria.address();
        storeCriteria.phone();
        storeCriteria.status();
        storeCriteria.createdAt();
        storeCriteria.distinct();
    }

    private static Condition<StoreCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getAddress()) &&
                condition.apply(criteria.getPhone()) &&
                condition.apply(criteria.getStatus()) &&
                condition.apply(criteria.getCreatedAt()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<StoreCriteria> copyFiltersAre(StoreCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getAddress(), copy.getAddress()) &&
                condition.apply(criteria.getPhone(), copy.getPhone()) &&
                condition.apply(criteria.getStatus(), copy.getStatus()) &&
                condition.apply(criteria.getCreatedAt(), copy.getCreatedAt()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
