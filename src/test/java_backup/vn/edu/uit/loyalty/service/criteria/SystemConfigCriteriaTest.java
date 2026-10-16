package vn.edu.uit.loyalty.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class SystemConfigCriteriaTest {

    @Test
    void newSystemConfigCriteriaHasAllFiltersNullTest() {
        var systemConfigCriteria = new SystemConfigCriteria();
        assertThat(systemConfigCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void systemConfigCriteriaFluentMethodsCreatesFiltersTest() {
        var systemConfigCriteria = new SystemConfigCriteria();

        setAllFilters(systemConfigCriteria);

        assertThat(systemConfigCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void systemConfigCriteriaCopyCreatesNullFilterTest() {
        var systemConfigCriteria = new SystemConfigCriteria();
        var copy = systemConfigCriteria.copy();

        assertThat(systemConfigCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(systemConfigCriteria)
        );
    }

    @Test
    void systemConfigCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var systemConfigCriteria = new SystemConfigCriteria();
        setAllFilters(systemConfigCriteria);

        var copy = systemConfigCriteria.copy();

        assertThat(systemConfigCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(copyFiltersAre(copy, (a, b) -> a == null || a instanceof Boolean ? a == b : a != b && a.equals(b))),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(systemConfigCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var systemConfigCriteria = new SystemConfigCriteria();

        assertThat(systemConfigCriteria).hasToString("SystemConfigCriteria{}");
    }

    private static void setAllFilters(SystemConfigCriteria systemConfigCriteria) {
        systemConfigCriteria.id();
        systemConfigCriteria.configKey();
        systemConfigCriteria.configValue();
        systemConfigCriteria.updatedAt();
        systemConfigCriteria.updatedById();
        systemConfigCriteria.distinct();
    }

    private static Condition<SystemConfigCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getConfigKey()) &&
                condition.apply(criteria.getConfigValue()) &&
                condition.apply(criteria.getUpdatedAt()) &&
                condition.apply(criteria.getUpdatedById()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<SystemConfigCriteria> copyFiltersAre(
        SystemConfigCriteria copy,
        BiFunction<Object, Object, Boolean> condition
    ) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getConfigKey(), copy.getConfigKey()) &&
                condition.apply(criteria.getConfigValue(), copy.getConfigValue()) &&
                condition.apply(criteria.getUpdatedAt(), copy.getUpdatedAt()) &&
                condition.apply(criteria.getUpdatedById(), copy.getUpdatedById()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
