package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class UserAccountCriteriaTest {

    @Test
    void newUserAccountCriteriaHasAllFiltersNullTest() {
        var userAccountCriteria = new UserAccountCriteria();
        assertThat(userAccountCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void userAccountCriteriaFluentMethodsCreatesFiltersTest() {
        var userAccountCriteria = new UserAccountCriteria();

        setAllFilters(userAccountCriteria);

        assertThat(userAccountCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void userAccountCriteriaCopyCreatesNullFilterTest() {
        var userAccountCriteria = new UserAccountCriteria();
        var copy = userAccountCriteria.copy();

        assertThat(userAccountCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(userAccountCriteria)
        );
    }

    @Test
    void userAccountCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var userAccountCriteria = new UserAccountCriteria();
        setAllFilters(userAccountCriteria);

        var copy = userAccountCriteria.copy();

        assertThat(userAccountCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(userAccountCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var userAccountCriteria = new UserAccountCriteria();

        assertThat(userAccountCriteria).hasToString("UserAccountCriteria{}");
    }

    private static void setAllFilters(UserAccountCriteria userAccountCriteria) {
        userAccountCriteria.id();
        userAccountCriteria.email();
        userAccountCriteria.passwordHash();
        userAccountCriteria.name();
        userAccountCriteria.role();
        userAccountCriteria.status();
        userAccountCriteria.emailVerified();
        userAccountCriteria.createdAt();
        userAccountCriteria.storeId();
        userAccountCriteria.memberId();
        userAccountCriteria.distinct();
    }

    private static Condition<UserAccountCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getEmail()) &&
                condition.apply(criteria.getPasswordHash()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getRole()) &&
                condition.apply(criteria.getStatus()) &&
                condition.apply(criteria.getEmailVerified()) &&
                condition.apply(criteria.getCreatedAt()) &&
                condition.apply(criteria.getStoreId()) &&
                condition.apply(criteria.getMemberId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<UserAccountCriteria> copyFiltersAre(UserAccountCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getEmail(), copy.getEmail()) &&
                condition.apply(criteria.getPasswordHash(), copy.getPasswordHash()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getRole(), copy.getRole()) &&
                condition.apply(criteria.getStatus(), copy.getStatus()) &&
                condition.apply(criteria.getEmailVerified(), copy.getEmailVerified()) &&
                condition.apply(criteria.getCreatedAt(), copy.getCreatedAt()) &&
                condition.apply(criteria.getStoreId(), copy.getStoreId()) &&
                condition.apply(criteria.getMemberId(), copy.getMemberId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
