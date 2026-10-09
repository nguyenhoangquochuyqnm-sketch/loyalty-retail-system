package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class MembershipTierCriteriaTest {

    @Test
    void newMembershipTierCriteriaHasAllFiltersNullTest() {
        var membershipTierCriteria = new MembershipTierCriteria();
        assertThat(membershipTierCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void membershipTierCriteriaFluentMethodsCreatesFiltersTest() {
        var membershipTierCriteria = new MembershipTierCriteria();

        setAllFilters(membershipTierCriteria);

        assertThat(membershipTierCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void membershipTierCriteriaCopyCreatesNullFilterTest() {
        var membershipTierCriteria = new MembershipTierCriteria();
        var copy = membershipTierCriteria.copy();

        assertThat(membershipTierCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(membershipTierCriteria)
        );
    }

    @Test
    void membershipTierCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var membershipTierCriteria = new MembershipTierCriteria();
        setAllFilters(membershipTierCriteria);

        var copy = membershipTierCriteria.copy();

        assertThat(membershipTierCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(membershipTierCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var membershipTierCriteria = new MembershipTierCriteria();

        assertThat(membershipTierCriteria).hasToString("MembershipTierCriteria{}");
    }

    private static void setAllFilters(MembershipTierCriteria membershipTierCriteria) {
        membershipTierCriteria.id();
        membershipTierCriteria.name();
        membershipTierCriteria.rankOrder();
        membershipTierCriteria.threshold();
        membershipTierCriteria.pointMultiplier();
        membershipTierCriteria.evaluationMonths();
        membershipTierCriteria.benefits();
        membershipTierCriteria.isActive();
        membershipTierCriteria.version();
        membershipTierCriteria.distinct();
    }

    private static Condition<MembershipTierCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getRankOrder()) &&
                condition.apply(criteria.getThreshold()) &&
                condition.apply(criteria.getPointMultiplier()) &&
                condition.apply(criteria.getEvaluationMonths()) &&
                condition.apply(criteria.getBenefits()) &&
                condition.apply(criteria.getIsActive()) &&
                condition.apply(criteria.getVersion()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<MembershipTierCriteria> copyFiltersAre(
        MembershipTierCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getRankOrder(), copy.getRankOrder()) &&
                condition.apply(criteria.getThreshold(), copy.getThreshold()) &&
                condition.apply(criteria.getPointMultiplier(), copy.getPointMultiplier()) &&
                condition.apply(criteria.getEvaluationMonths(), copy.getEvaluationMonths()) &&
                condition.apply(criteria.getBenefits(), copy.getBenefits()) &&
                condition.apply(criteria.getIsActive(), copy.getIsActive()) &&
                condition.apply(criteria.getVersion(), copy.getVersion()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
