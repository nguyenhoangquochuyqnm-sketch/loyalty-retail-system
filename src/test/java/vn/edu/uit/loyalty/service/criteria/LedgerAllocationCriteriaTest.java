package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class LedgerAllocationCriteriaTest {

    @Test
    void newLedgerAllocationCriteriaHasAllFiltersNullTest() {
        var ledgerAllocationCriteria = new LedgerAllocationCriteria();
        assertThat(ledgerAllocationCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void ledgerAllocationCriteriaFluentMethodsCreatesFiltersTest() {
        var ledgerAllocationCriteria = new LedgerAllocationCriteria();

        setAllFilters(ledgerAllocationCriteria);

        assertThat(ledgerAllocationCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void ledgerAllocationCriteriaCopyCreatesNullFilterTest() {
        var ledgerAllocationCriteria = new LedgerAllocationCriteria();
        var copy = ledgerAllocationCriteria.copy();

        assertThat(ledgerAllocationCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(ledgerAllocationCriteria)
        );
    }

    @Test
    void ledgerAllocationCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var ledgerAllocationCriteria = new LedgerAllocationCriteria();
        setAllFilters(ledgerAllocationCriteria);

        var copy = ledgerAllocationCriteria.copy();

        assertThat(ledgerAllocationCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(ledgerAllocationCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var ledgerAllocationCriteria = new LedgerAllocationCriteria();

        assertThat(ledgerAllocationCriteria).hasToString("LedgerAllocationCriteria{}");
    }

    private static void setAllFilters(LedgerAllocationCriteria ledgerAllocationCriteria) {
        ledgerAllocationCriteria.id();
        ledgerAllocationCriteria.points();
        ledgerAllocationCriteria.spendLedgerId();
        ledgerAllocationCriteria.earnLedgerId();
        ledgerAllocationCriteria.distinct();
    }

    private static Condition<LedgerAllocationCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getPoints()) &&
                condition.apply(criteria.getSpendLedgerId()) &&
                condition.apply(criteria.getEarnLedgerId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<LedgerAllocationCriteria> copyFiltersAre(
        LedgerAllocationCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getPoints(), copy.getPoints()) &&
                condition.apply(criteria.getSpendLedgerId(), copy.getSpendLedgerId()) &&
                condition.apply(criteria.getEarnLedgerId(), copy.getEarnLedgerId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
