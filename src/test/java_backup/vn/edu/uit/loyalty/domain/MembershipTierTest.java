package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.MembershipTierTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class MembershipTierTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(MembershipTier.class);
        MembershipTier membershipTier1 = getMembershipTierSample1();
        MembershipTier membershipTier2 = new MembershipTier();
        assertThat(membershipTier1).isNotEqualTo(membershipTier2);

        membershipTier2.setId(membershipTier1.getId());
        assertThat(membershipTier1).isEqualTo(membershipTier2);

        membershipTier2 = getMembershipTierSample2();
        assertThat(membershipTier1).isNotEqualTo(membershipTier2);
    }
}
