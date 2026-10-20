package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.IdempotencyKeyTestSamples.*;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class IdempotencyKeyTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(IdempotencyKey.class);
        IdempotencyKey idempotencyKey1 = getIdempotencyKeySample1();
        IdempotencyKey idempotencyKey2 = new IdempotencyKey();
        assertThat(idempotencyKey1).isNotEqualTo(idempotencyKey2);

        idempotencyKey2.setId(idempotencyKey1.getId());
        assertThat(idempotencyKey1).isEqualTo(idempotencyKey2);

        idempotencyKey2 = getIdempotencyKeySample2();
        assertThat(idempotencyKey1).isNotEqualTo(idempotencyKey2);
    }

    @Test
    void memberTest() {
        IdempotencyKey idempotencyKey = getIdempotencyKeyRandomSampleGenerator();
        Member memberBack = getMemberRandomSampleGenerator();

        idempotencyKey.setMember(memberBack);
        assertThat(idempotencyKey.getMember()).isEqualTo(memberBack);

        idempotencyKey.member(null);
        assertThat(idempotencyKey.getMember()).isNull();
    }
}
