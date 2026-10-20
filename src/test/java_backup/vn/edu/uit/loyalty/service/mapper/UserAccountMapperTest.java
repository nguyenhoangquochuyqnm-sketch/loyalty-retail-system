package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.UserAccountAsserts.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserAccountMapperTest {

    private UserAccountMapper userAccountMapper;

    @BeforeEach
    void setUp() {
        userAccountMapper = new UserAccountMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getUserAccountSample1();
        var actual = userAccountMapper.toEntity(userAccountMapper.toDto(expected));
        assertUserAccountAllPropertiesEquals(expected, actual);
    }
}
