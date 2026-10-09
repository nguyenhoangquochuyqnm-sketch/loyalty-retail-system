package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.LedgerAsserts.*;
import static vn.edu.uit.loyalty.domain.LedgerTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LedgerMapperTest {

    private LedgerMapper ledgerMapper;

    @BeforeEach
    void setUp() {
        ledgerMapper = new LedgerMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getLedgerSample1();
        var actual = ledgerMapper.toEntity(ledgerMapper.toDto(expected));
        assertLedgerAllPropertiesEquals(expected, actual);
    }
}
