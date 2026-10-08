package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class EarningRuleCriteriaTest {

    @Test
    void newEarningRuleCriteriaHasAllFiltersNullTest() {
        var earningRuleCriteria = new EarningRuleCriteria();
        assertThat(earningRuleCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void earningRuleCriteriaFluentMethodsCreatesFiltersTest() {
        var earningRuleCriteria = new EarningRuleCriteria();

        setAllFilters(earningRuleCriteria);

        assertThat(earningRuleCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void earningRuleCriteriaCopyCreatesNullFilterTest() {
        var earningRuleCriteria = new EarningRuleCriteria();
        var copy = earningRuleCriteria.copy();

        assertThat(earningRuleCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(earningRuleCriteria)
        );
    }

    @Test
    void earningRuleCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var earningRuleCriteria = new EarningRuleCriteria();
        setAllFilters(earningRuleCriteria);

        var copy = earningRuleCriteria.copy();

        assertThat(earningRuleCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(earningRuleCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var earningRuleCriteria = new EarningRuleCriteria();

        assertThat(earningRuleCriteria).hasToString("EarningRuleCriteria{}");
    }

    private static void setAllFilters(EarningRuleCriteria earningRuleCriteria) {
        earningRuleCriteria.id();
        earningRuleCriteria.name();
        earningRuleCriteria.amountPerPoint();
        earningRuleCriteria.timeFrom();
        earningRuleCriteria.timeTo();
        earningRuleCriteria.validFrom();
        earningRuleCriteria.validTo();
        earningRuleCriteria.status();
        earningRuleCriteria.version();
        earningRuleCriteria.categoryId();
        earningRuleCriteria.distinct();
    }

    private static Condition<EarningRuleCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getAmountPerPoint()) &&
                condition.apply(criteria.getTimeFrom()) &&
                condition.apply(criteria.getTimeTo()) &&
                condition.apply(criteria.getValidFrom()) &&
                condition.apply(criteria.getValidTo()) &&
                condition.apply(criteria.getStatus()) &&
                condition.apply(criteria.getVersion()) &&
                condition.apply(criteria.getCategoryId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<EarningRuleCriteria> copyFiltersAre(EarningRuleCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getAmountPerPoint(), copy.getAmountPerPoint()) &&
                condition.apply(criteria.getTimeFrom(), copy.getTimeFrom()) &&
                condition.apply(criteria.getTimeTo(), copy.getTimeTo()) &&
                condition.apply(criteria.getValidFrom(), copy.getValidFrom()) &&
                condition.apply(criteria.getValidTo(), copy.getValidTo()) &&
                condition.apply(criteria.getStatus(), copy.getStatus()) &&
                condition.apply(criteria.getVersion(), copy.getVersion()) &&
                condition.apply(criteria.getCategoryId(), copy.getCategoryId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
