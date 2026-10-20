package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;
import static vn.edu.uit.loyalty.domain.WalletTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class WalletTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Wallet.class);
        Wallet wallet1 = getWalletSample1();
        Wallet wallet2 = new Wallet();
        assertThat(wallet1).isNotEqualTo(wallet2);

        wallet2.setId(wallet1.getId());
        assertThat(wallet1).isEqualTo(wallet2);

        wallet2 = getWalletSample2();
        assertThat(wallet1).isNotEqualTo(wallet2);
    }

    @Test
    void memberTest() {
        Wallet wallet = getWalletRandomSampleGenerator();
        Member memberBack = getMemberRandomSampleGenerator();

        wallet.setMember(memberBack);
        assertThat(wallet.getMember()).isEqualTo(memberBack);

        wallet.member(null);
        assertThat(wallet.getMember()).isNull();
    }
}
