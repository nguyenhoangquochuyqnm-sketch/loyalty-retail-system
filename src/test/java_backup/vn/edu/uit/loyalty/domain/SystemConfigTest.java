package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.SystemConfigTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class SystemConfigTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(SystemConfig.class);
        SystemConfig systemConfig1 = getSystemConfigSample1();
        SystemConfig systemConfig2 = new SystemConfig();
        assertThat(systemConfig1).isNotEqualTo(systemConfig2);

        systemConfig2.setId(systemConfig1.getId());
        assertThat(systemConfig1).isEqualTo(systemConfig2);

        systemConfig2 = getSystemConfigSample2();
        assertThat(systemConfig1).isNotEqualTo(systemConfig2);
    }

    @Test
    void updatedByTest() {
        SystemConfig systemConfig = getSystemConfigRandomSampleGenerator();
        UserAccount userAccountBack = getUserAccountRandomSampleGenerator();

        systemConfig.setUpdatedBy(userAccountBack);
        assertThat(systemConfig.getUpdatedBy()).isEqualTo(userAccountBack);

        systemConfig.updatedBy(null);
        assertThat(systemConfig.getUpdatedBy()).isNull();
    }
}
