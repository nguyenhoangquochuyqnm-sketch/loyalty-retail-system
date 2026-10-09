package vn.edu.uit.loyalty.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class MembershipTierDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(MembershipTierDTO.class);
        MembershipTierDTO membershipTierDTO1 = new MembershipTierDTO();
        membershipTierDTO1.setId(1L);
        MembershipTierDTO membershipTierDTO2 = new MembershipTierDTO();
        assertThat(membershipTierDTO1).isNotEqualTo(membershipTierDTO2);
        membershipTierDTO2.setId(membershipTierDTO1.getId());
        assertThat(membershipTierDTO1).isEqualTo(membershipTierDTO2);
        membershipTierDTO2.setId(2L);
        assertThat(membershipTierDTO1).isNotEqualTo(membershipTierDTO2);
        membershipTierDTO1.setId(null);
        assertThat(membershipTierDTO1).isNotEqualTo(membershipTierDTO2);
    }
}
