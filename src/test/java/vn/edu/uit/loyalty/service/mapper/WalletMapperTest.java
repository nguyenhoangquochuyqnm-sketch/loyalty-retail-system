package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.WalletAsserts.*;
import static vn.edu.uit.loyalty.domain.WalletTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WalletMapperTest {

    private WalletMapper walletMapper;

    @BeforeEach
    void setUp() {
        walletMapper = new WalletMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getWalletSample1();
        var actual = walletMapper.toEntity(walletMapper.toDto(expected));
        assertWalletAllPropertiesEquals(expected, actual);
    }
}
