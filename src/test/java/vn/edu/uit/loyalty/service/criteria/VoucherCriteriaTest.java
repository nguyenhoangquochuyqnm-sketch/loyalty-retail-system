package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class VoucherCriteriaTest {

    @Test
    void newVoucherCriteriaHasAllFiltersNullTest() {
        var voucherCriteria = new VoucherCriteria();
        assertThat(voucherCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void voucherCriteriaFluentMethodsCreatesFiltersTest() {
        var voucherCriteria = new VoucherCriteria();

        setAllFilters(voucherCriteria);

        assertThat(voucherCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void voucherCriteriaCopyCreatesNullFilterTest() {
        var voucherCriteria = new VoucherCriteria();
        var copy = voucherCriteria.copy();

        assertThat(voucherCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(voucherCriteria)
        );
    }

    @Test
    void voucherCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var voucherCriteria = new VoucherCriteria();
        setAllFilters(voucherCriteria);

        var copy = voucherCriteria.copy();

        assertThat(voucherCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(voucherCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var voucherCriteria = new VoucherCriteria();

        assertThat(voucherCriteria).hasToString("VoucherCriteria{}");
    }

    private static void setAllFilters(VoucherCriteria voucherCriteria) {
        voucherCriteria.id();
        voucherCriteria.code();
        voucherCriteria.discountType();
        voucherCriteria.discountValue();
        voucherCriteria.minInvoiceAmount();
        voucherCriteria.status();
        voucherCriteria.issuedAt();
        voucherCriteria.expiryDate();
        voucherCriteria.idempotencyKey();
        voucherCriteria.lockedAt();
        voucherCriteria.lockExpiresAt();
        voucherCriteria.usedAt();
        voucherCriteria.rewardId();
        voucherCriteria.memberId();
        voucherCriteria.invoiceId();
        voucherCriteria.cancelledById();
        voucherCriteria.distinct();
    }

    private static Condition<VoucherCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getCode()) &&
                condition.apply(criteria.getDiscountType()) &&
                condition.apply(criteria.getDiscountValue()) &&
                condition.apply(criteria.getMinInvoiceAmount()) &&
                condition.apply(criteria.getStatus()) &&
                condition.apply(criteria.getIssuedAt()) &&
                condition.apply(criteria.getExpiryDate()) &&
                condition.apply(criteria.getIdempotencyKey()) &&
                condition.apply(criteria.getLockedAt()) &&
                condition.apply(criteria.getLockExpiresAt()) &&
                condition.apply(criteria.getUsedAt()) &&
                condition.apply(criteria.getRewardId()) &&
                condition.apply(criteria.getMemberId()) &&
                condition.apply(criteria.getInvoiceId()) &&
                condition.apply(criteria.getCancelledById()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<VoucherCriteria> copyFiltersAre(VoucherCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getCode(), copy.getCode()) &&
                condition.apply(criteria.getDiscountType(), copy.getDiscountType()) &&
                condition.apply(criteria.getDiscountValue(), copy.getDiscountValue()) &&
                condition.apply(criteria.getMinInvoiceAmount(), copy.getMinInvoiceAmount()) &&
                condition.apply(criteria.getStatus(), copy.getStatus()) &&
                condition.apply(criteria.getIssuedAt(), copy.getIssuedAt()) &&
                condition.apply(criteria.getExpiryDate(), copy.getExpiryDate()) &&
                condition.apply(criteria.getIdempotencyKey(), copy.getIdempotencyKey()) &&
                condition.apply(criteria.getLockedAt(), copy.getLockedAt()) &&
                condition.apply(criteria.getLockExpiresAt(), copy.getLockExpiresAt()) &&
                condition.apply(criteria.getUsedAt(), copy.getUsedAt()) &&
                condition.apply(criteria.getRewardId(), copy.getRewardId()) &&
                condition.apply(criteria.getMemberId(), copy.getMemberId()) &&
                condition.apply(criteria.getInvoiceId(), copy.getInvoiceId()) &&
                condition.apply(criteria.getCancelledById(), copy.getCancelledById()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
