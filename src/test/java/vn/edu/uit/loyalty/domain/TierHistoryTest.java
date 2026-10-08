package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;
import static vn.edu.uit.loyalty.domain.MembershipTierTestSamples.*;
import static vn.edu.uit.loyalty.domain.TierHistoryTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class TierHistoryTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(TierHistory.class);
        TierHistory tierHistory1 = getTierHistorySample1();
        TierHistory tierHistory2 = new TierHistory();
        assertThat(tierHistory1).isNotEqualTo(tierHistory2);

        tierHistory2.setId(tierHistory1.getId());
        assertThat(tierHistory1).isEqualTo(tierHistory2);

        tierHistory2 = getTierHistorySample2();
        assertThat(tierHistory1).isNotEqualTo(tierHistory2);
    }

    @Test
    void memberTest() {
        TierHistory tierHistory = getTierHistoryRandomSampleGenerator();
        Member memberBack = getMemberRandomSampleGenerator();

        tierHistory.setMember(memberBack);
        assertThat(tierHistory.getMember()).isEqualTo(memberBack);

        tierHistory.member(null);
        assertThat(tierHistory.getMember()).isNull();
    }

    @Test
    void fromTierTest() {
        TierHistory tierHistory = getTierHistoryRandomSampleGenerator();
        MembershipTier membershipTierBack = getMembershipTierRandomSampleGenerator();

        tierHistory.setFromTier(membershipTierBack);
        assertThat(tierHistory.getFromTier()).isEqualTo(membershipTierBack);

        tierHistory.fromTier(null);
        assertThat(tierHistory.getFromTier()).isNull();
    }

    @Test
    void toTierTest() {
        TierHistory tierHistory = getTierHistoryRandomSampleGenerator();
        MembershipTier membershipTierBack = getMembershipTierRandomSampleGenerator();

        tierHistory.setToTier(membershipTierBack);
        assertThat(tierHistory.getToTier()).isEqualTo(membershipTierBack);

        tierHistory.toTier(null);
        assertThat(tierHistory.getToTier()).isNull();
    }
}
