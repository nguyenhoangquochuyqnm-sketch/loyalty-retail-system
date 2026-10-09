package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.EarningRuleAsserts.*;
import static vn.edu.uit.loyalty.domain.EarningRuleTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EarningRuleMapperTest {

    private EarningRuleMapper earningRuleMapper;

    @BeforeEach
    void setUp() {
        earningRuleMapper = new EarningRuleMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getEarningRuleSample1();
        var actual = earningRuleMapper.toEntity(earningRuleMapper.toDto(expected));
        assertEarningRuleAllPropertiesEquals(expected, actual);
    }
}
