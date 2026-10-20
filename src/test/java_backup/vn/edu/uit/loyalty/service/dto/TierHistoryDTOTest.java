package vn.edu.uit.loyalty.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class TierHistoryDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(TierHistoryDTO.class);
        TierHistoryDTO tierHistoryDTO1 = new TierHistoryDTO();
        tierHistoryDTO1.setId(1L);
        TierHistoryDTO tierHistoryDTO2 = new TierHistoryDTO();
        assertThat(tierHistoryDTO1).isNotEqualTo(tierHistoryDTO2);
        tierHistoryDTO2.setId(tierHistoryDTO1.getId());
        assertThat(tierHistoryDTO1).isEqualTo(tierHistoryDTO2);
        tierHistoryDTO2.setId(2L);
        assertThat(tierHistoryDTO1).isNotEqualTo(tierHistoryDTO2);
        tierHistoryDTO1.setId(null);
        assertThat(tierHistoryDTO1).isNotEqualTo(tierHistoryDTO2);
    }
}
