package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.OtpVerificationTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class OtpVerificationTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(OtpVerification.class);
        OtpVerification otpVerification1 = getOtpVerificationSample1();
        OtpVerification otpVerification2 = new OtpVerification();
        assertThat(otpVerification1).isNotEqualTo(otpVerification2);

        otpVerification2.setId(otpVerification1.getId());
        assertThat(otpVerification1).isEqualTo(otpVerification2);

        otpVerification2 = getOtpVerificationSample2();
        assertThat(otpVerification1).isNotEqualTo(otpVerification2);
    }
}
