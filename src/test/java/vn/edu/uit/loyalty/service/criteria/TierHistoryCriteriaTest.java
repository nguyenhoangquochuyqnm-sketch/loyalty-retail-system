package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class TierHistoryCriteriaTest {

    @Test
    void newTierHistoryCriteriaHasAllFiltersNullTest() {
        var tierHistoryCriteria = new TierHistoryCriteria();
        assertThat(tierHistoryCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void tierHistoryCriteriaFluentMethodsCreatesFiltersTest() {
        var tierHistoryCriteria = new TierHistoryCriteria();

        setAllFilters(tierHistoryCriteria);

        assertThat(tierHistoryCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void tierHistoryCriteriaCopyCreatesNullFilterTest() {
        var tierHistoryCriteria = new TierHistoryCriteria();
        var copy = tierHistoryCriteria.copy();

        assertThat(tierHistoryCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(tierHistoryCriteria)
        );
    }

    @Test
    void tierHistoryCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var tierHistoryCriteria = new TierHistoryCriteria();
        setAllFilters(tierHistoryCriteria);

        var copy = tierHistoryCriteria.copy();

        assertThat(tierHistoryCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(tierHistoryCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var tierHistoryCriteria = new TierHistoryCriteria();

        assertThat(tierHistoryCriteria).hasToString("TierHistoryCriteria{}");
    }

    private static void setAllFilters(TierHistoryCriteria tierHistoryCriteria) {
        tierHistoryCriteria.id();
        tierHistoryCriteria.reason();
        tierHistoryCriteria.periodSpending();
        tierHistoryCriteria.changedAt();
        tierHistoryCriteria.memberId();
        tierHistoryCriteria.fromTierId();
        tierHistoryCriteria.toTierId();
        tierHistoryCriteria.distinct();
    }

    private static Condition<TierHistoryCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getReason()) &&
                condition.apply(criteria.getPeriodSpending()) &&
                condition.apply(criteria.getChangedAt()) &&
                condition.apply(criteria.getMemberId()) &&
                condition.apply(criteria.getFromTierId()) &&
                condition.apply(criteria.getToTierId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<TierHistoryCriteria> copyFiltersAre(TierHistoryCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getReason(), copy.getReason()) &&
                condition.apply(criteria.getPeriodSpending(), copy.getPeriodSpending()) &&
                condition.apply(criteria.getChangedAt(), copy.getChangedAt()) &&
                condition.apply(criteria.getMemberId(), copy.getMemberId()) &&
                condition.apply(criteria.getFromTierId(), copy.getFromTierId()) &&
                condition.apply(criteria.getToTierId(), copy.getToTierId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
