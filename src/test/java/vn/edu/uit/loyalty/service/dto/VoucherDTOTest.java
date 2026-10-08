package vn.edu.uit.loyalty.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class VoucherDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(VoucherDTO.class);
        VoucherDTO voucherDTO1 = new VoucherDTO();
        voucherDTO1.setId(1L);
        VoucherDTO voucherDTO2 = new VoucherDTO();
        assertThat(voucherDTO1).isNotEqualTo(voucherDTO2);
        voucherDTO2.setId(voucherDTO1.getId());
        assertThat(voucherDTO1).isEqualTo(voucherDTO2);
        voucherDTO2.setId(2L);
        assertThat(voucherDTO1).isNotEqualTo(voucherDTO2);
        voucherDTO1.setId(null);
        assertThat(voucherDTO1).isNotEqualTo(voucherDTO2);
    }
}
