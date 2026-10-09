package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;
import static vn.edu.uit.loyalty.domain.MembershipTierTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;
import static vn.edu.uit.loyalty.domain.WalletTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class MemberTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Member.class);
        Member member1 = getMemberSample1();
        Member member2 = new Member();
        assertThat(member1).isNotEqualTo(member2);

        member2.setId(member1.getId());
        assertThat(member1).isEqualTo(member2);

        member2 = getMemberSample2();
        assertThat(member1).isNotEqualTo(member2);
    }

    @Test
    void userTest() {
        Member member = getMemberRandomSampleGenerator();
        UserAccount userAccountBack = getUserAccountRandomSampleGenerator();

        member.setUser(userAccountBack);
        assertThat(member.getUser()).isEqualTo(userAccountBack);

        member.user(null);
        assertThat(member.getUser()).isNull();
    }

    @Test
    void tierTest() {
        Member member = getMemberRandomSampleGenerator();
        MembershipTier membershipTierBack = getMembershipTierRandomSampleGenerator();

        member.setTier(membershipTierBack);
        assertThat(member.getTier()).isEqualTo(membershipTierBack);

        member.tier(null);
        assertThat(member.getTier()).isNull();
    }

    @Test
    void walletTest() {
        Member member = getMemberRandomSampleGenerator();
        Wallet walletBack = getWalletRandomSampleGenerator();

        member.setWallet(walletBack);
        assertThat(member.getWallet()).isEqualTo(walletBack);
        assertThat(walletBack.getMember()).isEqualTo(member);

        member.wallet(null);
        assertThat(member.getWallet()).isNull();
        assertThat(walletBack.getMember()).isNull();
    }
}
