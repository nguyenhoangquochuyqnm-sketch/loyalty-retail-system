package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.RefreshTokenTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class RefreshTokenTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(RefreshToken.class);
        RefreshToken refreshToken1 = getRefreshTokenSample1();
        RefreshToken refreshToken2 = new RefreshToken();
        assertThat(refreshToken1).isNotEqualTo(refreshToken2);

        refreshToken2.setId(refreshToken1.getId());
        assertThat(refreshToken1).isEqualTo(refreshToken2);

        refreshToken2 = getRefreshTokenSample2();
        assertThat(refreshToken1).isNotEqualTo(refreshToken2);
    }

    @Test
    void userTest() {
        RefreshToken refreshToken = getRefreshTokenRandomSampleGenerator();
        UserAccount userAccountBack = getUserAccountRandomSampleGenerator();

        refreshToken.setUser(userAccountBack);
        assertThat(refreshToken.getUser()).isEqualTo(userAccountBack);

        refreshToken.user(null);
        assertThat(refreshToken.getUser()).isNull();
    }
}
