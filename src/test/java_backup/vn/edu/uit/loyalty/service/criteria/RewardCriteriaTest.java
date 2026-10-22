package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class RewardCriteriaTest {

    @Test
    void newRewardCriteriaHasAllFiltersNullTest() {
        var rewardCriteria = new RewardCriteria();
        assertThat(rewardCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void rewardCriteriaFluentMethodsCreatesFiltersTest() {
        var rewardCriteria = new RewardCriteria();

        setAllFilters(rewardCriteria);

        assertThat(rewardCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void rewardCriteriaCopyCreatesNullFilterTest() {
        var rewardCriteria = new RewardCriteria();
        var copy = rewardCriteria.copy();

        assertThat(rewardCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(rewardCriteria)
        );
    }

    @Test
    void rewardCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var rewardCriteria = new RewardCriteria();
        setAllFilters(rewardCriteria);

        var copy = rewardCriteria.copy();

        assertThat(rewardCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(rewardCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var rewardCriteria = new RewardCriteria();

        assertThat(rewardCriteria).hasToString("RewardCriteria{}");
    }

    private static void setAllFilters(RewardCriteria rewardCriteria) {
        rewardCriteria.id();
        rewardCriteria.name();
        rewardCriteria.description();
        rewardCriteria.discountType();
        rewardCriteria.discountValue();
        rewardCriteria.minInvoiceAmount();
        rewardCriteria.pointsRequired();
        rewardCriteria.stockQuantity();
        rewardCriteria.validityDays();
        rewardCriteria.status();
        rewardCriteria.version();
        rewardCriteria.distinct();
    }

    private static Condition<RewardCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getDescription()) &&
                condition.apply(criteria.getDiscountType()) &&
                condition.apply(criteria.getDiscountValue()) &&
                condition.apply(criteria.getMinInvoiceAmount()) &&
                condition.apply(criteria.getPointsRequired()) &&
                condition.apply(criteria.getStockQuantity()) &&
                condition.apply(criteria.getValidityDays()) &&
                condition.apply(criteria.getStatus()) &&
                condition.apply(criteria.getVersion()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<RewardCriteria> copyFiltersAre(RewardCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getDiscountType(), copy.getDiscountType()) &&
                condition.apply(criteria.getDiscountValue(), copy.getDiscountValue()) &&
                condition.apply(criteria.getMinInvoiceAmount(), copy.getMinInvoiceAmount()) &&
                condition.apply(criteria.getPointsRequired(), copy.getPointsRequired()) &&
                condition.apply(criteria.getStockQuantity(), copy.getStockQuantity()) &&
                condition.apply(criteria.getValidityDays(), copy.getValidityDays()) &&
                condition.apply(criteria.getStatus(), copy.getStatus()) &&
                condition.apply(criteria.getVersion(), copy.getVersion()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
