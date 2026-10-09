package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.OtpVerificationAsserts.*;
import static vn.edu.uit.loyalty.domain.OtpVerificationTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OtpVerificationMapperTest {

    private OtpVerificationMapper otpVerificationMapper;

    @BeforeEach
    void setUp() {
        otpVerificationMapper = new OtpVerificationMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getOtpVerificationSample1();
        var actual = otpVerificationMapper.toEntity(otpVerificationMapper.toDto(expected));
        assertOtpVerificationAllPropertiesEquals(expected, actual);
    }
}
