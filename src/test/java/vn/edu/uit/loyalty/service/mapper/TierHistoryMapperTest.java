package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.TierHistoryAsserts.*;
import static vn.edu.uit.loyalty.domain.TierHistoryTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TierHistoryMapperTest {

    private TierHistoryMapper tierHistoryMapper;

    @BeforeEach
    void setUp() {
        tierHistoryMapper = new TierHistoryMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getTierHistorySample1();
        var actual = tierHistoryMapper.toEntity(tierHistoryMapper.toDto(expected));
        assertTierHistoryAllPropertiesEquals(expected, actual);
    }
}
