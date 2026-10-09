package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.LedgerAllocationAsserts.*;
import static vn.edu.uit.loyalty.domain.LedgerAllocationTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LedgerAllocationMapperTest {

    private LedgerAllocationMapper ledgerAllocationMapper;

    @BeforeEach
    void setUp() {
        ledgerAllocationMapper = new LedgerAllocationMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getLedgerAllocationSample1();
        var actual = ledgerAllocationMapper.toEntity(ledgerAllocationMapper.toDto(expected));
        assertLedgerAllocationAllPropertiesEquals(expected, actual);
    }
}
