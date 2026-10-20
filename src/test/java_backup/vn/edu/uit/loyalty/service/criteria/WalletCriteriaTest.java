package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class WalletCriteriaTest {

    @Test
    void newWalletCriteriaHasAllFiltersNullTest() {
        var walletCriteria = new WalletCriteria();
        assertThat(walletCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void walletCriteriaFluentMethodsCreatesFiltersTest() {
        var walletCriteria = new WalletCriteria();

        setAllFilters(walletCriteria);

        assertThat(walletCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void walletCriteriaCopyCreatesNullFilterTest() {
        var walletCriteria = new WalletCriteria();
        var copy = walletCriteria.copy();

        assertThat(walletCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(walletCriteria)
        );
    }

    @Test
    void walletCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var walletCriteria = new WalletCriteria();
        setAllFilters(walletCriteria);

        var copy = walletCriteria.copy();

        assertThat(walletCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(walletCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var walletCriteria = new WalletCriteria();

        assertThat(walletCriteria).hasToString("WalletCriteria{}");
    }

    private static void setAllFilters(WalletCriteria walletCriteria) {
        walletCriteria.id();
        walletCriteria.balanceCache();
        walletCriteria.version();
        walletCriteria.updatedAt();
        walletCriteria.memberId();
        walletCriteria.distinct();
    }

    private static Condition<WalletCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getBalanceCache()) &&
                condition.apply(criteria.getVersion()) &&
                condition.apply(criteria.getUpdatedAt()) &&
                condition.apply(criteria.getMemberId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<WalletCriteria> copyFiltersAre(WalletCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getBalanceCache(), copy.getBalanceCache()) &&
                condition.apply(criteria.getVersion(), copy.getVersion()) &&
                condition.apply(criteria.getUpdatedAt(), copy.getUpdatedAt()) &&
                condition.apply(criteria.getMemberId(), copy.getMemberId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
