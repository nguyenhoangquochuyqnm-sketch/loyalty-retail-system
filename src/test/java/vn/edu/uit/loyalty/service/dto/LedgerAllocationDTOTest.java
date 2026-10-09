package vn.edu.uit.loyalty.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class LedgerAllocationDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(LedgerAllocationDTO.class);
        LedgerAllocationDTO ledgerAllocationDTO1 = new LedgerAllocationDTO();
        ledgerAllocationDTO1.setId(1L);
        LedgerAllocationDTO ledgerAllocationDTO2 = new LedgerAllocationDTO();
        assertThat(ledgerAllocationDTO1).isNotEqualTo(ledgerAllocationDTO2);
        ledgerAllocationDTO2.setId(ledgerAllocationDTO1.getId());
        assertThat(ledgerAllocationDTO1).isEqualTo(ledgerAllocationDTO2);
        ledgerAllocationDTO2.setId(2L);
        assertThat(ledgerAllocationDTO1).isNotEqualTo(ledgerAllocationDTO2);
        ledgerAllocationDTO1.setId(null);
        assertThat(ledgerAllocationDTO1).isNotEqualTo(ledgerAllocationDTO2);
    }
}
