package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;
import static vn.edu.uit.loyalty.domain.StoreTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class UserAccountTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(UserAccount.class);
        UserAccount userAccount1 = getUserAccountSample1();
        UserAccount userAccount2 = new UserAccount();
        assertThat(userAccount1).isNotEqualTo(userAccount2);

        userAccount2.setId(userAccount1.getId());
        assertThat(userAccount1).isEqualTo(userAccount2);

        userAccount2 = getUserAccountSample2();
        assertThat(userAccount1).isNotEqualTo(userAccount2);
    }

    @Test
    void storeTest() {
        UserAccount userAccount = getUserAccountRandomSampleGenerator();
        Store storeBack = getStoreRandomSampleGenerator();

        userAccount.setStore(storeBack);
        assertThat(userAccount.getStore()).isEqualTo(storeBack);

        userAccount.store(null);
        assertThat(userAccount.getStore()).isNull();
    }

    @Test
    void memberTest() {
        UserAccount userAccount = getUserAccountRandomSampleGenerator();
        Member memberBack = getMemberRandomSampleGenerator();

        userAccount.setMember(memberBack);
        assertThat(userAccount.getMember()).isEqualTo(memberBack);
        assertThat(memberBack.getUser()).isEqualTo(userAccount);

        userAccount.member(null);
        assertThat(userAccount.getMember()).isNull();
        assertThat(memberBack.getUser()).isNull();
    }
}
