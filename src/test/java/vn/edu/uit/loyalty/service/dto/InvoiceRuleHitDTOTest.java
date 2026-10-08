package vn.edu.uit.loyalty.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class InvoiceRuleHitDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(InvoiceRuleHitDTO.class);
        InvoiceRuleHitDTO invoiceRuleHitDTO1 = new InvoiceRuleHitDTO();
        invoiceRuleHitDTO1.setId(1L);
        InvoiceRuleHitDTO invoiceRuleHitDTO2 = new InvoiceRuleHitDTO();
        assertThat(invoiceRuleHitDTO1).isNotEqualTo(invoiceRuleHitDTO2);
        invoiceRuleHitDTO2.setId(invoiceRuleHitDTO1.getId());
        assertThat(invoiceRuleHitDTO1).isEqualTo(invoiceRuleHitDTO2);
        invoiceRuleHitDTO2.setId(2L);
        assertThat(invoiceRuleHitDTO1).isNotEqualTo(invoiceRuleHitDTO2);
        invoiceRuleHitDTO1.setId(null);
        assertThat(invoiceRuleHitDTO1).isNotEqualTo(invoiceRuleHitDTO2);
    }
}
