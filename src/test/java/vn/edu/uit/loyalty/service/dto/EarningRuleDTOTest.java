package vn.edu.uit.loyalty.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class EarningRuleDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(EarningRuleDTO.class);
        EarningRuleDTO earningRuleDTO1 = new EarningRuleDTO();
        earningRuleDTO1.setId(1L);
        EarningRuleDTO earningRuleDTO2 = new EarningRuleDTO();
        assertThat(earningRuleDTO1).isNotEqualTo(earningRuleDTO2);
        earningRuleDTO2.setId(earningRuleDTO1.getId());
        assertThat(earningRuleDTO1).isEqualTo(earningRuleDTO2);
        earningRuleDTO2.setId(2L);
        assertThat(earningRuleDTO1).isNotEqualTo(earningRuleDTO2);
        earningRuleDTO1.setId(null);
        assertThat(earningRuleDTO1).isNotEqualTo(earningRuleDTO2);
    }
}
