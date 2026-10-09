package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.RefreshTokenAsserts.*;
import static vn.edu.uit.loyalty.domain.RefreshTokenTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RefreshTokenMapperTest {

    private RefreshTokenMapper refreshTokenMapper;

    @BeforeEach
    void setUp() {
        refreshTokenMapper = new RefreshTokenMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getRefreshTokenSample1();
        var actual = refreshTokenMapper.toEntity(refreshTokenMapper.toDto(expected));
        assertRefreshTokenAllPropertiesEquals(expected, actual);
    }
}
