package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class InvoiceRuleHitCriteriaTest {

    @Test
    void newInvoiceRuleHitCriteriaHasAllFiltersNullTest() {
        var invoiceRuleHitCriteria = new InvoiceRuleHitCriteria();
        assertThat(invoiceRuleHitCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void invoiceRuleHitCriteriaFluentMethodsCreatesFiltersTest() {
        var invoiceRuleHitCriteria = new InvoiceRuleHitCriteria();

        setAllFilters(invoiceRuleHitCriteria);

        assertThat(invoiceRuleHitCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void invoiceRuleHitCriteriaCopyCreatesNullFilterTest() {
        var invoiceRuleHitCriteria = new InvoiceRuleHitCriteria();
        var copy = invoiceRuleHitCriteria.copy();

        assertThat(invoiceRuleHitCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(invoiceRuleHitCriteria)
        );
    }

    @Test
    void invoiceRuleHitCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var invoiceRuleHitCriteria = new InvoiceRuleHitCriteria();
        setAllFilters(invoiceRuleHitCriteria);

        var copy = invoiceRuleHitCriteria.copy();

        assertThat(invoiceRuleHitCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(invoiceRuleHitCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var invoiceRuleHitCriteria = new InvoiceRuleHitCriteria();

        assertThat(invoiceRuleHitCriteria).hasToString("InvoiceRuleHitCriteria{}");
    }

    private static void setAllFilters(InvoiceRuleHitCriteria invoiceRuleHitCriteria) {
        invoiceRuleHitCriteria.id();
        invoiceRuleHitCriteria.matchedAmount();
        invoiceRuleHitCriteria.rawPoints();
        invoiceRuleHitCriteria.invoiceId();
        invoiceRuleHitCriteria.ruleId();
        invoiceRuleHitCriteria.distinct();
    }

    private static Condition<InvoiceRuleHitCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getMatchedAmount()) &&
                condition.apply(criteria.getRawPoints()) &&
                condition.apply(criteria.getInvoiceId()) &&
                condition.apply(criteria.getRuleId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<InvoiceRuleHitCriteria> copyFiltersAre(
        InvoiceRuleHitCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getMatchedAmount(), copy.getMatchedAmount()) &&
                condition.apply(criteria.getRawPoints(), copy.getRawPoints()) &&
                condition.apply(criteria.getInvoiceId(), copy.getInvoiceId()) &&
                condition.apply(criteria.getRuleId(), copy.getRuleId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
