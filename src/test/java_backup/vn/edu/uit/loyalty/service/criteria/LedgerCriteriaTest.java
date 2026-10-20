package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class LedgerCriteriaTest {

    @Test
    void newLedgerCriteriaHasAllFiltersNullTest() {
        var ledgerCriteria = new LedgerCriteria();
        assertThat(ledgerCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void ledgerCriteriaFluentMethodsCreatesFiltersTest() {
        var ledgerCriteria = new LedgerCriteria();

        setAllFilters(ledgerCriteria);

        assertThat(ledgerCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void ledgerCriteriaCopyCreatesNullFilterTest() {
        var ledgerCriteria = new LedgerCriteria();
        var copy = ledgerCriteria.copy();

        assertThat(ledgerCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(ledgerCriteria)
        );
    }

    @Test
    void ledgerCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var ledgerCriteria = new LedgerCriteria();
        setAllFilters(ledgerCriteria);

        var copy = ledgerCriteria.copy();

        assertThat(ledgerCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(ledgerCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var ledgerCriteria = new LedgerCriteria();

        assertThat(ledgerCriteria).hasToString("LedgerCriteria{}");
    }

    private static void setAllFilters(LedgerCriteria ledgerCriteria) {
        ledgerCriteria.id();
        ledgerCriteria.entryType();
        ledgerCriteria.pointsDelta();
        ledgerCriteria.expiresAt();
        ledgerCriteria.createdAt();
        ledgerCriteria.walletId();
        ledgerCriteria.invoiceId();
        ledgerCriteria.voucherId();
        ledgerCriteria.referenceLedgerId();
        ledgerCriteria.distinct();
    }

    private static Condition<LedgerCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getEntryType()) &&
                condition.apply(criteria.getPointsDelta()) &&
                condition.apply(criteria.getExpiresAt()) &&
                condition.apply(criteria.getCreatedAt()) &&
                condition.apply(criteria.getWalletId()) &&
                condition.apply(criteria.getInvoiceId()) &&
                condition.apply(criteria.getVoucherId()) &&
                condition.apply(criteria.getReferenceLedgerId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<LedgerCriteria> copyFiltersAre(LedgerCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getEntryType(), copy.getEntryType()) &&
                condition.apply(criteria.getPointsDelta(), copy.getPointsDelta()) &&
                condition.apply(criteria.getExpiresAt(), copy.getExpiresAt()) &&
                condition.apply(criteria.getCreatedAt(), copy.getCreatedAt()) &&
                condition.apply(criteria.getWalletId(), copy.getWalletId()) &&
                condition.apply(criteria.getInvoiceId(), copy.getInvoiceId()) &&
                condition.apply(criteria.getVoucherId(), copy.getVoucherId()) &&
                condition.apply(criteria.getReferenceLedgerId(), copy.getReferenceLedgerId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
