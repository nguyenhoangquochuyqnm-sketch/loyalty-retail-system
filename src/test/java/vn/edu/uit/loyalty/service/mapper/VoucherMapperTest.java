package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.VoucherAsserts.*;
import static vn.edu.uit.loyalty.domain.VoucherTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VoucherMapperTest {

    private VoucherMapper voucherMapper;

    @BeforeEach
    void setUp() {
        voucherMapper = new VoucherMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getVoucherSample1();
        var actual = voucherMapper.toEntity(voucherMapper.toDto(expected));
        assertVoucherAllPropertiesEquals(expected, actual);
    }
}
