package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.AuditLogTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class AuditLogTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(AuditLog.class);
        AuditLog auditLog1 = getAuditLogSample1();
        AuditLog auditLog2 = new AuditLog();
        assertThat(auditLog1).isNotEqualTo(auditLog2);

        auditLog2.setId(auditLog1.getId());
        assertThat(auditLog1).isEqualTo(auditLog2);

        auditLog2 = getAuditLogSample2();
        assertThat(auditLog1).isNotEqualTo(auditLog2);
    }

    @Test
    void actorTest() {
        AuditLog auditLog = getAuditLogRandomSampleGenerator();
        UserAccount userAccountBack = getUserAccountRandomSampleGenerator();

        auditLog.setActor(userAccountBack);
        assertThat(auditLog.getActor()).isEqualTo(userAccountBack);

        auditLog.actor(null);
        assertThat(auditLog.getActor()).isNull();
    }
}
