package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.InvoiceTestSamples.*;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;
import static vn.edu.uit.loyalty.domain.RewardTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;
import static vn.edu.uit.loyalty.domain.VoucherTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class VoucherTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Voucher.class);
        Voucher voucher1 = getVoucherSample1();
        Voucher voucher2 = new Voucher();
        assertThat(voucher1).isNotEqualTo(voucher2);

        voucher2.setId(voucher1.getId());
        assertThat(voucher1).isEqualTo(voucher2);

        voucher2 = getVoucherSample2();
        assertThat(voucher1).isNotEqualTo(voucher2);
    }

    @Test
    void rewardTest() {
        Voucher voucher = getVoucherRandomSampleGenerator();
        Reward rewardBack = getRewardRandomSampleGenerator();

        voucher.setReward(rewardBack);
        assertThat(voucher.getReward()).isEqualTo(rewardBack);

        voucher.reward(null);
        assertThat(voucher.getReward()).isNull();
    }

    @Test
    void memberTest() {
        Voucher voucher = getVoucherRandomSampleGenerator();
        Member memberBack = getMemberRandomSampleGenerator();

        voucher.setMember(memberBack);
        assertThat(voucher.getMember()).isEqualTo(memberBack);

        voucher.member(null);
        assertThat(voucher.getMember()).isNull();
    }

    @Test
    void invoiceTest() {
        Voucher voucher = getVoucherRandomSampleGenerator();
        Invoice invoiceBack = getInvoiceRandomSampleGenerator();

        voucher.setInvoice(invoiceBack);
        assertThat(voucher.getInvoice()).isEqualTo(invoiceBack);

        voucher.invoice(null);
        assertThat(voucher.getInvoice()).isNull();
    }

    @Test
    void cancelledByTest() {
        Voucher voucher = getVoucherRandomSampleGenerator();
        UserAccount userAccountBack = getUserAccountRandomSampleGenerator();

        voucher.setCancelledBy(userAccountBack);
        assertThat(voucher.getCancelledBy()).isEqualTo(userAccountBack);

        voucher.cancelledBy(null);
        assertThat(voucher.getCancelledBy()).isNull();
    }
}
