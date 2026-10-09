package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.MembershipTierAsserts.*;
import static vn.edu.uit.loyalty.domain.MembershipTierTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MembershipTierMapperTest {

    private MembershipTierMapper membershipTierMapper;

    @BeforeEach
    void setUp() {
        membershipTierMapper = new MembershipTierMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getMembershipTierSample1();
        var actual = membershipTierMapper.toEntity(membershipTierMapper.toDto(expected));
        assertMembershipTierAllPropertiesEquals(expected, actual);
    }
}
